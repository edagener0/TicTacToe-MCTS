/**
 * The tree policy of MCTS: UCT (Upper Confidence bounds applied to Trees).
 *
 * <p>
 * During selection, at each node, UCT picks the child to descend into by giving every child a
 * score that balances <em>exploitation</em> (children that won often) and <em>exploration</em>
 * (children that were tried only a few times). For a child {@code i}:
 * <ul>
 * <li>{@code w} is the win score of {@code i}, counted for MAX;</li>
 * <li>{@code n} is the number of simulations through {@code i};</li>
 * <li>{@code t} is the number of simulations through the parent of {@code i};</li>
 * <li>{@code c} is the exploration constant.</li>
 * </ul>
 *
 * <p>
 * Because wins are counted for MAX, the two players use mirrored formulas (Fig. 2 of the
 * assignment):
 * <ul>
 * <li>when it is MAX's turn at the parent, pick the child that <b>maximizes</b> the upper bound
 * {@code w/n + c * sqrt(ln t / n)};</li>
 * <li>when it is MIN's turn at the parent, pick the child that <b>minimizes</b> the lower bound
 * {@code w/n - c * sqrt(ln t / n)}.</li>
 * </ul>
 * In both cases a child that was never visited ({@code n = 0}) is picked first, because the
 * formulas are undefined for it.
 *
 * @author Martim Neves
 */
public final class UCT
{
    /** The usual exploration constant for rewards in {@code [0, 1]}: {@code sqrt(2)}. */
    public static final double DEFAULT_EXPLORATION = Math.sqrt(2);

    /** This is a utility class: it is not meant to be instantiated. */
    private UCT()
    {
    }

    /**
     * Computes the upper confidence bound used by MAX: {@code w/n + c * sqrt(ln t / n)}.
     *
     * @pre {@code 0 < nodeVisit <= totalVisit} and {@code c >= 0}.
     * @post nothing changes.
     * @param totalVisit the number of simulations through the parent ({@code t})
     * @param nodeWinScore the win score of the child, for MAX ({@code w})
     * @param nodeVisit the number of simulations through the child ({@code n})
     * @param c the exploration constant
     * @return the upper bound of the child's merit
     * @throws IllegalArgumentException if the preconditions do not hold
     */
    public static double upperBound(int totalVisit, double nodeWinScore, int nodeVisit, double c)
    {
        validate(totalVisit, nodeVisit, c);
        return nodeWinScore / nodeVisit + explorationTerm(totalVisit, nodeVisit, c);
    }

    /**
     * Computes the lower confidence bound used by MIN: {@code w/n - c * sqrt(ln t / n)}.
     *
     * @pre {@code 0 < nodeVisit <= totalVisit} and {@code c >= 0}.
     * @post nothing changes.
     * @param totalVisit the number of simulations through the parent ({@code t})
     * @param nodeWinScore the win score of the child, for MAX ({@code w})
     * @param nodeVisit the number of simulations through the child ({@code n})
     * @param c the exploration constant
     * @return the lower bound of the child's merit
     * @throws IllegalArgumentException if the preconditions do not hold
     */
    public static double lowerBound(int totalVisit, double nodeWinScore, int nodeVisit, double c)
    {
        validate(totalVisit, nodeVisit, c);
        return nodeWinScore / nodeVisit - explorationTerm(totalVisit, nodeVisit, c);
    }

    /**
     * Selects the child of {@code node} that the tree policy descends into.
     *
     * @pre {@code node != null}, {@code !node.isLeaf()}, {@code maxPlayer} is {@link ID#X} or
     *      {@link ID#O}, {@code c >= 0}, and every visited child has at most as many visits as
     *      {@code node}.
     * @post the tree is unchanged; the result is the first unvisited child if there is one;
     *       otherwise, the child with the highest {@link #upperBound} if it is {@code maxPlayer}'s
     *       turn at {@code node}, or with the lowest {@link #lowerBound} if not. Ties go to the
     *       first child.
     * @param node the node whose children are compared
     * @param maxPlayer the player the search is choosing a move for (MAX)
     * @param c the exploration constant
     * @return the selected child
     * @throws IllegalArgumentException if {@code node} is {@code null} or a leaf, or if
     *         {@code maxPlayer} is {@code null} or {@link ID#Blank}
     */
    public static Node findBestNodeWithUCT(Node node, ID maxPlayer, double c)
    {
        if (node == null || node.isLeaf())
        {
            throw new IllegalArgumentException("Node must have children.");
        }
        if (maxPlayer == null || maxPlayer == ID.Blank)
        {
            throw new IllegalArgumentException("MAX must be X or O.");
        }

        for (Node child : node.getChildren())
        {
            if (child.getState().getVisitCount() == 0)
            {
                return child;
            }
        }

        boolean isMaxTurn = node.getState().getPlayersTurn() == maxPlayer;
        int parentVisit = node.getState().getVisitCount();
        Node best = null;
        double bestValue = 0.0;
        for (Node child : node.getChildren())
        {
            State s = child.getState();
            double value = isMaxTurn
                    ? upperBound(parentVisit, s.getWinScore(), s.getVisitCount(), c)
                    : -lowerBound(parentVisit, s.getWinScore(), s.getVisitCount(), c);
            if (best == null || value > bestValue)
            {
                best = child;
                bestValue = value;
            }
        }
        return best;
    }

    /**
     * Computes the exploration term {@code c * sqrt(ln t / n)}.
     *
     * @pre {@code 0 < nodeVisit <= totalVisit} and {@code c >= 0}.
     * @post nothing changes.
     * @param totalVisit the number of simulations through the parent ({@code t})
     * @param nodeVisit the number of simulations through the child ({@code n})
     * @param c the exploration constant
     * @return the exploration term, which is {@code >= 0}
     */
    private static double explorationTerm(int totalVisit, int nodeVisit, double c)
    {
        return c * Math.sqrt(Math.log(totalVisit) / nodeVisit);
    }

    /**
     * Checks the arguments of the bound formulas.
     *
     * @pre true.
     * @post nothing changes.
     * @param totalVisit the number of simulations through the parent
     * @param nodeVisit the number of simulations through the child
     * @param c the exploration constant
     * @throws IllegalArgumentException if not {@code 0 < nodeVisit <= totalVisit}, or if
     *         {@code c} is negative or not a number
     */
    private static void validate(int totalVisit, int nodeVisit, double c)
    {
        if (nodeVisit <= 0 || nodeVisit > totalVisit)
        {
            throw new IllegalArgumentException("Visits must satisfy 0 < n <= t, got n = " + nodeVisit
                    + ", t = " + totalVisit + ".");
        }
        if (!(c >= 0.0))
        {
            throw new IllegalArgumentException("Exploration constant must be >= 0, got " + c + ".");
        }
    }
}
