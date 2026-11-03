import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * Exact minimax for a game described by {@link Ilayout}. It is the reference used by
 * {@link Analysis} to tell whether a move chosen by MCTS is optimal.
 *
 * <p>
 * The value of a position is given from the point of view of the player whose turn it is:
 * {@code +1} if that player can force a win, {@code 0} if the best both players can do is a draw,
 * and {@code -1} if that player loses against perfect play. Values are memoized, so each distinct
 * position is evaluated once (Tic-Tac-Toe has 5,478 legal positions).
 *
 * @author Martim Neves
 */
public final class Minimax
{
    /** Value of a position that the player to move wins. */
    public static final int WIN = 1;

    /** Value of a drawn position. */
    public static final int DRAW = 0;

    /** Value of a position that the player to move loses. */
    public static final int LOSS = -1;

    /** Values already computed, keyed by position. */
    private final Map<Ilayout, Integer> values = new HashMap<>();

    /**
     * Creates a minimax evaluator with no values computed yet.
     *
     * @pre true.
     * @post no value is memoized.
     */
    public Minimax()
    {
        // Values are computed on demand by value(Ilayout).
    }

    /**
     * Computes the minimax value of a position for the player whose turn it is.
     *
     * @pre {@code layout != null}.
     * @post {@code layout} is unchanged; the value of {@code layout} and of every position below it
     *       is memoized.
     * @param layout the position
     * @return {@link #WIN}, {@link #DRAW} or {@link #LOSS}
     * @throws IllegalArgumentException if {@code layout} is {@code null}
     */
    public int value(Ilayout layout)
    {
        if (layout == null)
        {
            throw new IllegalArgumentException("Layout can't be null.");
        }
        Integer known = values.get(layout);
        if (known != null)
        {
            return known;
        }

        int best;
        if (layout.isGameOver())
        {
            // The winner, if any, made the last move: the player to move has lost.
            best = layout.getWinner() == ID.Blank ? DRAW : LOSS;
        }
        else
        {
            best = LOSS;
            for (Ilayout child : layout.children())
            {
                best = Math.max(best, -value(child));
            }
        }
        values.put(layout, best);
        return best;
    }

    /**
     * Gets the optimal moves of a position: the moves that keep its minimax value.
     *
     * @pre {@code layout != null} and {@code !layout.isGameOver()}.
     * @post {@code layout} is unchanged; the result is a non-empty subset of
     *       {@code layout.getAvailableMoves()}, in increasing order.
     * @param layout the position
     * @return the cell indexes of the optimal moves
     * @throws IllegalArgumentException if {@code layout} is {@code null}
     * @throws IllegalStateException if the game is over
     */
    public Set<Integer> optimalMoves(Ilayout layout)
    {
        int target = value(layout);
        if (layout.isGameOver())
        {
            throw new IllegalStateException("Game over: there are no moves.");
        }
        Set<Integer> optimal = new TreeSet<>();
        for (Ilayout child : layout.children())
        {
            if (-value(child) == target)
            {
                optimal.add(child.getLastMove());
            }
        }
        return optimal;
    }

    /**
     * Tells whether a position is critical: at least one of its moves is not optimal, so choosing
     * badly changes the result.
     *
     * @pre {@code layout != null} and {@code !layout.isGameOver()}.
     * @post {@code layout} is unchanged.
     * @param layout the position
     * @return {@code true} if some available move is not optimal
     * @throws IllegalArgumentException if {@code layout} is {@code null}
     * @throws IllegalStateException if the game is over
     */
    public boolean isCritical(Ilayout layout)
    {
        return optimalMoves(layout).size() < layout.getAvailableMoves().size();
    }

    /**
     * Lists every distinct position that can be reached from {@code start} and where the game is
     * not over, in breadth-first order (so positions with more empty cells come first).
     *
     * @pre {@code start != null}.
     * @post {@code start} is unchanged; the result has no duplicates.
     * @param start the initial position
     * @return the reachable non-terminal positions, {@code start} included if it is not terminal
     * @throws IllegalArgumentException if {@code start} is {@code null}
     */
    public static List<Ilayout> reachablePositions(Ilayout start)
    {
        if (start == null)
        {
            throw new IllegalArgumentException("Layout can't be null.");
        }
        List<Ilayout> result = new ArrayList<>();
        Set<Ilayout> seen = new HashSet<>();
        Deque<Ilayout> queue = new ArrayDeque<>();
        seen.add(start);
        queue.add(start);
        while (!queue.isEmpty())
        {
            Ilayout layout = queue.poll();
            if (layout.isGameOver())
            {
                continue;
            }
            result.add(layout);
            for (Ilayout child : layout.children())
            {
                if (seen.add(child))
                {
                    queue.add(child);
                }
            }
        }
        return result;
    }
}
