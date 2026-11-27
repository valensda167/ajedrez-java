package ajedrez;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/** Partida: tablero actual, historial (deshacer), notación y estado. */
public class Game {
    public enum Status { PLAYING, CHECKMATE, STALEMATE, DRAW_50, DRAW_MATERIAL, DRAW_REPETITION }

    private Board board;
    private final Deque<Board> history = new ArrayDeque<>();
    private final Deque<Move> moves = new ArrayDeque<>();
    private final List<String> san = new ArrayList<>();
    private final List<String> keys = new ArrayList<>();
    private Status status;

    public Game() {
        reset();
    }

    public void reset() {
        board = Board.initial();
        history.clear();
        moves.clear();
        san.clear();
        keys.clear();
        keys.add(board.key());
        status = computeStatus();
    }

    public Board board() { return board; }
    public Status status() { return status; }
    public Move lastMove() { return moves.peek(); }
    public List<String> sanMoves() { return san; }
    public boolean canUndo() { return !history.isEmpty(); }

    public void play(Move m) {
        san.add(board.san(m));
        history.push(board);
        moves.push(m);
        Board n = board.copy();
        n.apply(m);
        board = n;
        keys.add(board.key());
        status = computeStatus();
    }

    public void undo() {
        if (history.isEmpty()) return;
        board = history.pop();
        moves.pop();
        san.remove(san.size() - 1);
        keys.remove(keys.size() - 1);
        status = computeStatus();
    }

    private Status computeStatus() {
        if (board.legalMoves().isEmpty()) {
            return board.inCheck(board.whiteTurn) ? Status.CHECKMATE : Status.STALEMATE;
        }
        if (board.insufficientMaterial()) return Status.DRAW_MATERIAL;
        if (board.halfmove >= 100) return Status.DRAW_50;
        String k = keys.get(keys.size() - 1);
        int count = 0;
        for (String s : keys) if (s.equals(k)) count++;
        if (count >= 3) return Status.DRAW_REPETITION;
        return Status.PLAYING;
    }
}
