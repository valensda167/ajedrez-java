package ajedrez;

/** Pieza de ajedrez inmutable (tipo + color). */
public final class Piece {
    public enum Type { PAWN, KNIGHT, BISHOP, ROOK, QUEEN, KING }

    public final Type type;
    public final boolean white;

    private static final Piece[][] CACHE = new Piece[2][6];
    static {
        for (Type t : Type.values()) {
            CACHE[0][t.ordinal()] = new Piece(t, false);
            CACHE[1][t.ordinal()] = new Piece(t, true);
        }
    }

    private Piece(Type type, boolean white) {
        this.type = type;
        this.white = white;
    }

    public static Piece of(Type type, boolean white) {
        return CACHE[white ? 1 : 0][type.ordinal()];
    }

    public static Piece fromFenChar(char ch) {
        boolean white = Character.isUpperCase(ch);
        switch (Character.toLowerCase(ch)) {
            case 'p': return of(Type.PAWN, white);
            case 'n': return of(Type.KNIGHT, white);
            case 'b': return of(Type.BISHOP, white);
            case 'r': return of(Type.ROOK, white);
            case 'q': return of(Type.QUEEN, white);
            case 'k': return of(Type.KING, white);
            default: throw new IllegalArgumentException("Pieza FEN inválida: " + ch);
        }
    }

    /** Letra FEN (mayúscula = blancas). */
    public char fenChar() {
        char c;
        switch (type) {
            case PAWN: c = 'p'; break;
            case KNIGHT: c = 'n'; break;
            case BISHOP: c = 'b'; break;
            case ROOK: c = 'r'; break;
            case QUEEN: c = 'q'; break;
            default: c = 'k';
        }
        return white ? Character.toUpperCase(c) : c;
    }

    /** Letra usada en notación algebraica (vacía para peones). */
    public static String sanLetter(Type t) {
        switch (t) {
            case KNIGHT: return "N";
            case BISHOP: return "B";
            case ROOK: return "R";
            case QUEEN: return "Q";
            case KING: return "K";
            default: return "";
        }
    }

    /** Símbolo Unicode (siempre la variante "rellena"). */
    public String glyph() {
        switch (type) {
            case KING: return "\u265A";
            case QUEEN: return "\u265B";
            case ROOK: return "\u265C";
            case BISHOP: return "\u265D";
            case KNIGHT: return "\u265E";
            default: return "\u265F";
        }
    }
}
