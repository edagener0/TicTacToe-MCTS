import static org.junit.jupiter.api.Assertions.*;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link MinimaxAgent}, the perfect player.
 *
 * @author Martim Neves
 */
class MinimaxAgentTest
{
    /** Shared reference, so that the values are computed only once. */
    private static final Minimax MINIMAX = new Minimax();

    @Test
    void nullArgumentsAreRejected()
    {
        assertThrows(IllegalArgumentException.class, () -> new MinimaxAgent(null, new Random()));
        assertThrows(IllegalArgumentException.class, () -> new MinimaxAgent(MINIMAX, null));
    }

    @Test
    void invalidLayoutsAreRejected()
    {
        MinimaxAgent agent = new MinimaxAgent(MINIMAX, new Random(1));
        assertThrows(IllegalArgumentException.class, () -> agent.play(null));
        assertThrows(IllegalStateException.class,
                () -> agent.play(TestUtils.boardOf(0, 3, 1, 4, 2)));
    }

    @Test
    void alwaysPlaysAnOptimalMove()
    {
        MinimaxAgent agent = new MinimaxAgent(MINIMAX, new Random(2));
        for (Ilayout layout : Minimax.reachablePositions(new Board()))
        {
            assertTrue(MINIMAX.optimalMoves(layout).contains(agent.play(layout)), layout.toString());
        }
    }

    @Test
    void everyOptimalMoveCanBeChosen()
    {
        MinimaxAgent agent = new MinimaxAgent(MINIMAX, new Random(3));
        Board centre = TestUtils.boardOf(4); // the four corners are optimal
        Set<Integer> seen = new HashSet<>();
        for (int i = 0; i < 200; i++)
        {
            seen.add(agent.play(centre));
        }
        assertEquals(Set.of(0, 2, 6, 8), seen);
    }

    @Test
    void doesNotChangeTheBoard()
    {
        Board board = TestUtils.boardOf(0, 4);
        Board before = board.clone();
        new MinimaxAgent(MINIMAX, new Random(4)).play(board);
        assertEquals(before, board);
        assertEquals(before.getTurn(), board.getTurn());
    }

    @Test
    void twoPerfectPlayersAlwaysDraw()
    {
        for (int game = 0; game < 20; game++)
        {
            IAgent x = new MinimaxAgent(MINIMAX, new Random(game));
            IAgent o = new MinimaxAgent(MINIMAX, new Random(100 + game));
            assertEquals(ID.Blank, Experiment.playGame(x, o), "game " + game);
        }
    }

    @Test
    void beatsTheRandomPlayerOrDraws()
    {
        IAgent perfect = new MinimaxAgent(MINIMAX, new Random(5));
        for (int game = 0; game < 20; game++)
        {
            IAgent random = new XAgent(new Random(game));
            assertNotEquals(ID.O, Experiment.playGame(perfect, random), "game " + game);
            assertNotEquals(ID.X, Experiment.playGame(random, perfect), "game " + game);
        }
    }
}
