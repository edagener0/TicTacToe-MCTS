import java.util.HashSet;
import java.util.List;

/**
 * A layout (configuration) of a two-player, turn-based, k-in-a-row game played on an
 * {@code N x M} grid, such as Tic-Tac-Toe.
 *
 * <p>
 * This is the abstraction the search algorithms work on: they never touch the concrete board,
 * they only ask a layout whose turn it is, whether the game is over, who won, and which layouts
 * can be reached from it in one move ({@link #children()}).
 *
 * <p>
 * Cells are addressed by a single <em>index</em> that starts at {@code 0} in the top-left corner
 * and increases from left to right and from top to bottom. The cell in row {@code r} and column
 * {@code c} has index {@code r * M + c}.
 *
 * @author Martim Neves
 */
interface Ilayout
{
    /** Number of rows of the board. */
    int N = 3;

    /** Number of columns of the board. */
    int M = 3;

    /** Number of equal symbols in a row (horizontal, vertical or diagonal) needed to win. */
    int K = 3;

    /**
     * Places the symbol of the player whose turn it is on the cell with the given index and passes
     * the turn to the other player.
     *
     * @pre {@code 0 <= index < N * M} and {@code !isGameOver()}.
     * @post if the cell was blank, it now holds the symbol of the player who moved, the turn
     *       belongs to the other player and the game may be over; otherwise nothing changes.
     * @param index the position on the board (for example, index {@code M} is row 1, column 0)
     * @return {@code true} if the move was played; {@code false} if the cell was already taken
     * @throws IllegalArgumentException if {@code index} is outside the board
     * @throws IllegalStateException if the game is already over
     */
    boolean move(int index);

    /**
     * Tells whether the game has finished, either because a player won or because the board is
     * full.
     *
     * @pre true.
     * @post the layout is unchanged.
     * @return {@code true} if the game is over; {@code false} otherwise
     */
    boolean isGameOver();

    /**
     * Tells whose turn it is.
     *
     * @pre true.
     * @post the layout is unchanged.
     * @return the player who makes the next move ({@link ID#X} or {@link ID#O})
     */
    ID getTurn();

    /**
     * Tells who won the finished game.
     *
     * @pre {@code isGameOver()}.
     * @post the layout is unchanged.
     * @return the player who won, or {@link ID#Blank} if the game is a draw
     * @throws IllegalStateException if the game is not over yet
     */
    ID getWinner();

    /**
     * Gets the indexes of all the empty cells.
     *
     * @pre true.
     * @post the layout is unchanged; changing the returned set does not change the layout.
     * @return a new set with the indexes of the empty cells
     */
    HashSet<Integer> getAvailableMoves();

    /**
     * Gets the index of the last cell that was played.
     *
     * <p>
     * The search uses it to know which move leads from a layout to one of its
     * {@link #children()}.
     *
     * @pre true.
     * @post the layout is unchanged.
     * @return the index of the last move, or {@code -1} if no move has been played yet
     */
    int getLastMove();

    /**
     * Generates every layout that can be reached from this one with a single move (the
     * successors of this layout in the game tree).
     *
     * @pre true.
     * @post this layout is unchanged; the result has one new layout per empty cell, ordered by
     *       increasing index, and is empty if the game is over.
     * @return the children of the receiver
     */
    List<Ilayout> children();

    /**
     * Makes an independent copy of this layout. The simulations of MCTS copy the layout once and
     * then play random moves on the copy, instead of generating every successor at each step.
     *
     * @pre true.
     * @post this layout is unchanged; the result is equal to it, has the same turn and state, and
     *       changing one never changes the other.
     * @return a deep copy of this layout
     */
    Ilayout clone();
}
