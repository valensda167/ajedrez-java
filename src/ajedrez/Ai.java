package ajedrez;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import ajedrez.Piece.Type;

/** IA: negamax con poda alfa-beta, ordenamiento de jugadas y búsqueda de quietud. */
public class Ai {
    private static final int INF = 1_000_000;
    private static final int MATE = 100_000;
    private static final int[] VALUE = {100, 320, 330, 500, 900, 0}; // según Type.ordinal()
    private static final Random RNG = new Random();

    /** @param depth profundidad en medias jugadas (1 = fácil, 2 = medio, 3 = difícil). */
    public static Move best(Board b, int depth) {
        List<Move> moves = b.legalMoves();
        if (moves.isEmpty()) return null;
        order(b, moves);
        int noise = depth == 1 ? 60 : (depth == 2 ? 8 : 0); // variedad en niveles bajos
        Move best = moves.get(0);
        int bestScore = -INF;
        int alpha = -INF;
        for (Move m : moves) {
            Board n = b.copy();
            n.apply(m);
            int score = -negamax(n, depth - 1, -INF, -alpha, 1);
            if (noise > 0) score += RNG.nextInt(noise);
            if (score > bestScore) {
                bestScore = score;
                best = m;
            }
            alpha = Math.max(alpha, noise > 0 ? -INF : score);
        }
        return best;
    }

    private static int negamax(Board b, int depth, int alpha, int beta, int ply) {
        if (depth == 0) return quiesce(b, alpha, beta, 0);
        List<Move> moves = b.legalMoves();
        if (moves.isEmpty()) return b.inCheck(b.whiteTurn) ? -MATE + ply : 0;
        if (b.halfmove >= 100 || b.insufficientMaterial()) return 0;
        order(b, moves);
        for (Move m : moves) {
            Board n = b.copy();
            n.apply(m);
            int score = -negamax(n, depth - 1, -beta, -alpha, ply + 1);
            if (score >= beta) return beta;
            if (score > alpha) alpha = score;
        }
        return alpha;
    }

    private static int quiesce(Board b, int alpha, int beta, int qdepth) {
        int stand = eval(b);
        if (stand >= beta) return beta;
        if (stand > alpha) alpha = stand;
        if (qdepth >= 6) return alpha;
        List<Move> caps = new ArrayList<>();
        for (Move m : b.legalMoves()) if (b.isCapture(m) || m.promo != null) caps.add(m);
        order(b, caps);
        for (Move m : caps) {
            Board n = b.copy();
            n.apply(m);
            int score = -quiesce(n, -beta, -alpha, qdepth + 1);
            if (score >= beta) return beta;
            if (score > alpha) alpha = score;
        }
        return alpha;
    }

    private static void order(Board b, List<Move> moves) {
        moves.sort((x, y) -> orderScore(b, y) - orderScore(b, x));
    }

    private static int orderScore(Board b, Move m) {
        int s = 0;
        Piece victim = b.sq[m.to];
        Piece mover = b.sq[m.from];
        if (victim != null) s += 10 * VALUE[victim.type.ordinal()] - VALUE[mover.type.ordinal()] / 10 + 1000;
        else if (b.isEnPassant(m)) s += 1000 + 900;
        if (m.promo != null) s += VALUE[m.promo.ordinal()];
        return s;
    }

    /** Evaluación estática desde el punto de vista del bando que juega. */
    static int eval(Board b) {
        int score = 0;
        for (int i = 0; i < 64; i++) {
            Piece p = b.sq[i];
            if (p == null) continue;
            int r = i / 8, c = i % 8;
            int cd = (int) (Math.abs(r - 3.5) + Math.abs(c - 3.5)); // distancia al centro (1..7)
            int v = VALUE[p.type.ordinal()];
            switch (p.type) {
                case PAWN:
                    int advance = p.white ? 6 - r : r - 1;
                    v += advance * 6 + ((c == 3 || c == 4) ? advance * 3 : 0);
                    break;
                case KNIGHT: v += (4 - cd) * 6; break;
                case BISHOP: v += (4 - cd) * 4; break;
                case ROOK: v += (r == (p.white ? 1 : 6)) ? 15 : 0; break;
                case QUEEN: v += (4 - cd) * 2; break;
                default: v += cd * 3; // el rey prefiere los bordes (medio juego)
            }
            score += p.white ? v : -v;
        }
        return b.whiteTurn ? score : -score;
    }
}
