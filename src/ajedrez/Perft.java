package ajedrez;

import java.util.List;

/** Prueba de corrección del generador de movimientos (perft) contra valores oficiales. */
public class Perft {
    static long perft(Board b, int depth) {
        if (depth == 0) return 1;
        List<Move> ms = b.legalMoves();
        if (depth == 1) return ms.size();
        long n = 0;
        for (Move m : ms) {
            Board c = b.copy();
            c.apply(m);
            n += perft(c, depth - 1);
        }
        return n;
    }

    static boolean check(String name, String fen, int depth, long expected) {
        long got = perft(Board.fromFen(fen), depth);
        boolean ok = got == expected;
        System.out.println((ok ? "OK   " : "FALLO") + " " + name + " d" + depth + ": " + got + " (esperado " + expected + ")");
        return ok;
    }

    public static void main(String[] args) {
        boolean ok = true;
        ok &= check("Inicial", Board.START_FEN, 1, 20);
        ok &= check("Inicial", Board.START_FEN, 2, 400);
        ok &= check("Inicial", Board.START_FEN, 3, 8902);
        ok &= check("Inicial", Board.START_FEN, 4, 197281);
        String kiwipete = "r3k2r/p1ppqpb1/bn2pnp1/3PN3/1p2P3/2N2Q1p/PPPBBPPP/R3K2R w KQkq - 0 1";
        ok &= check("Kiwipete", kiwipete, 3, 97862);
        ok &= check("Posicion 3", "8/2p5/3p4/KP5r/1R3p1k/8/4P1P1/8 w - - 0 1", 4, 43238);
        ok &= check("Posicion 4", "r3k2r/Pppp1ppp/1b3nbN/nP6/BBP1P3/q4N2/Pp1P2PP/R2Q1RK1 w kq - 0 1", 3, 9467);
        ok &= check("Posicion 5", "rnbq1k1r/pp1Pbppp/2p5/8/2B5/8/PPP1NnPP/RNBQK2R w KQ - 1 8", 3, 62379);
        System.out.println(ok ? "\nTodas las pruebas pasaron." : "\nHAY ERRORES.");
        System.exit(ok ? 0 : 1);
    }
}
