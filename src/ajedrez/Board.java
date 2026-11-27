package ajedrez;

import java.util.ArrayList;
import java.util.List;

import ajedrez.Piece.Type;

/**
 * Tablero con todas las reglas: movimientos legales, enroque, captura al paso,
 * promoción, jaque, mate, ahogado, material insuficiente y regla de 50 movimientos.
 * Índice de casilla = fila * 8 + columna (fila 0 = rango 8, columna 0 = columna a).
 */
public class Board {
    public static final String START_FEN = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1";

    private static final int[][] KNIGHT = {{-2, -1}, {-2, 1}, {-1, -2}, {-1, 2}, {1, -2}, {1, 2}, {2, -1}, {2, 1}};
    private static final int[][] DIAG = {{-1, -1}, {-1, 1}, {1, -1}, {1, 1}};
    private static final int[][] ORTH = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};
    private static final int[][] ALL8 = {{-1, -1}, {-1, 1}, {1, -1}, {1, 1}, {-1, 0}, {1, 0}, {0, -1}, {0, 1}};
    private static final Type[] PROMOS = {Type.QUEEN, Type.ROOK, Type.BISHOP, Type.KNIGHT};

    public final Piece[] sq = new Piece[64];
    public boolean whiteTurn = true;
    public boolean wK = true, wQ = true, bK = true, bQ = true; // derechos de enroque
    public int ep = -1;       // casilla de captura al paso (o -1)
    public int halfmove = 0;  // contador de la regla de 50 movimientos (en medias jugadas)
    public int fullmove = 1;

    public static Board initial() {
        return fromFen(START_FEN);
    }

    public static Board fromFen(String fen) {
        String[] p = fen.trim().split("\\s+");
        Board b = new Board();
        String[] rows = p[0].split("/");
        for (int r = 0; r < 8; r++) {
            int c = 0;
            for (char ch : rows[r].toCharArray()) {
                if (Character.isDigit(ch)) c += ch - '0';
                else b.sq[r * 8 + c++] = Piece.fromFenChar(ch);
            }
        }
        b.whiteTurn = p.length < 2 || p[1].equals("w");
        String cs = p.length > 2 ? p[2] : "-";
        b.wK = cs.contains("K");
        b.wQ = cs.contains("Q");
        b.bK = cs.contains("k");
        b.bQ = cs.contains("q");
        b.ep = (p.length > 3 && !p[3].equals("-")) ? ('8' - p[3].charAt(1)) * 8 + (p[3].charAt(0) - 'a') : -1;
        b.halfmove = p.length > 4 ? Integer.parseInt(p[4]) : 0;
        b.fullmove = p.length > 5 ? Integer.parseInt(p[5]) : 1;
        return b;
    }

    public Board copy() {
        Board b = new Board();
        System.arraycopy(sq, 0, b.sq, 0, 64);
        b.whiteTurn = whiteTurn;
        b.wK = wK; b.wQ = wQ; b.bK = bK; b.bQ = bQ;
        b.ep = ep;
        b.halfmove = halfmove;
        b.fullmove = fullmove;
        return b;
    }

    public static String squareName(int s) {
        return "" + (char) ('a' + s % 8) + (char) ('8' - s / 8);
    }

    // ------------------------------------------------------------------ ataques

    public boolean isAttacked(int s, boolean byWhite) {
        int r = s / 8, c = s % 8;
        // peones
        int pr = byWhite ? r + 1 : r - 1;
        if (pr >= 0 && pr < 8) {
            for (int dc = -1; dc <= 1; dc += 2) {
                int pc = c + dc;
                if (pc < 0 || pc > 7) continue;
                Piece p = sq[pr * 8 + pc];
                if (p != null && p.white == byWhite && p.type == Type.PAWN) return true;
            }
        }
        // caballos
        for (int[] d : KNIGHT) {
            int nr = r + d[0], nc = c + d[1];
            if (nr < 0 || nr > 7 || nc < 0 || nc > 7) continue;
            Piece p = sq[nr * 8 + nc];
            if (p != null && p.white == byWhite && p.type == Type.KNIGHT) return true;
        }
        // rey
        for (int[] d : ALL8) {
            int nr = r + d[0], nc = c + d[1];
            if (nr < 0 || nr > 7 || nc < 0 || nc > 7) continue;
            Piece p = sq[nr * 8 + nc];
            if (p != null && p.white == byWhite && p.type == Type.KING) return true;
        }
        // piezas deslizantes
        for (int[] d : DIAG) {
            Piece p = firstPieceInDirection(r, c, d);
            if (p != null && p.white == byWhite && (p.type == Type.BISHOP || p.type == Type.QUEEN)) return true;
        }
        for (int[] d : ORTH) {
            Piece p = firstPieceInDirection(r, c, d);
            if (p != null && p.white == byWhite && (p.type == Type.ROOK || p.type == Type.QUEEN)) return true;
        }
        return false;
    }

    private Piece firstPieceInDirection(int r, int c, int[] d) {
        int nr = r + d[0], nc = c + d[1];
        while (nr >= 0 && nr < 8 && nc >= 0 && nc < 8) {
            Piece p = sq[nr * 8 + nc];
            if (p != null) return p;
            nr += d[0];
            nc += d[1];
        }
        return null;
    }

    public int kingSquare(boolean white) {
        for (int i = 0; i < 64; i++) {
            Piece p = sq[i];
            if (p != null && p.type == Type.KING && p.white == white) return i;
        }
        return -1;
    }

    public boolean inCheck(boolean white) {
        int k = kingSquare(white);
        return k >= 0 && isAttacked(k, !white);
    }

    // ------------------------------------------------------- generación de movimientos

    private List<Move> pseudoLegal() {
        List<Move> out = new ArrayList<>(48);
        for (int s = 0; s < 64; s++) {
            Piece p = sq[s];
            if (p == null || p.white != whiteTurn) continue;
            int r = s / 8, c = s % 8;
            switch (p.type) {
                case PAWN: pawnMoves(s, r, c, p.white, out); break;
                case KNIGHT: stepMoves(s, r, c, KNIGHT, p.white, out); break;
                case BISHOP: slideMoves(s, r, c, DIAG, p.white, out); break;
                case ROOK: slideMoves(s, r, c, ORTH, p.white, out); break;
                case QUEEN:
                    slideMoves(s, r, c, DIAG, p.white, out);
                    slideMoves(s, r, c, ORTH, p.white, out);
                    break;
                default:
                    stepMoves(s, r, c, ALL8, p.white, out);
                    castlingMoves(s, p.white, out);
            }
        }
        return out;
    }

    private void pawnMoves(int s, int r, int c, boolean white, List<Move> out) {
        int dir = white ? -1 : 1;
        int startRow = white ? 6 : 1;
        int promoRow = white ? 0 : 7;
        int nr = r + dir;
        if (nr < 0 || nr > 7) return;
        int f = nr * 8 + c;
        if (sq[f] == null) {
            addPawnMove(s, f, nr == promoRow, out);
            if (r == startRow && sq[f + dir * 8] == null) out.add(new Move(s, f + dir * 8, null));
        }
        for (int dc = -1; dc <= 1; dc += 2) {
            int nc = c + dc;
            if (nc < 0 || nc > 7) continue;
            int t = nr * 8 + nc;
            if (sq[t] != null && sq[t].white != white) addPawnMove(s, t, nr == promoRow, out);
            else if (sq[t] == null && t == ep) out.add(new Move(s, t, null));
        }
    }

    private void addPawnMove(int from, int to, boolean promo, List<Move> out) {
        if (promo) for (Type t : PROMOS) out.add(new Move(from, to, t));
        else out.add(new Move(from, to, null));
    }

    private void stepMoves(int s, int r, int c, int[][] dirs, boolean white, List<Move> out) {
        for (int[] d : dirs) {
            int nr = r + d[0], nc = c + d[1];
            if (nr < 0 || nr > 7 || nc < 0 || nc > 7) continue;
            Piece t = sq[nr * 8 + nc];
            if (t == null || t.white != white) out.add(new Move(s, nr * 8 + nc, null));
        }
    }

    private void slideMoves(int s, int r, int c, int[][] dirs, boolean white, List<Move> out) {
        for (int[] d : dirs) {
            int nr = r + d[0], nc = c + d[1];
            while (nr >= 0 && nr < 8 && nc >= 0 && nc < 8) {
                Piece t = sq[nr * 8 + nc];
                if (t == null) out.add(new Move(s, nr * 8 + nc, null));
                else {
                    if (t.white != white) out.add(new Move(s, nr * 8 + nc, null));
                    break;
                }
                nr += d[0];
                nc += d[1];
            }
        }
    }

    private void castlingMoves(int s, boolean white, List<Move> out) {
        int k = white ? 60 : 4;
        if (s != k || isAttacked(k, !white)) return;
        boolean kingSide = white ? wK : bK;
        boolean queenSide = white ? wQ : bQ;
        if (kingSide && sq[k + 1] == null && sq[k + 2] == null && isRook(sq[k + 3], white)
                && !isAttacked(k + 1, !white) && !isAttacked(k + 2, !white)) {
            out.add(new Move(k, k + 2, null));
        }
        if (queenSide && sq[k - 1] == null && sq[k - 2] == null && sq[k - 3] == null && isRook(sq[k - 4], white)
                && !isAttacked(k - 1, !white) && !isAttacked(k - 2, !white)) {
            out.add(new Move(k, k - 2, null));
        }
    }

    private static boolean isRook(Piece p, boolean white) {
        return p != null && p.type == Type.ROOK && p.white == white;
    }

    /** Todos los movimientos legales del bando que juega. */
    public List<Move> legalMoves() {
        List<Move> res = new ArrayList<>(40);
        boolean me = whiteTurn;
        for (Move m : pseudoLegal()) {
            Board b = copy();
            b.apply(m);
            if (!b.inCheck(me)) res.add(m);
        }
        return res;
    }

    public boolean isEnPassant(Move m) {
        Piece p = sq[m.from];
        return p != null && p.type == Type.PAWN && sq[m.to] == null && m.from % 8 != m.to % 8;
    }

    public boolean isCapture(Move m) {
        return sq[m.to] != null || isEnPassant(m);
    }

    /** Aplica un movimiento (se asume legal). */
    public void apply(Move m) {
        Piece p = sq[m.from];
        boolean white = p.white;
        boolean pawn = p.type == Type.PAWN;
        boolean capture = sq[m.to] != null;
        if (isEnPassant(m)) {
            sq[(m.from / 8) * 8 + m.to % 8] = null;
            capture = true;
        }
        sq[m.to] = (m.promo != null) ? Piece.of(m.promo, white) : p;
        sq[m.from] = null;
        if (p.type == Type.KING && Math.abs(m.to - m.from) == 2) { // enroque: mover la torre
            int row = (m.from / 8) * 8;
            if (m.to > m.from) { sq[row + 5] = sq[row + 7]; sq[row + 7] = null; }
            else { sq[row + 3] = sq[row]; sq[row] = null; }
        }
        if (p.type == Type.KING) {
            if (white) { wK = false; wQ = false; } else { bK = false; bQ = false; }
        }
        if (m.from == 63 || m.to == 63) wK = false;
        if (m.from == 56 || m.to == 56) wQ = false;
        if (m.from == 7 || m.to == 7) bK = false;
        if (m.from == 0 || m.to == 0) bQ = false;
        ep = (pawn && Math.abs(m.to - m.from) == 16) ? (m.from + m.to) / 2 : -1;
        halfmove = (pawn || capture) ? 0 : halfmove + 1;
        if (!white) fullmove++;
        whiteTurn = !white;
    }

    // ------------------------------------------------------------- estado de la partida

    public boolean insufficientMaterial() {
        int knights = 0, bishops = 0;
        int lightBishops = 0, darkBishops = 0;
        for (int i = 0; i < 64; i++) {
            Piece p = sq[i];
            if (p == null || p.type == Type.KING) continue;
            switch (p.type) {
                case KNIGHT: knights++; break;
                case BISHOP:
                    bishops++;
                    if (((i / 8) + (i % 8)) % 2 == 0) lightBishops++; else darkBishops++;
                    break;
                default: return false; // peón, torre o dama
            }
        }
        if (knights + bishops <= 1) return true;
        return knights == 0 && (lightBishops == 0 || darkBishops == 0);
    }

    /** Clave de posición (para repetición de posiciones). */
    public String key() {
        StringBuilder sb = new StringBuilder(80);
        for (Piece p : sq) sb.append(p == null ? '.' : p.fenChar());
        sb.append(whiteTurn ? 'w' : 'b');
        sb.append(wK ? 'K' : '-').append(wQ ? 'Q' : '-').append(bK ? 'k' : '-').append(bQ ? 'q' : '-');
        sb.append(ep);
        return sb.toString();
    }

    // ------------------------------------------------------------------ notación (SAN)

    /** Notación algebraica estándar del movimiento (llamar ANTES de aplicarlo). */
    public String san(Move m) {
        Piece p = sq[m.from];
        StringBuilder sb = new StringBuilder();
        if (p.type == Type.KING && Math.abs(m.to - m.from) == 2) {
            sb.append(m.to > m.from ? "O-O" : "O-O-O");
        } else {
            boolean capture = isCapture(m);
            String to = squareName(m.to);
            if (p.type == Type.PAWN) {
                if (capture) sb.append((char) ('a' + m.from % 8)).append('x');
                sb.append(to);
                if (m.promo != null) sb.append('=').append(Piece.sanLetter(m.promo));
            } else {
                sb.append(Piece.sanLetter(p.type));
                boolean ambiguous = false, sameFile = false, sameRank = false;
                for (Move o : legalMoves()) {
                    if (o.to == m.to && o.from != m.from && sq[o.from].type == p.type) {
                        ambiguous = true;
                        if (o.from % 8 == m.from % 8) sameFile = true;
                        if (o.from / 8 == m.from / 8) sameRank = true;
                    }
                }
                String from = squareName(m.from);
                if (ambiguous) {
                    if (!sameFile) sb.append(from.charAt(0));
                    else if (!sameRank) sb.append(from.charAt(1));
                    else sb.append(from);
                }
                if (capture) sb.append('x');
                sb.append(to);
            }
        }
        Board n = copy();
        n.apply(m);
        if (n.inCheck(n.whiteTurn)) sb.append(n.legalMoves().isEmpty() ? '#' : '+');
        return sb.toString();
    }
}
