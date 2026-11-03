import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

/**
 * Unit tests for {@link Experiment}.
 *
 * @author Martim Neves
 */
class ExperimentTest
{
    /** X plays 0, 1, 2 and wins the top row against {@link #O_LOSES}. */
    private static final IAgent X_WINS = new TestUtils.ScriptedAgent(0, 1, 2, 3, 4, 5, 6, 7, 8);

    /** O plays 8, 7, 6 and so on. */
    private static final IAgent O_LOSES = new TestUtils.ScriptedAgent(8, 7, 6, 5, 4, 3, 2, 1, 0);

    @Test
    void nullAgentsAreRejected()
    {
        assertThrows(IllegalArgumentException.class, () -> Experiment.playGame(null, O_LOSES));
        assertThrows(IllegalArgumentException.class, () -> Experiment.playGame(X_WINS, null));
    }

    @Test
    void agentPlayingATakenCellIsRejected()
    {
        IAgent stubborn = layout -> 4;
        assertThrows(IllegalStateException.class, () -> Experiment.playGame(stubborn, stubborn));
    }

    @Test
    void playGameReportsEveryResult()
    {
        assertEquals(ID.X, Experiment.playGame(X_WINS, O_LOSES));
        assertEquals(ID.O, Experiment.playGame(new TestUtils.ScriptedAgent(0, 1, 8),
                new TestUtils.ScriptedAgent(3, 4, 5)));
        assertEquals(ID.Blank, Experiment.playGame(new TestUtils.ScriptedAgent(0, 2, 3, 7, 8),
                new TestUtils.ScriptedAgent(1, 4, 5, 6)));
    }

    @Test
    void playMatchCountsResults()
    {
        assertArrayEquals(new int[] {3, 0, 0}, Experiment.playMatch(X_WINS, O_LOSES, 3));
        assertArrayEquals(new int[] {0, 2, 0}, Experiment.playMatch(
                new TestUtils.ScriptedAgent(0, 1, 8), new TestUtils.ScriptedAgent(3, 4, 5), 2));
        assertArrayEquals(new int[] {0, 0, 4},
                Experiment.playMatch(new TestUtils.ScriptedAgent(0, 2, 3, 7, 8),
                        new TestUtils.ScriptedAgent(1, 4, 5, 6), 4));
    }

    @Test
    void playMatchWithNoGames()
    {
        assertArrayEquals(new int[] {0, 0, 0}, Experiment.playMatch(X_WINS, O_LOSES, 0));
    }

    @Test
    void playMatchRejectsNegativeGames()
    {
        assertThrows(IllegalArgumentException.class,
                () -> Experiment.playMatch(X_WINS, O_LOSES, -1));
    }

    @Test
    void formatRow()
    {
        assertEquals("| A vs B | 1 | 2 | 3 |", Experiment.formatRow("A vs B", new int[] {1, 2, 3}));
    }

    @Test
    void parseArguments()
    {
        assertEquals(Experiment.DEFAULT_GAMES, Experiment.parseGames(new String[0]));
        assertEquals(Experiment.DEFAULT_TIME_LIMIT_MILLIS, Experiment.parseTimeLimit(new String[0]));
        assertEquals(Experiment.DEFAULT_TIME_LIMIT_MILLIS,
                Experiment.parseTimeLimit(new String[] {"7"}));
        assertEquals(7, Experiment.parseGames(new String[] {"7", "30"}));
        assertEquals(30, Experiment.parseTimeLimit(new String[] {"7", "30"}));
        assertThrows(IllegalArgumentException.class, () -> Experiment.parseGames(new String[] {"0"}));
        assertThrows(IllegalArgumentException.class,
                () -> Experiment.parseGames(new String[] {"-3"}));
        assertThrows(NumberFormatException.class,
                () -> Experiment.parseGames(new String[] {"many"}));
    }

    @Test
    @Timeout(30)
    void mainPrintsATableOfResults()
    {
        String out = TestUtils.captureOutput(() -> Experiment.main(new String[] {"2", "5"}));
        assertTrue(out.contains("Games per match-up: 2, MCTS time per move: 5 ms"), out);
        assertTrue(out.contains("| Match-up | X wins | O wins | Draws |"), out);
        assertTrue(out.contains("| MCTS (X) vs Random (O) |"), out);
        assertTrue(out.contains("| Random (X) vs MCTS (O) |"), out);
        assertTrue(out.contains("| MCTS (X) vs MCTS (O) |"), out);
    }
}
