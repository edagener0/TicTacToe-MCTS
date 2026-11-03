import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Unit tests for {@link State}.
 *
 * @author Martim Neves
 */
class StateTest
{
    @Test
    void nullLayoutIsRejected()
    {
        assertThrows(IllegalArgumentException.class, () -> new State(null));
    }

    @Test
    void newStateHasNoStatistics()
    {
        Board board = new Board();
        State state = new State(board);
        assertSame(board, state.getLayout());
        assertEquals(0, state.getVisitCount());
        assertEquals(0.0, state.getWinScore());
    }

    @Test
    void delegatesGameInformationToTheLayout()
    {
        State start = new State(new Board());
        assertEquals(ID.X, start.getPlayersTurn());
        assertEquals(-1, start.getMove());
        assertFalse(start.isTerminal());

        State afterMove = new State(TestUtils.boardOf(4));
        assertEquals(ID.O, afterMove.getPlayersTurn());
        assertEquals(4, afterMove.getMove());

        State finished = new State(TestUtils.boardOf(0, 3, 1, 4, 2));
        assertTrue(finished.isTerminal());
    }

    @Test
    void incrementVisitAddsOne()
    {
        State state = new State(new Board());
        state.incrementVisit();
        state.incrementVisit();
        assertEquals(2, state.getVisitCount());
    }

    @ParameterizedTest
    @ValueSource(doubles = {0.0, 0.5, 1.0})
    void addScoreAcceptsRewardsInZeroOne(double score)
    {
        State state = new State(new Board());
        state.addScore(score);
        state.addScore(score);
        assertEquals(2 * score, state.getWinScore());
    }

    @ParameterizedTest
    @ValueSource(doubles = {-0.001, 1.001, -1.0, 2.0, Double.NaN, Double.POSITIVE_INFINITY})
    void addScoreRejectsRewardsOutsideZeroOne(double score)
    {
        State state = new State(new Board());
        assertThrows(IllegalArgumentException.class, () -> state.addScore(score));
        assertEquals(0.0, state.getWinScore());
    }
}
