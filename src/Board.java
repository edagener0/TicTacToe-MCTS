import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;

/**
 * A Tic-Tac-Toe board: an {@code N x M} grid where two players, {@link ID#X} and {@link ID#O},
 * take turns placing their symbol, and the first to get {@code K} symbols in a row (horizontally,
 * vertically or diagonally) wins. If the board fills up with no winner, the game is a draw.
 *
 * <p>
 * X always moves first. A board is mutable: {@link #move(int)} changes it. The search algorithms
 * never change the board they are given; they use {@link #children()} and {@link #clone()},
 * which return new boards.
 *
 * <p>
 * The class is {@code final}: nothing needs to extend it, and that keeps {@link #clone()} and the
 * call to {@link #reset()} in the constructor safe.
 *
 * @author Martim Neves
 */
public final class Board implements Ilayout, Cloneable
{
    /** Value of {@link #lastMove} when no move has been played yet. */
    private static final int NO_MOVE = -1;

    /** Directions to look for a line: horizontal, vertical, main diagonal and anti-diagonal. */
    private static final int[][] DIRECTIONS = {{1, 0}, {0, 1}, {1, 1}, {1, -1}};

    /** The cells, indexed as {@code board[row][column]}. */
    private ID[][] board;

    /** The player who makes the next move. */
    private ID playersTurn;

    /** The winner, or {@link ID#Blank} while there is none (or if the game is a draw). */
    private ID winner;

    /** Indexes of the empty cells. */
    private HashSet<Integer> movesAvailable;

    /** Number of moves played so far. */
    private int moveCount;

    /** Whether the game has finished. */
    private boolean gameOver;

    /** Index of the last cell played, or {@link #NO_MOVE}. */
    private int lastMove;

    /**
     * Creates an empty board where it is X's turn.
     *
     * @pre true.
     * @post every cell is blank, every move is available, it is X's turn and the game is not over.
     */
    public Board()
    {
        board = new ID[N][M];
        movesAvailable = new HashSet<>();
        reset();
    }

    /**
     * Sets every cell to blank and makes every move available (all the moves are available at the
     * start of the game).
     *
     * @pre true.
     * @post every cell is blank and every index in {@code [0, N * M)} is available.
     */
    private void initialize()
    {
        for (int row = 0; row < N; row++)
            for (int col = 0; col < M; col++)
            {
                board[row][col] = ID.Blank;
            }
        movesAvailable.clear();

        for (int i = 0; i < N * M; i++)
        {
            movesAvailable.add(i);
        }
    }

    /**
     * Restarts the game with a new blank board.
     *
     * @pre true.
     * @post the board is in the same state as a newly created {@code Board}.
     */
    public void reset()
    {
        moveCount = 0;
        gameOver = false;
        playersTurn = ID.X;
        winner = ID.Blank;
        lastMove = NO_MOVE;
        initialize();
    }

    /**
     * Places an X or an O on the cell with the given index, depending on whose turn it is.
     *
     * @pre {@code 0 <= index < N * M} and {@code !isGameOver()}.
     * @post same as {@link #move(int, int)} with {@code x = index % M} and {@code y = index / M}.
     * @param index position that starts at 0 and increases from left to right and from top to
     *        bottom
     * @return {@code true} if the move was played; {@code false} if the cell was already taken
     * @throws IllegalArgumentException if {@code index} is outside the board
     * @throws IllegalStateException if the game is already over
     */
    @Override
    public boolean move(int index)
    {
        validateIndex(index);
        return move(index % M, index / M);
    }

