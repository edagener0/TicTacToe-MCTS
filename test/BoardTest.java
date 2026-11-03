import static org.junit.jupiter.api.Assertions.*;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Unit tests for {@link Board}.
 *
 * @author Martim Neves
 */
class BoardTest
{
    /** Every index of the board. */
    private static final Set<Integer> ALL_CELLS =
            IntStream.range(0, Ilayout.N * Ilayout.M).boxed().collect(Collectors.toSet());

    /** A full game that ends in a draw: X 0,2,3,7,8 and O 1,4,5,6. */
    private static final int[] DRAW_GAME = {0, 1, 2, 4, 3, 5, 7, 6, 8};

    @Nested
    @DisplayName("A new board")
    class NewBoard
    {
        @Test
        void isEmptyWithEveryMoveAvailable()
        {
            Board board = new Board();
            assertEquals(ALL_CELLS, board.getAvailableMoves());
            for (int i = 0; i < Ilayout.N * Ilayout.M; i++)
            {
                assertTrue(board.isBlank(i));
            }
        }

        @Test
        void startsWithXAndIsNotOver()
        {
            Board board = new Board();
            assertEquals(ID.X, board.getTurn());
            assertFalse(board.isGameOver());
            assertEquals(-1, board.getLastMove());
        }

        @Test
        void hasNoWinnerYet()
        {
            Board board = new Board();
            IllegalStateException e = assertThrows(IllegalStateException.class, board::getWinner);
            assertEquals("Not over yet!", e.getMessage());
        }

        @Test
        void printsAsBlankCells()
        {
            assertEquals("- - - \n- - - \n- - - ", new Board().toString());
        }
    }

    @Nested
    @DisplayName("Playing moves")
    class Moves
    {
        @Test
        void validMoveFillsCellAndPassesTurn()
        {
            Board board = new Board();
            assertTrue(board.move(4));
            assertFalse(board.isBlank(4));
            assertEquals(ID.O, board.getTurn());
            assertEquals(4, board.getLastMove());
            assertFalse(board.getAvailableMoves().contains(4));
            assertEquals(8, board.getAvailableMoves().size());

            assertTrue(board.move(0));
            assertEquals(ID.X, board.getTurn());
            assertEquals(0, board.getLastMove());
        }

        @Test
        void takenCellIsRejectedWithoutChangingTheBoard()
        {
            Board board = TestUtils.boardOf(4);
            Board before = board.clone();

            assertFalse(board.move(4));
            assertEquals(before, board);
            assertEquals(ID.O, board.getTurn());
            assertEquals(4, board.getLastMove());
            assertEquals(before.getAvailableMoves(), board.getAvailableMoves());
        }

        @ParameterizedTest
        @ValueSource(ints = {-1, 9, 100, Integer.MIN_VALUE})
        void indexOutsideBoardIsRejected(int index)
        {
            Board board = new Board();
            assertThrows(IllegalArgumentException.class, () -> board.move(index));
            assertEquals(new Board(), board);
        }

        @ParameterizedTest
        @CsvSource({"-1, 0", "3, 0", "0, -1", "0, 3", "-1, -1", "3, 3"})
        void coordinatesOutsideBoardAreRejected(int x, int y)
        {
            Board board = new Board();
            assertThrows(IllegalArgumentException.class, () -> board.move(x, y));
        }

        @ParameterizedTest
        @CsvSource({"0, 0, 0", "2, 0, 2", "0, 1, 3", "1, 1, 4", "0, 2, 6", "2, 2, 8", "1, 2, 7"})
        void coordinatesMapToIndexRowTimesWidthPlusColumn(int x, int y, int index)
        {
            Board board = new Board();
            assertTrue(board.move(x, y));
            assertEquals(index, board.getLastMove());
            assertFalse(board.isBlank(index));
            assertFalse(board.getAvailableMoves().contains(index));
        }

        @Test
        void moveAfterGameOverIsRejected()
        {
            Board board = TestUtils.boardOf(0, 3, 1, 4, 2);
            assertTrue(board.isGameOver());
            assertThrows(IllegalStateException.class, () -> board.move(8));
            assertThrows(IllegalStateException.class, () -> board.move(2, 2));
        }

