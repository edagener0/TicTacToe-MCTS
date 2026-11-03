import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

/**
 * Helpers shared by the unit tests.
 *
 * @author Martim Neves
 */
final class TestUtils
{
    /** This is a utility class: it is not meant to be instantiated. */
    private TestUtils()
    {
    }

    /**
     * Builds a board by playing the given moves in order, starting with X.
     *
     * @pre every move is a valid, empty cell when it is played.
     * @post nothing outside the new board changes.
     * @param moves the cell indexes to play
     * @return the resulting board
     */
    static Board boardOf(int... moves)
    {
        Board board = new Board();
        for (int move : moves)
        {
            if (!board.move(move))
            {
                throw new IllegalArgumentException("Cell " + move + " already taken.");
            }
        }
        return board;
    }

    /**
     * Runs {@code action} while capturing everything it writes to {@code System.out}.
     *
     * @pre {@code action != null}.
     * @post {@code System.out} is restored, even if {@code action} throws.
     * @param action the code to run
     * @return what was written to {@code System.out}
     */
    static String captureOutput(Runnable action)
    {
        PrintStream original = System.out;
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        System.setOut(new PrintStream(buffer, true, StandardCharsets.UTF_8));
        try
        {
            action.run();
        }
        finally
        {
            System.setOut(original);
        }
        return buffer.toString(StandardCharsets.UTF_8);
    }

    /**
     * An agent that plays the first cell of a fixed preference list that is still empty. It makes
     * games completely predictable.
     */
    static final class ScriptedAgent implements IAgent
    {
        /** Cells in order of preference. */
        private final int[] preferences;

        /**
         * Creates an agent with the given preferences.
         *
         * @param preferences cells in order of preference
         */
        ScriptedAgent(int... preferences)
        {
            this.preferences = preferences.clone();
        }

        @Override
        public int play(Ilayout layout)
        {
            for (int cell : preferences)
            {
                if (layout.getAvailableMoves().contains(cell))
                {
                    return cell;
                }
            }
            return preferences[0];
        }
    }
}