    /**
     * Places an X or an O on the given cell, depending on whose turn it is, then checks whether
     * that move ended the game.
     *
     * @pre {@code 0 <= x < M}, {@code 0 <= y < N} and {@code !isGameOver()}.
     * @post if the cell was blank: it holds the symbol of the player who moved, that cell is no
     *       longer available, it is the last move, the turn passed to the other player, and the
     *       game is over if the move made {@code K} in a row (that player won) or filled the board
     *       (a draw). If the cell was taken, nothing changes.
     * @param x the column of the cell
     * @param y the row of the cell
     * @return {@code true} if the move was played; {@code false} if the cell was already taken
     * @throws IllegalArgumentException if the cell is outside the board
     * @throws IllegalStateException if the game is already over
     */
    public boolean move(int x, int y)
    {
        if (x < 0 || x >= M || y < 0 || y >= N)
        {
            throw new IllegalArgumentException("Cell (" + x + ", " + y + ") is outside the board.");
        }

        if (gameOver)
        {
            throw new IllegalStateException("Game over. No more moves can be played.");
        }

        if (board[y][x] != ID.Blank)
        {
            return false;
        }

        board[y][x] = playersTurn;
        moveCount++;
        lastMove = y * M + x;
        movesAvailable.remove(lastMove);

        if (isWinningMove(x, y))
        {
            winner = playersTurn;
            gameOver = true;
        }
        else if (moveCount == N * M)
        {
            // The board is full and nobody won: the game is a draw.
            winner = ID.Blank;
            gameOver = true;
        }

        playersTurn = (playersTurn == ID.X) ? ID.O : ID.X;
        return true;
    }

    /**
     * Checks whether the symbol on the given cell is part of a line of at least {@code K} equal
     * symbols, in any of the four directions.
     *
     * <p>
     * Only lines through the last move need to be checked: any other line was already checked when
     * an earlier move was played.
     *
     * @pre the cell {@code (x, y)} is inside the board and is not blank.
     * @post the board is unchanged.
     * @param x the column of the cell just played
     * @param y the row of the cell just played
     * @return {@code true} if the move at {@code (x, y)} wins the game
     */
    private boolean isWinningMove(int x, int y)
    {
        for (int[] d : DIRECTIONS)
        {
            int inLine = 1 + countInDirection(x, y, d[0], d[1]) + countInDirection(x, y, -d[0], -d[1]);
            if (inLine >= K)
            {
                return true;
            }
        }
        return false;
    }

    /**
     * Counts how many consecutive cells, starting next to {@code (x, y)} and walking in direction
     * {@code (dx, dy)}, hold the same symbol as {@code (x, y)}.
     *
     * @pre the cell {@code (x, y)} is inside the board; {@code (dx, dy) != (0, 0)}.
     * @post the board is unchanged.
     * @param x the starting column
     * @param y the starting row
     * @param dx the column step
     * @param dy the row step
     * @return the number of equal symbols found before reaching a different cell or the edge
     */
    private int countInDirection(int x, int y, int dx, int dy)
    {
        ID symbol = board[y][x];
        int count = 0;
        int cx = x + dx;
        int cy = y + dy;
        while (cx >= 0 && cx < M && cy >= 0 && cy < N && board[cy][cx] == symbol)
        {
            count++;
            cx += dx;
            cy += dy;
        }
        return count;
    }

    /**
     * Checks whether the game is over (there is a winner or a draw).
     *
     * @pre true.
     * @post the board is unchanged.
     * @return {@code true} if the game is over
     */
    @Override
    public boolean isGameOver()
    {
        return gameOver;
    }

    /**
     * Checks whose turn it is.
     *
     * @pre true.
     * @post the board is unchanged.
     * @return the player who makes the next move
     */
    @Override
    public ID getTurn()
    {
        return playersTurn;
    }

    /**
     * Tells who won the finished game.
     *
     * @pre {@code isGameOver()}.
     * @post the board is unchanged.
     * @return the player who won, or {@link ID#Blank} if the game is a draw
     * @throws IllegalStateException if the game is not over yet
     */
    @Override
    public ID getWinner()
    {
        if (!gameOver)
        {
            throw new IllegalStateException("Not over yet!");
        }
        return winner;
    }

    /**
     * Gets the indexes of all the positions on the board that are empty.
     *
     * @pre true.
     * @post the board is unchanged; changing the returned set does not change the board.
     * @return a new set with the indexes of the empty cells
     */
    @Override
    public HashSet<Integer> getAvailableMoves()
    {
        return new HashSet<>(movesAvailable);
    }

    /**
     * Gets the index of the last cell that was played.
     *
     * @pre true.
     * @post the board is unchanged.
     * @return the index of the last move, or {@code -1} if no move has been played yet
     */
    @Override
    public int getLastMove()
    {
        return lastMove;
    }

