import static org.junit.jupiter.api.Assertions.*;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link XAgent}, the random agent.
 *
 * @author Martim Neves
 */
class XAgentTest
{
    @Test
    void nullRandomIsRejected()
    {
        assertThrows(IllegalArgumentException.class, () -> new XAgent(null));
    }

    @Test
    void nullBoardIsRejected()
    {
        assertThrows(IllegalArgumentException.class, () -> new XAgent().play(null));
    }

    @Test
    void finishedGameIsRejected()
    {
        Board board = TestUtils.boardOf(0, 3, 1, 4, 2);
        assertThrows(IllegalStateException.class, () -> new XAgent().play(board));
    }

    @RepeatedTest(20)
    void playsAnAvailableMove()
    {
        Board board = TestUtils.boardOf(0, 4, 8);
        assertTrue(board.getAvailableMoves().contains(new XAgent().play(board)));
    }

    @Test
    void onlyMoveIsAlwaysChosen()
    {
        Board board = TestUtils.boardOf(0, 1, 2, 4, 3, 5, 7, 6);
        assertEquals(8, new XAgent(new Random(7)).play(board));
    }

    @Test
    void doesNotChangeTheBoard()
    {
        Board board = TestUtils.boardOf(4);
        Board before = board.clone();
        new XAgent().play(board);
        assertEquals(before, board);
        assertEquals(before.getTurn(), board.getTurn());
    }

    @Test
    void sameSeedGivesSameMoves()
    {
        XAgent a = new XAgent(new Random(123));
        XAgent b = new XAgent(new Random(123));
        Board board = new Board();
        for (int i = 0; i < 20; i++)
        {
            assertEquals(a.play(board), b.play(board));
        }
    }

    @Test
    void everyEmptyCellCanBeChosen()
    {
        XAgent agent = new XAgent(new Random(2026));
        Board board = new Board();
        Set<Integer> seen = new HashSet<>();
        for (int i = 0; i < 500; i++)
        {
            seen.add(agent.play(board));
        }
        assertEquals(board.getAvailableMoves(), seen);
    }
}
