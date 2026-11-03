/**
 * The information MCTS keeps about one position of the game: the game layout and the statistics
 * collected by the simulations that went through it.
 *
 * <ul>
 * <li>{@code visitCount} ({@code n}): how many simulations went through this position;</li>
 * <li>{@code winScore} ({@code w}): the sum of their rewards, always counted from the point of
 * view of MAX (the player the search is choosing a move for). A win for MAX is worth 1, a draw 0.5
 * and a loss 0, so {@code w / n} is in {@code [0, 1]}.</li>
 * </ul>
 *
 * @author Martim Neves
 */
public class State
{
    /** The game layout of this position. It is never changed. */
    private final Ilayout layout;

    /** Number of simulations that went through this position ({@code n}). */
    private int visitCount;

    /** Sum of the rewards of those simulations, from MAX's point of view ({@code w}). */
    private double winScore;

    /**
     * Creates the state of a position that no simulation has visited yet.
     *
     * @pre {@code layout != null}.
     * @post {@code getLayout() == layout}, {@code getVisitCount() == 0} and
     *       {@code getWinScore() == 0}.
     * @param layout the game layout of this position
     * @throws IllegalArgumentException if {@code layout} is {@code null}
     */
    public State(Ilayout layout)
    {
        if (layout == null)
        {
            throw new IllegalArgumentException("Invalid State: layout can't be null.");
        }
        this.layout = layout;
        this.visitCount = 0;
        this.winScore = 0.0;
    }

    /**
     * Gets the game layout of this position.
     *
     * @pre true.
     * @post the state is unchanged.
     * @return the layout
     */
    public Ilayout getLayout()
    {
        return layout;
    }

    /**
     * Tells whose turn it is in this position.
     *
     * @pre true.
     * @post the state is unchanged.
     * @return the player who makes the next move
     */
    public ID getPlayersTurn()
    {
        return layout.getTurn();
    }

    /**
     * Gets the move (cell index) that led to this position.
     *
     * @pre true.
     * @post the state is unchanged.
     * @return the index of the last move, or {@code -1} if no move was played yet
     */
    public int getMove()
    {
        return layout.getLastMove();
    }

    /**
     * Tells whether the game is over in this position (a terminal node of the game tree).
     *
     * @pre true.
     * @post the state is unchanged.
     * @return {@code true} if the game is over
     */
    public boolean isTerminal()
    {
        return layout.isGameOver();
    }

    /**
     * Gets the number of simulations that went through this position ({@code n}).
     *
     * @pre true.
     * @post the state is unchanged.
     * @return the visit count
     */
    public int getVisitCount()
    {
        return visitCount;
    }

    /**
     * Gets the sum of the rewards of the simulations that went through this position
     * ({@code w}).
     *
     * @pre true.
     * @post the state is unchanged.
     * @return the win score, from MAX's point of view
     */
    public double getWinScore()
    {
        return winScore;
    }

    /**
     * Records one more simulation through this position.
     *
     * @pre true.
     * @post {@code getVisitCount()} increased by 1.
     */
    public void incrementVisit()
    {
        visitCount++;
    }

    /**
     * Adds the reward of one simulation to the win score.
     *
     * @pre {@code 0 <= score <= 1}.
     * @post {@code getWinScore()} increased by {@code score}.
     * @param score the reward of the simulation, from MAX's point of view
     * @throws IllegalArgumentException if {@code score} is not in {@code [0, 1]}
     */
    public void addScore(double score)
    {
        if (!(score >= 0.0 && score <= 1.0))
        {
            throw new IllegalArgumentException("Score must be in [0, 1], got " + score + ".");
        }
        winScore += score;
    }
}