    /**
     * Makes a deep copy of the board: changing the copy never changes the original, and the other
     * way round.
     *
     * @pre true.
     * @post the result {@code equals} this board and has the same turn, winner, available moves,
     *       move count, game-over flag and last move, but shares no mutable state with it.
     * @return a deep copy of the board
     */
    @Override
    public Board clone()
    {
        return new Board(this);
    }

    /**
     * Copy constructor used by {@link #clone()}. Since the class is {@code final}, copying through
     * a constructor is safe and avoids the unchecked {@code CloneNotSupportedException} of
     * {@code super.clone()}.
     *
     * @pre {@code other != null}.
     * @post this board equals {@code other} in every field and shares no mutable state with it.
     * @param other the board to copy
     */
    private Board(Board other)
    {
        board = new ID[N][];
        for (int row = 0; row < N; row++)
            board[row] = other.board[row].clone();

        playersTurn = other.playersTurn;
        winner = other.winner;
        movesAvailable = new HashSet<>(other.movesAvailable);
        moveCount = other.moveCount;
        gameOver = other.gameOver;
        lastMove = other.lastMove;
    }

    /**
     * Builds a text picture of the board: one line per row, with {@code X}, {@code O} or
     * {@code -} (blank) for each cell, separated by spaces.
     *
     * @pre true.
     * @post the board is unchanged.
     * @return the text picture of the board
     */
    @Override
    public String toString()
    {
        StringBuilder sb = new StringBuilder();

        for (int y = 0; y < N; y++)
        {
            for (int x = 0; x < M; x++)
            {
                if (board[y][x] == ID.Blank)
                {
                    sb.append("-");
                }
                else
                {
                    sb.append(board[y][x].name());
                }
                sb.append(" ");
            }
            if (y != N - 1)
            {
                sb.append("\n");
            }
        }
        return sb.toString();
    }

    /**
     * Generates every board that can be reached from this one with a single move: one child per
     * empty cell, where the player whose turn it is has played on that cell.
     *
     * @pre true.
     * @post this board is unchanged; the result has one new board per empty cell, ordered by
     *       increasing index of the cell played, and is empty if the game is over.
     * @return the children of the receiver
     */
    @Override
    public List<Ilayout> children()
    {
        List<Ilayout> children = new ArrayList<>();
        if (gameOver)
        {
            return children;
        }

        for (int index = 0; index < N * M; index++)
        {
            if (isBlank(index))
            {
                Board child = clone();
                child.move(index);
                children.add(child);
            }
        }
        return children;
    }

    /**
     * Two boards are equal when every cell holds the same symbol. Since X always starts, equal
     * cells also mean the same turn, move count, winner and game-over state.
     *
     * @pre true.
     * @post the board is unchanged.
     * @param other the object to compare with
     * @return {@code true} if {@code other} is a {@code Board} with the same cells
     */
    @Override
    public boolean equals(Object other)
    {
        if (other == this)
            return true;
        if (other == null)
            return false;
        if (getClass() != other.getClass())
            return false;
        Board that = (Board) other;

        for (int row = 0; row < N; row++)
            for (int col = 0; col < M; col++)
                if (board[row][col] != that.board[row][col])
                    return false;
        return true;
    }

    /**
     * Computes a hash code from the cells, consistent with {@link #equals(Object)}.
     *
     * @pre true.
     * @post the board is unchanged.
     * @return the hash code of the board
     */
    @Override
    public int hashCode()
    {
        return Arrays.deepHashCode(board);
    }

    /**
     * Checks whether the cell with the given index is empty.
     *
     * @pre {@code 0 <= index < N * M}.
     * @post the board is unchanged.
     * @param index the index of the cell
     * @return {@code true} if the cell is blank
     * @throws IllegalArgumentException if {@code index} is outside the board
     */
    public boolean isBlank(int index)
    {
        validateIndex(index);
        return board[index / M][index % M] == ID.Blank;
    }

    /**
     * Checks that an index refers to a cell of the board.
     *
     * @pre true.
     * @post the board is unchanged.
     * @param index the index to check
     * @throws IllegalArgumentException if {@code index} is not in {@code [0, N * M)}
     */
    private static void validateIndex(int index)
    {
        if (index < 0 || index >= N * M)
        {
            throw new IllegalArgumentException(
                    "Index " + index + " is outside the board [0, " + (N * M - 1) + "].");
        }
    }
}
