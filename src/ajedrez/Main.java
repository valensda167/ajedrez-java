package ajedrez;

import java.awt.*;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

/** Ventana principal del juego de ajedrez. */
public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(Main::createWindow);
    }

    private static void createWindow() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) { }

        JFrame frame = new JFrame("Ajedrez en Java");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        ChessPanel board = new ChessPanel();

        JLabel status = new JLabel();
        status.setFont(status.getFont().deriveFont(Font.BOLD, 14f));
        status.setAlignmentX(Component.LEFT_ALIGNMENT);

        JComboBox<String> mode = new JComboBox<>(new String[]{
                "Dos jugadores", "Yo (blancas) vs IA", "Yo (negras) vs IA"});
        mode.setSelectedIndex(1);
        JComboBox<String> level = new JComboBox<>(new String[]{"Fácil", "Medio", "Difícil"});
        level.setSelectedIndex(1);

        JTextArea moves = new JTextArea();
        moves.setEditable(false);
        moves.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 14));
        JScrollPane scroll = new JScrollPane(moves);
        scroll.setAlignmentX(Component.LEFT_ALIGNMENT);
        scroll.setPreferredSize(new Dimension(220, 260));

        JButton newGame = new JButton("Nueva partida");
        JButton undo = new JButton("Deshacer");
        JButton flip = new JButton("Voltear tablero");

        board.setOnChange(() -> {
            status.setText("<html><body style='width:200px'>" + board.statusText() + "</body></html>");
            moves.setText(board.movesText());
            moves.setCaretPosition(moves.getDocument().getLength());
        });

        mode.addActionListener(e -> board.setMode(mode.getSelectedIndex()));
        level.addActionListener(e -> board.setLevel(level.getSelectedIndex() + 1));
        newGame.addActionListener(e -> board.newGame());
        undo.addActionListener(e -> board.undo());
        flip.addActionListener(e -> board.flip());

        JPanel side = new JPanel();
        side.setLayout(new BoxLayout(side, BoxLayout.Y_AXIS));
        side.setBorder(new EmptyBorder(12, 12, 12, 12));
        side.add(status);
        side.add(Box.createVerticalStrut(12));
        side.add(left(new JLabel("Modo de juego")));
        side.add(left(mode));
        side.add(Box.createVerticalStrut(8));
        side.add(left(new JLabel("Dificultad de la IA")));
        side.add(left(level));
        side.add(Box.createVerticalStrut(12));
        side.add(left(new JLabel("Movimientos")));
        side.add(scroll);
        side.add(Box.createVerticalStrut(12));
        for (JButton b : new JButton[]{newGame, undo, flip}) {
            b.setMaximumSize(new Dimension(Integer.MAX_VALUE, b.getPreferredSize().height));
            side.add(left(b));
            side.add(Box.createVerticalStrut(6));
        }

        frame.add(board, BorderLayout.CENTER);
        frame.add(side, BorderLayout.EAST);
        frame.pack();
        frame.setLocationRelativeTo(null);

        board.setLevel(2);
        board.setMode(1);
        frame.setVisible(true);
    }

    private static <T extends JComponent> T left(T c) {
        c.setAlignmentX(Component.LEFT_ALIGNMENT);
        return c;
    }
}
