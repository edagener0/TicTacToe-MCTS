import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * A demo reactive agent that plays randomly: it picks one of the empty cells, each with the same
 * probability. It is used as a baseline opponent for the MCTS agent.
 *
 * @author Martim Neves
 */
public class XAgent implements IAgent
{
    /** Source of randomness used to pick the moves. */
    private final Random random;

    /**
     * Creates a random agent with an unpredictable sequence of moves.
     *
     * @pre true.
     * @post the agent uses a new, unseeded {@link Random}.
     */
    public XAgent()
    {
        this(new Random());
    }

    /**
     * Creates a random agent that uses the given source of randomness, for example a seeded
     * {@link Random} to get repeatable games.
     *
     * @pre {@code random != null}.
     * @post the agent uses {@code random} to pick its moves.
     * @param random the source of randomness
     * @throws IllegalArgumentException if {@code random} is {@code null}
     */
    public XAgent(Random random)
    {
        if (random == null)
        {
            throw new IllegalArgumentException("Random can't be null.");
        }
        this.random = random;
    }

    /**
     * Returns a valid random move.
     *
     * @pre {@code board != null} and {@code !board.isGameOver()}.
     * @post {@code board} is unchanged; the result is one of {@code board.getAvailableMoves()}.
     * @param board the board to play on
     * @return the index of a randomly chosen empty cell
     * @throws IllegalArgumentException if {@code board} is {@code null}
     * @throws IllegalStateException if the game is already over
     */
    @Override
    public int play(Ilayout board)
    {
        if (board == null)
        {
            throw new IllegalArgumentException("Board can't be null.");
        }
        if (board.isGameOver())
        {
            throw new IllegalStateException("Game over. No moves to choose from.");
        }

        // Sort the moves so that a seeded Random always gives the same move.
        List<Integer> moves = new ArrayList<>(board.getAvailableMoves());
        Collections.sort(moves);
        return moves.get(random.nextInt(moves.size()));
    }
}
