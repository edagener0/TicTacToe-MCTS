import static org.junit.jupiter.api.Assertions.*;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

/**
 * Unit tests for {@link Console}. The human's input comes from a string and the output is captured.
 *
 * @author Martim Neves
 */
class ConsoleTest
{
    /**
     * Plays one game with the given human input against the given agent.
     *
     * @param input what the human types
     * @param agent the agent that plays O
     * @return everything printed during the game
     */
    private static String playGame(String input, IAgent agent)
    {
        Console console = new Console(new Scanner(input), agent);
        return TestUtils.captureOutput(console::play);
    }

    @Test
    void nullArgumentsAreRejected()
    {
        IAgent agent = new XAgent();
        assertThrows(IllegalArgumentException.class, () -> new Console(null, agent));
        assertThrows(IllegalArgumentException.class, () -> new Console(new Scanner(""), null));
    }

    @Test
    void humanCanWin()
    {
        String out = playGame("0 1 2", new TestUtils.ScriptedAgent(8, 7, 6));
        assertTrue(out.contains("Player X wins!"), out);
        assertTrue(out.contains("X X X \n- - - \n- O O "), out);
    }

    @Test
    void agentCanWin()
    {
        String out = playGame("0 1 8", new TestUtils.ScriptedAgent(3, 4, 5));
        assertTrue(out.contains("Player O wins!"), out);
    }

    @Test
    void gameCanEndInADraw()
    {
        String out = playGame("0 2 3 7 8", new TestUtils.ScriptedAgent(1, 4, 5, 6));
        assertTrue(out.contains("It's a draw."), out);
    }

    @Test
    void showsTheBoardAndWhoseTurnItIs()
    {
        String out = playGame("0 1 2", new TestUtils.ScriptedAgent(8, 7, 6));
        assertTrue(out.contains("- - - \n- - - \n- - - "), out);
        assertTrue(out.contains("X's turn."), out);
        assertTrue(out.contains("Index of move: "), out);
    }

    @Test
    void invalidInputIsReportedAndAskedAgain()
    {
        String out = playGame("abc -1 9 0 0 1 2", new TestUtils.ScriptedAgent(8, 7, 6));
        assertTrue(out.contains("The move must be a number, got \"abc\"."), out);
        assertTrue(out.contains("The index of the move must be between 0 and 8, inclusive."), out);
        assertTrue(out.contains("The selected index must be blank."), out);
        assertTrue(out.contains("Player X wins!"), out);
        // abc, -1, 9 and the second 0 are rejected.
        assertEquals(4, out.split("Invalid move\\.", -1).length - 1, out);
    }

    @Test
    void endOfInputStopsTheGame()
    {
        Console console = new Console(new Scanner(""), new XAgent());
        IllegalStateException e = assertThrows(IllegalStateException.class,
                () -> TestUtils.captureOutput(console::play));
        assertEquals("No more input.", e.getMessage());
    }

    @Test
    void endOfInputAfterInvalidTokenStopsTheGame()
    {
        Console console = new Console(new Scanner("x"), new XAgent());
        assertThrows(IllegalStateException.class, () -> TestUtils.captureOutput(console::play));
    }

    @Test
    void parseTimeLimit()
    {
        assertEquals(Console.DEFAULT_TIME_LIMIT_MILLIS, Console.parseTimeLimit(new String[0]));
        assertEquals(250, Console.parseTimeLimit(new String[] {"250"}));
        assertThrows(NumberFormatException.class,
                () -> Console.parseTimeLimit(new String[] {"fast"}));
    }

    @Test
    void mainRejectsNonPositiveTimeLimit()
    {
        assertThrows(IllegalArgumentException.class, () -> Console.main(new String[] {"0"}));
    }

    @Test
    @Timeout(30)
    void mainPlaysSeveralGamesFromOneInputStream()
    {
        // The human tries every cell in order; taken cells are rejected and the next one is tried.
        // Enough tokens for all the games, which must share one Scanner without losing input.
        String input = "0 1 2 3 4 5 6 7 8 ".repeat(Console.REPETITIONS * 2);
        InputStream originalIn = System.in;
        System.setIn(new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8)));
        try
        {
            String out = TestUtils.captureOutput(() -> Console.main(new String[] {"10"}));
            int results = out.split("wins!|It's a draw\\.", -1).length - 1;
            assertEquals(Console.REPETITIONS, results, out);
            assertTrue(out.contains("Av Time: "), out);
        }
        finally
        {
            System.setIn(originalIn);
        }
    }
}
