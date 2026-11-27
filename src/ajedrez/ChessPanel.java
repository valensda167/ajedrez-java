package ajedrez;

import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingWorker;

import ajedrez.Piece.Type;

/** Tablero gráfico e interacción con el mouse. */
public class ChessPanel extends JPanel {
    private static final Color LIGHT = new Color(240, 217, 181);
    private static final Color DARK = new Color(181, 136, 99);
    private static final String FONT_FAMILY = pickFontFamily();

    private final Game game = new Game();
    private int selected = -1;
    private List<Move> targets = new ArrayList<>();
    private boolean flipped = false;
    private boolean aiWhite = false, aiBlack = true; // por defecto: humano (blancas) vs IA
    private int level = 2;
    private boolean thinking = false;
    private int generation = 0;
    private Runnable onChange = () -> { };

    public ChessPanel() {
        setPreferredSize(new Dimension(640, 640));
        setMinimumSize(new Dimension(320, 320));
        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                handleClick(e.getX(), e.getY());
            }
        });
    }

    // ------------------------------------------------------------------ API pública

    public void setOnChange(Runnable r) { this.onChange = r; }

    /** 0 = dos jugadores, 1 = humano con blancas vs IA, 2 = humano con negras vs IA. */
    public void setMode(int mode) {
        aiWhite = mode == 2;
        aiBlack = mode == 1;
        flipped = mode == 2;
        newGame();
    }

    public void setLevel(int level) { this.level = level; }

    public void newGame() {
        generation++;
        thinking = false;
        game.reset();
        clearSelection();
        repaint();
        onChange.run();
        maybeAiMove();
    }

    public void undo() {
        if (!game.canUndo()) return;
        generation++;
        thinking = false;
        game.undo();
        if (isAiTurn() && game.canUndo()) game.undo();
        clearSelection();
        repaint();
        onChange.run();
        maybeAiMove();
    }

    public void flip() {
        flipped = !flipped;
        repaint();
    }

    public String statusText() {
        Board b = game.board();
        switch (game.status()) {
            case CHECKMATE: return "Jaque mate. Ganan las " + (b.whiteTurn ? "negras" : "blancas") + ".";
            case STALEMATE: return "Tablas por rey ahogado.";
            case DRAW_50: return "Tablas por la regla de los 50 movimientos.";
            case DRAW_MATERIAL: return "Tablas por material insuficiente.";
            case DRAW_REPETITION: return "Tablas por triple repetición.";
            default:
                String t = thinking ? "La IA está pensando…" : "Turno de las " + (b.whiteTurn ? "blancas" : "negras") + ".";
                if (b.inCheck(b.whiteTurn)) t += " ¡Jaque!";
                return t;
        }
    }

    public String movesText() {
        StringBuilder sb = new StringBuilder();
        List<String> san = game.sanMoves();
        for (int i = 0; i < san.size(); i++) {
            if (i % 2 == 0) sb.append(i / 2 + 1).append(". ");
            sb.append(san.get(i)).append(i % 2 == 0 ? " " : "\n");
        }
        return sb.toString();
    }

    // ------------------------------------------------------------------ lógica de turnos

    private boolean isAiTurn() {
        return game.board().whiteTurn ? aiWhite : aiBlack;
    }

    private void clearSelection() {
        selected = -1;
        targets = new ArrayList<>();
    }

    private void handleClick(int x, int y) {
        if (thinking || game.status() != Game.Status.PLAYING || isAiTurn()) return;
        int s = squareAt(x, y);
        if (s < 0) return;
        Board b = game.board();
        if (selected >= 0) {
            List<Move> candidates = new ArrayList<>();
            for (Move m : targets) if (m.to == s) candidates.add(m);
            if (!candidates.isEmpty()) {
                Move m = candidates.size() > 1 ? askPromotion(candidates) : candidates.get(0);
                if (m != null) doMove(m);
                return;
            }
        }
        Piece p = b.sq[s];
        if (p != null && p.white == b.whiteTurn) {
            selected = s;
            targets = new ArrayList<>();
            for (Move m : b.legalMoves()) if (m.from == s) targets.add(m);
        } else {
            clearSelection();
        }
        repaint();
    }

    private Move askPromotion(List<Move> candidates) {
        String[] names = {"Dama", "Torre", "Alfil", "Caballo"};
        Type[] types = {Type.QUEEN, Type.ROOK, Type.BISHOP, Type.KNIGHT};
        int choice = JOptionPane.showOptionDialog(this, "Elige la pieza de promoción:", "Promoción de peón",
                JOptionPane.DEFAULT_OPTION, JOptionPane.QUESTION_MESSAGE, null, names, names[0]);
        Type chosen = choice < 0 ? Type.QUEEN : types[choice];
        for (Move m : candidates) if (m.promo == chosen) return m;
        return candidates.get(0);
    }

    private void doMove(Move m) {
        game.play(m);
        clearSelection();
        repaint();
        onChange.run();
        maybeAiMove();
    }

    private void maybeAiMove() {
        if (game.status() != Game.Status.PLAYING || !isAiTurn()) return;
        thinking = true;
        final int gen = generation;
        final Board snapshot = game.board().copy();
        final int depth = level;
        onChange.run();
        new SwingWorker<Move, Void>() {
            @Override
            protected Move doInBackground() {
                return Ai.best(snapshot, depth);
            }

            @Override
            protected void done() {
                if (gen != generation) return; // la partida cambió mientras la IA pensaba
                thinking = false;
                try {
                    Move m = get();
                    if (m != null) doMove(m);
                } catch (Exception ex) {
                    ex.printStackTrace();
                    onChange.run();
                }
            }
        }.execute();
    }

    // ------------------------------------------------------------------ dibujo

    private int cell() { return Math.max(1, Math.min(getWidth(), getHeight()) / 8); }
    private int originX() { return (getWidth() - cell() * 8) / 2; }
    private int originY() { return (getHeight() - cell() * 8) / 2; }

    private int squareAt(int x, int y) {
        int cell = cell();
        int c = (x - originX()) / cell;
        int r = (y - originY()) / cell;
        if (x < originX() || y < originY() || c < 0 || c > 7 || r < 0 || r > 7) return -1;
        if (flipped) { r = 7 - r; c = 7 - c; }
        return r * 8 + c;
    }

    @Override
    protected void paintComponent(Graphics g0) {
        super.paintComponent(g0);
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        int cell = cell(), x0 = originX(), y0 = originY();
        Board b = game.board();
        Move last = game.lastMove();
        int checkSq = b.inCheck(b.whiteTurn) ? b.kingSquare(b.whiteTurn) : -1;
        Set<Integer> targetSquares = new HashSet<>();
        for (Move m : targets) targetSquares.add(m.to);

        Font pieceFont = new Font(FONT_FAMILY, Font.PLAIN, (int) (cell * 0.78));
        Font labelFont = new Font(Font.SANS_SERIF, Font.BOLD, Math.max(9, cell / 6));

        for (int r = 0; r < 8; r++) {
            for (int c = 0; c < 8; c++) {
                int s = r * 8 + c;
                int dr = flipped ? 7 - r : r, dc = flipped ? 7 - c : c;
                int x = x0 + dc * cell, y = y0 + dr * cell;
                boolean light = (r + c) % 2 == 0;

                g.setColor(light ? LIGHT : DARK);
                g.fillRect(x, y, cell, cell);
                if (last != null && (s == last.from || s == last.to)) {
                    g.setColor(new Color(255, 225, 0, 95));
                    g.fillRect(x, y, cell, cell);
                }
                if (s == selected) {
                    g.setColor(new Color(30, 170, 70, 120));
                    g.fillRect(x, y, cell, cell);
                }
                if (s == checkSq) {
                    g.setPaint(new RadialGradientPaint(x + cell / 2f, y + cell / 2f, cell * 0.6f,
                            new float[]{0f, 1f}, new Color[]{new Color(230, 30, 30, 200), new Color(230, 30, 30, 0)}));
                    g.fillRect(x, y, cell, cell);
                }

                // coordenadas
                g.setFont(labelFont);
                g.setColor(light ? DARK : LIGHT);
                if (dc == 0) g.drawString("" + (char) ('8' - r), x + 3, y + g.getFontMetrics().getAscent());
                if (dr == 7) {
                    String f = "" + (char) ('a' + c);
                    g.drawString(f, x + cell - g.getFontMetrics().stringWidth(f) - 3, y + cell - 4);
                }

                Piece p = b.sq[s];
                if (p != null) drawPiece(g, p, pieceFont, x, y, cell);

                if (targetSquares.contains(s)) {
                    g.setColor(new Color(20, 20, 20, 90));
                    if (p == null) {
                        int d = cell / 3;
                        g.fillOval(x + (cell - d) / 2, y + (cell - d) / 2, d, d);
                    } else {
                        g.setStroke(new BasicStroke(Math.max(3f, cell / 12f)));
                        g.drawOval(x + 4, y + 4, cell - 8, cell - 8);
                    }
                }
            }
        }
        g.dispose();
    }

    private void drawPiece(Graphics2D g, Piece p, Font font, int x, int y, int cell) {
        g.setFont(font);
        FontMetrics fm = g.getFontMetrics();
        String glyph = p.glyph();
        int tx = x + (cell - fm.stringWidth(glyph)) / 2;
        int ty = y + (cell - fm.getHeight()) / 2 + fm.getAscent();
        if (p.white) {
            int o = Math.max(1, cell / 40);
            g.setColor(new Color(25, 25, 25));
            for (int dx = -o; dx <= o; dx++)
                for (int dy = -o; dy <= o; dy++)
                    if (dx != 0 || dy != 0) g.drawString(glyph, tx + dx, ty + dy);
            g.setColor(Color.WHITE);
        } else {
            g.setColor(new Color(25, 25, 25));
        }
        g.drawString(glyph, tx, ty);
    }

    private static String pickFontFamily() {
        String[] preferred = {"Segoe UI Symbol", "DejaVu Sans", "Arial Unicode MS", "Noto Sans Symbols2",
                "Apple Symbols", "FreeSerif", Font.DIALOG};
        Set<String> available = new HashSet<>(Arrays.asList(
                GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()));
        for (String f : preferred) {
            if (available.contains(f) && new Font(f, Font.PLAIN, 12).canDisplay('\u265A')) return f;
        }
        return Font.DIALOG;
    }
}