        @Test
        void takenCellAfterGameOverStillReportsGameOver()
        {
            Board board = TestUtils.boardOf(0, 3, 1, 4, 2);
            assertThrows(IllegalStateException.class, () -> board.move(0));
        }
    }

    @Nested
    @DisplayName("Ending the game")
    class Ending
    {
        @ParameterizedTest(name = "X wins on line {0}-{1}-{2}")
        @CsvSource({
            "0, 1, 2", "3, 4, 5", "6, 7, 8", // rows
            "0, 3, 6", "1, 4, 7", "2, 5, 8", // columns
            "0, 4, 8", "2, 4, 6"             // diagonals
        })
        void xWinsOnEveryLine(int a, int b, int c)
        {
            // O plays two cells off the line that do not form a line themselves.
            int[] others = IntStream.range(0, 9).filter(i -> i != a && i != b && i != c).toArray();
            Board board = TestUtils.boardOf(a, others[0], b, others[others.length - 1]);
            assertFalse(board.isGameOver());

            assertTrue(board.move(c));
            assertTrue(board.isGameOver());
            assertEquals(ID.X, board.getWinner());
        }

        @Test
        void oWins()
        {
            Board board = TestUtils.boardOf(0, 3, 1, 4, 8, 5);
            assertTrue(board.isGameOver());
            assertEquals(ID.O, board.getWinner());
        }

        @Test
        void winIsFoundWhenTheMiddleOfTheLineIsPlayedLast()
        {
            Board board = TestUtils.boardOf(0, 3, 2, 4, 1);
            assertTrue(board.isGameOver());
            assertEquals(ID.X, board.getWinner());
        }

        @Test
        void winOnAntiDiagonalFromItsMiddle()
        {
            Board board = TestUtils.boardOf(2, 0, 6, 1, 4);
            assertEquals(ID.X, board.getWinner());
        }

        @Test
        void twoInARowIsNotAWin()
        {
            Board board = TestUtils.boardOf(0, 3, 1);
            assertFalse(board.isGameOver());
        }

        @Test
        void fullBoardWithoutLineIsADraw()
        {
            Board board = TestUtils.boardOf(DRAW_GAME);
            assertTrue(board.isGameOver());
            assertEquals(ID.Blank, board.getWinner());
            assertTrue(board.getAvailableMoves().isEmpty());
        }

        @Test
        void eightMovesWithoutLineIsNotOver()
        {
            Board board = TestUtils.boardOf(0, 1, 2, 4, 3, 5, 7, 6);
            assertFalse(board.isGameOver());
            assertEquals(Set.of(8), board.getAvailableMoves());
        }

        @Test
        void winOnTheLastCellIsAWinNotADraw()
        {
            Board board = TestUtils.boardOf(0, 2, 1, 3, 4, 6, 5, 7, 8);
            assertTrue(board.getAvailableMoves().isEmpty());
            assertTrue(board.isGameOver());
            assertEquals(ID.X, board.getWinner());
        }

        @Test
        void turnStillAlternatesAfterTheLastMove()
        {
            Board board = TestUtils.boardOf(0, 3, 1, 4, 2);
            assertEquals(ID.O, board.getTurn());
        }
    }

    @Nested
    @DisplayName("Reset")
    class Reset
    {
        @Test
        void resetRestoresANewBoard()
        {
            Board board = TestUtils.boardOf(0, 3, 1, 4, 2);
            board.reset();
            assertEquals(new Board(), board);
            assertEquals(ID.X, board.getTurn());
            assertFalse(board.isGameOver());
            assertEquals(-1, board.getLastMove());
            assertEquals(ALL_CELLS, board.getAvailableMoves());
            assertThrows(IllegalStateException.class, board::getWinner);
        }
    }

    @Nested
    @DisplayName("Copies and views")
    class Copies
    {
        @Test
        void availableMovesIsACopy()
        {
            Board board = new Board();
            HashSet<Integer> moves = board.getAvailableMoves();
            moves.clear();
            assertEquals(ALL_CELLS, board.getAvailableMoves());
        }

