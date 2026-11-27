package ajedrez;

/** Movimiento: casilla origen, destino y pieza de promoción (o null). Casillas 0..63, fila 0 = rango 8. */
public final class Move {
    public final int from;
    public final int to;
    public final Piece.Type promo;

    public Move(int from, int to, Piece.Type promo) {
        this.from = from;
        this.to = to;
        this.promo = promo;
    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof Move)) return false;
        Move m = (Move) o;
        return from == m.from && to == m.to && promo == m.promo;
    }

    @Override
    public int hashCode() {
        return from * 64 * 7 + to * 7 + (promo == null ? 0 : promo.ordinal() + 1);
    }

    @Override
    public String toString() {
        String s = Board.squareName(from) + Board.squareName(to);
        return promo == null ? s : s + Piece.sanLetter(promo).toLowerCase();
    }
}
