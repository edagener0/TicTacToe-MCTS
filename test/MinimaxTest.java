import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link Minimax}.
 *
 * @author Martim Neves
 */
class MinimaxTest
{
    @Test
    void emptyBoardIsADraw()
    {
        assertEquals(Minimax.DRAW, new Minimax().value(new Board()));
    }

    @Test
    void finishedGamesAreValuedForThePlayerToMove()
    {
        Minimax minimax = new Minimax();
        // X just won: O is to move and has lost.
        assertEquals(Minimax.LOSS, minimax.value(TestUtils.boardOf(0, 3, 1, 4, 2)));
        assertEquals(Minimax.DRAW, minimax.value(TestUtils.boardOf(0, 1, 2, 4, 3, 5, 7, 6, 8)));
    }

    @Test
    void positionWithAnImmediateWinIsWon()
    {
        assertEquals(Minimax.WIN, new Minimax().value(TestUtils.boardOf(0, 3, 1, 4)));
    }

    @Test
    void positionWithTwoThreatsIsLostForThePlayerToMove()
    {
        // X on 0, 4 and 6 threatens 3 (column 0-3-6) and 2 (diagonal 2-4-6); O has no threat of
        // its own and cannot block both.
        assertEquals(Minimax.LOSS, new Minimax().value(TestUtils.boardOf(0, 1, 4, 8, 6)));
    }

    @Test
    void valueIsMemoizedAndStable()
    {
        Minimax minimax = new Minimax();
        Board board = TestUtils.boardOf(4);
        int first = minimax.value(board);
        assertEquals(first, minimax.value(board));
        assertEquals(first, minimax.value(TestUtils.boardOf(4)));
    }

    @Test
    void optimalRepliesToTheOpenings()
    {
        Minimax minimax = new Minimax();
        assertEquals(Set.of(0, 1, 2, 3, 4, 5, 6, 7, 8), minimax.optimalMoves(new Board()));
        assertEquals(Set.of(4), minimax.optimalMoves(TestUtils.boardOf(0)));
        assertEquals(Set.of(0, 2, 6, 8), minimax.optimalMoves(TestUtils.boardOf(4)));
        assertEquals(Set.of(0, 2, 4, 7), minimax.optimalMoves(TestUtils.boardOf(1)));
        assertEquals(Set.of(1, 3, 5, 7), minimax.optimalMoves(TestUtils.boardOf(0, 4, 8)));
    }

    @Test
    void optimalMovesOfAWonPositionKeepTheWin()
    {
        assertEquals(Set.of(2), new Minimax().optimalMoves(TestUtils.boardOf(0, 3, 1, 4)));
    }

    @Test
    void criticalPositions()
    {
        Minimax minimax = new Minimax();
        assertFalse(minimax.isCritical(new Board()));
        assertTrue(minimax.isCritical(TestUtils.boardOf(0)));
    }

    @Test
    void finishedGameHasNoOptimalMoves()
    {
        Minimax minimax = new Minimax();
        Board won = TestUtils.boardOf(0, 3, 1, 4, 2);
        assertThrows(IllegalStateException.class, () -> minimax.optimalMoves(won));
        assertThrows(IllegalStateException.class, () -> minimax.isCritical(won));
    }

    @Test
    void nullIsRejected()
    {
        Minimax minimax = new Minimax();
        assertThrows(IllegalArgumentException.class, () -> minimax.value(null));
        assertThrows(IllegalArgumentException.class, () -> minimax.optimalMoves(null));
        assertThrows(IllegalArgumentException.class, () -> Minimax.reachablePositions(null));
    }

    @Test
    void ticTacToeHas4520NonTerminalPositionsAnd3191CriticalOnes()
    {
        Minimax minimax = new Minimax();
        List<Ilayout> positions = Minimax.reachablePositions(new Board());
        assertEquals(4520, positions.size());
        assertEquals(new Board(), positions.get(0));
        assertEquals(3191, positions.stream().filter(minimax::isCritical).count());
        assertEquals(positions.size(), Set.copyOf(positions).size());
    }

    @Test
    void reachablePositionsOfAFinishedGameIsEmpty()
    {
        assertTrue(Minimax.reachablePositions(TestUtils.boardOf(0, 3, 1, 4, 2)).isEmpty());
    }
}