        @Test
        void cloneIsEqualButIndependent()
        {
            Board board = TestUtils.boardOf(0, 4);
            Board copy = board.clone();

            assertNotSame(board, copy);
            assertEquals(board, copy);
            assertEquals(board.getTurn(), copy.getTurn());
            assertEquals(board.getLastMove(), copy.getLastMove());
            assertEquals(board.getAvailableMoves(), copy.getAvailableMoves());

            copy.move(8);
            assertTrue(board.isBlank(8));
            assertTrue(board.getAvailableMoves().contains(8));
            assertEquals(ID.X, board.getTurn());
            assertNotEquals(board, copy);

            board.move(2);
            assertTrue(copy.isBlank(2));
        }

        @Test
        void cloneOfFinishedGameKeepsTheResult()
        {
            Board copy = TestUtils.boardOf(0, 3, 1, 4, 2).clone();
            assertTrue(copy.isGameOver());
            assertEquals(ID.X, copy.getWinner());
        }
    }

    @Nested
    @DisplayName("Children")
    class Children
    {
        @Test
        void emptyBoardHasOneChildPerCellInIndexOrder()
        {
            Board board = new Board();
            List<Ilayout> children = board.children();

            assertEquals(9, children.size());
            for (int i = 0; i < children.size(); i++)
            {
                Ilayout child = children.get(i);
                assertEquals(i, child.getLastMove());
                assertEquals(ID.O, child.getTurn());
                assertEquals(8, child.getAvailableMoves().size());
                assertEquals(TestUtils.boardOf(i), child);
            }
        }

        @Test
        void childrenDoNotChangeTheParent()
        {
            Board board = TestUtils.boardOf(4);
            Board before = board.clone();
            board.children();
            assertEquals(before, board);
            assertEquals(before.getTurn(), board.getTurn());
            assertEquals(before.getAvailableMoves(), board.getAvailableMoves());
        }

        @Test
        void partialBoardHasOneChildPerEmptyCell()
        {
            Board board = TestUtils.boardOf(0, 4, 8);
            List<Integer> moves = board.children().stream().map(Ilayout::getLastMove).toList();
            assertEquals(List.of(1, 2, 3, 5, 6, 7), moves);
        }

        @Test
        void winningChildIsGameOver()
        {
            Board board = TestUtils.boardOf(0, 3, 1, 4);
            Ilayout winning = board.children().stream()
                    .filter(c -> c.getLastMove() == 2).findFirst().orElseThrow();
            assertTrue(winning.isGameOver());
            assertEquals(ID.X, winning.getWinner());
        }

        @Test
        void finishedGameHasNoChildren()
        {
            assertTrue(TestUtils.boardOf(0, 3, 1, 4, 2).children().isEmpty());
            assertTrue(TestUtils.boardOf(DRAW_GAME).children().isEmpty());
        }
    }

    @Nested
    @DisplayName("Equality, hashing and printing")
    class Equality
    {
        @Test
        void equalsComparesCells()
        {
            Board a = TestUtils.boardOf(0, 4);
            Board b = TestUtils.boardOf(0, 4);
            Board c = TestUtils.boardOf(4, 0);

            assertEquals(a, a);
            assertEquals(a, b);
            assertEquals(a.hashCode(), b.hashCode());
            assertNotEquals(a, c);
            assertNotEquals(a, null);
            assertNotEquals(a, "a board");
        }

        @Test
        void sameCellsReachedInDifferentOrderAreEqual()
        {
            assertEquals(TestUtils.boardOf(0, 4, 8), TestUtils.boardOf(8, 4, 0));
        }

        @Test
        void differenceInLastCellIsDetected()
        {
            assertNotEquals(TestUtils.boardOf(8), TestUtils.boardOf(7));
        }

        @Test
        void printsSymbols()
        {
            Board board = TestUtils.boardOf(0, 4, 8);
            assertEquals("X - - \n- O - \n- - X ", board.toString());
        }
    }

    @Nested
    @DisplayName("isBlank")
    class IsBlank
    {
        @ParameterizedTest
        @ValueSource(ints = {-1, 9})
        void indexOutsideBoardIsRejected(int index)
        {
            assertThrows(IllegalArgumentException.class, () -> new Board().isBlank(index));
        }

        @Test
        void reportsTakenAndEmptyCells()
        {
            Board board = TestUtils.boardOf(5);
            assertFalse(board.isBlank(5));
            assertTrue(board.isBlank(3));
        }
    }
}
