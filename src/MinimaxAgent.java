import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * A perfect player: it always plays one of the optimal moves given by {@link Minimax}, chosen at
 * random so that its games are varied. It never loses, so a game against it tests whether an
 * agent plays perfectly, which games against itself or against the random agent cannot show.
 *
 * @author Martim Neves
 */
public class MinimaxAgent implements IAgent
{
    /** The exact values of the positions. */
    private final Minimax minimax;

    /** Source of randomness used to pick among the optimal moves. */
    private final Random random;

    /**
     * Creates a perfect player.
     *
     * @pre {@code minimax != null} and {@code random != null}.
     * @post the agent plays the optimal moves of {@code minimax}, picked with {@code random}.
     * @param minimax the exact values of the positions (it can be shared, since it only caches
     *        values)
     * @param random the source of randomness
     * @throws IllegalArgumentException if {@code minimax} or {@code random} is {@code null}
     */
    public MinimaxAgent(Minimax minimax, Random random)
    {
        if (minimax == null || random == null)
        {
            throw new IllegalArgumentException("Minimax and random can't be null.");
        }
        this.minimax = minimax;
        this.random = random;
    }

    /**
     * Returns one of the optimal moves, each with the same probability.
     *
     * @pre {@code layout != null} and {@code !layout.isGameOver()}.
     * @post {@code layout} is unchanged; the result is one of {@code minimax.optimalMoves(layout)}.
     * @param layout the current game layout
     * @return the index of an optimal cell
     * @throws IllegalArgumentException if {@code layout} is {@code null}
     * @throws IllegalStateException if the game is already over
     */
    @Override
    public int play(Ilayout layout)
    {
        // optimalMoves checks the layout and returns the moves in increasing order.
        List<Integer> moves = new ArrayList<>(minimax.optimalMoves(layout));
        return moves.get(random.nextInt(moves.size()));
    }
}
