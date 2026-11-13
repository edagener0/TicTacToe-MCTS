import java.util.List;
import java.util.Random;
import java.util.concurrent.TimeUnit;

/**
 * An agent that chooses its moves with Monte Carlo Tree Search (MCTS).
 *
 * <p>
 * Starting from a tree that only has the current position, MCTS repeats four phases until the
 * resource runs out (a time limit or, with {@link #withSimulationLimit}, a number of simulations):
 * <ol>
 * <li><b>Selection</b>: descend from the root with the tree policy (by default {@link UCT}) until
 * reaching a leaf;</li>
 * <li><b>Expansion</b>: if the leaf is not terminal, attach all its successors;</li>
 * <li><b>Simulation</b>: for each new successor, play random moves until the game ends (for a
 * terminal leaf, its known result is used instead);</li>
 * <li><b>Backpropagation</b>: for each simulation, add one visit and its result to every node on
 * the path from where it started back to the root.</li>
 * </ol>
 * Finally, it plays the move whose node has the highest number of playouts.
 *
 * <p>
 * Results are always counted from the point of view of MAX, the player whose turn it is at the
 * root: {@value #WIN} for a MAX win, {@value #DRAW} for a draw and {@value #LOSS} for a MAX loss.
 *
 * @author Martim Neves
 */
public class MonteCarloTreeSearch implements IAgent
{
    /** Reward of a simulation that MAX wins. */
    public static final double WIN = 1.0;

    /** Reward of a simulation that ends in a draw. */
    public static final double DRAW = 0.5;

    /** Reward of a simulation that MAX loses. */
    public static final double LOSS = 0.0;

    /** Number of cells of the board: the moves are the indexes {@code 0 .. CELLS - 1}. */
    private static final int CELLS = Ilayout.N * Ilayout.M;

    /** How long, in nanoseconds, each search may run ({@link Long#MAX_VALUE} for no limit). */
    private final long timeLimitNanos;

    /**
     * How many simulations each search may run ({@link Integer#MAX_VALUE} for no limit). The
     * search stops as soon as the root has at least this many visits.
     */
    private final int simulationLimit;

    /** The exploration constant {@code c} of the UCT formula. */
    private final double explorationConstant;

    /** Source of randomness of the simulations. */
    private final Random random;

    /** The rule used in the selection phase. */
    private final TreePolicy treePolicy;

    /**
     * Creates an MCTS agent with the default exploration constant ({@link UCT#DEFAULT_EXPLORATION})
     * and an unseeded source of randomness.
     *
     * @pre {@code timeLimitMillis > 0}.
     * @post the agent searches for {@code timeLimitMillis} milliseconds per move.
     * @param timeLimitMillis the time budget of each search, in milliseconds
     * @throws IllegalArgumentException if {@code timeLimitMillis <= 0}
     */
    public MonteCarloTreeSearch(long timeLimitMillis)
    {
        this(timeLimitMillis, UCT.DEFAULT_EXPLORATION, new Random());
    }

    /**
     * Creates an MCTS agent that uses the UCT tree policy
     * ({@link UCT#findBestNodeWithUCT(Node, ID, double)}).
     *
     * @pre {@code timeLimitMillis > 0}, {@code explorationConstant >= 0} and
     *      {@code random != null}.
     * @post the agent searches for {@code timeLimitMillis} milliseconds per move, uses
     *       {@code explorationConstant} as {@code c} and {@code random} in the simulations.
     * @param timeLimitMillis the time budget of each search, in milliseconds
     * @param explorationConstant the exploration constant {@code c} of the UCT formula
     * @param random the source of randomness of the simulations
     * @throws IllegalArgumentException if any precondition does not hold
     */
    public MonteCarloTreeSearch(long timeLimitMillis, double explorationConstant, Random random)
    {
        this(timeLimitMillis, explorationConstant, random, UCT::findBestNodeWithUCT);
    }

    /**
     * Creates an MCTS agent with the given tree policy. Everything else in the search is the same,
     * so different policies can be compared fairly.
     *
     * @pre {@code timeLimitMillis > 0}, {@code explorationConstant >= 0}, {@code random != null}
     *      and {@code treePolicy != null}.
     * @post the agent searches for {@code timeLimitMillis} milliseconds per move, uses
     *       {@code explorationConstant} as {@code c}, {@code random} in the simulations and
     *       {@code treePolicy} in the selection phase.
     * @param timeLimitMillis the time budget of each search, in milliseconds
     * @param explorationConstant the exploration constant {@code c}
     * @param random the source of randomness of the simulations
     * @param treePolicy the rule used in the selection phase
     * @throws IllegalArgumentException if any precondition does not hold
     */
    public MonteCarloTreeSearch(long timeLimitMillis, double explorationConstant, Random random,
            TreePolicy treePolicy)
    {
        this(toNanos(timeLimitMillis), Integer.MAX_VALUE, explorationConstant, random, treePolicy);
    }

    /**
     * Creates an MCTS agent whose resource is a number of simulations instead of time. The search
     * no longer depends on the speed of the machine, so with a seeded {@code random} it always
     * builds the same tree and plays the same moves.
     *
     * @pre {@code simulationLimit > 0}, {@code explorationConstant >= 0}, {@code random != null}
     *      and {@code treePolicy != null}.
     * @post each search stops as soon as the root has at least {@code simulationLimit} visits
     *       (an iteration adds up to one simulation per successor, so it may run a few more).
     * @param simulationLimit the number of simulations of each search
     * @param explorationConstant the exploration constant {@code c}
     * @param random the source of randomness of the simulations
     * @param treePolicy the rule used in the selection phase
     * @return the agent
     * @throws IllegalArgumentException if any precondition does not hold
     */
    public static MonteCarloTreeSearch withSimulationLimit(int simulationLimit,
            double explorationConstant, Random random, TreePolicy treePolicy)
    {
        if (simulationLimit <= 0)
        {
            throw new IllegalArgumentException("Simulation limit must be positive.");
        }
        return new MonteCarloTreeSearch(Long.MAX_VALUE, simulationLimit, explorationConstant, random,
                treePolicy);
    }

    /**
     * Creates an MCTS agent with the given resources. The public constructors and
     * {@link #withSimulationLimit} check the limits before calling it.
     *
     * @pre {@code timeLimitNanos > 0} and {@code simulationLimit > 0}.
     * @post the agent uses the given resources, constant, randomness and tree policy.
     * @param timeLimitNanos the time budget of each search, in nanoseconds
     * @param simulationLimit the number of simulations of each search
     * @param explorationConstant the exploration constant {@code c}
     * @param random the source of randomness of the simulations
     * @param treePolicy the rule used in the selection phase
     * @throws IllegalArgumentException if {@code explorationConstant}, {@code random} or
     *         {@code treePolicy} is invalid
     */
    private MonteCarloTreeSearch(long timeLimitNanos, int simulationLimit,
            double explorationConstant, Random random, TreePolicy treePolicy)
    {
        if (treePolicy == null)
        {
            throw new IllegalArgumentException("Tree policy can't be null.");
        }
        if (!(explorationConstant >= 0.0))
        {
            throw new IllegalArgumentException("Exploration constant must be >= 0.");
        }
        if (random == null)
        {
            throw new IllegalArgumentException("Random can't be null.");
        }
        this.timeLimitNanos = timeLimitNanos;
        this.simulationLimit = simulationLimit;
        this.explorationConstant = explorationConstant;
        this.random = random;
        this.treePolicy = treePolicy;
    }

    /**
     * Converts a time limit to nanoseconds, after checking it.
     *
     * @pre true.
     * @post nothing changes.
     * @param timeLimitMillis the time limit, in milliseconds
     * @return the same limit, in nanoseconds (saturated at {@link Long#MAX_VALUE})
     * @throws IllegalArgumentException if {@code timeLimitMillis <= 0}
     */
    private static long toNanos(long timeLimitMillis)
    {
        if (timeLimitMillis <= 0)
        {
            throw new IllegalArgumentException("Time limit must be positive.");
        }
        return TimeUnit.MILLISECONDS.toNanos(timeLimitMillis);
    }

    /**
     * Chooses a move with MCTS. If there is only one empty cell, it is returned without searching.
     *
     * @pre {@code layout != null} and {@code !layout.isGameOver()}.
     * @post {@code layout} is unchanged; the result is one of {@code layout.getAvailableMoves()}.
     * @param layout the current game layout
     * @return the index of the chosen cell
     * @throws IllegalArgumentException if {@code layout} is {@code null}
     * @throws IllegalStateException if the game is already over
     */
    @Override
    public int play(Ilayout layout)
    {
        validate(layout);
        if (layout.getAvailableMoves().size() == 1)
        {
            return layout.getAvailableMoves().iterator().next();
        }
        return search(layout).getRoot().getChildWithMaxVisits().getState().getMove();
    }

    /**
     * Builds the search tree for the given layout by running MCTS iterations until the resource
     * (time or number of simulations) runs out. At least one iteration is always run, and the
     * first one expands the root and simulates once from each of its children.
     *
     * @pre {@code layout != null} and {@code !layout.isGameOver()}.
     * @post {@code layout} is unchanged; the root holds {@code layout}, it has one child per
     *       available move (each visited at least once), and its visit count is the number of
     *       simulations run.
     * @param layout the current game layout
     * @return the search tree
     * @throws IllegalArgumentException if {@code layout} is {@code null}
     * @throws IllegalStateException if the game is already over
     */
    public Tree search(Ilayout layout)
    {
        validate(layout);
        long start = System.nanoTime();

        Tree tree = new Tree(new Node(new State(layout)));
        Node root = tree.getRoot();
        ID maxPlayer = layout.getTurn();

        do
        {
            Node leaf = selectPromisingNode(root, maxPlayer);
            if (leaf.getState().isTerminal())
            {
                // Nothing to expand: the result of the game is already known.
                backPropagation(leaf, simulateRandomPlayout(leaf, maxPlayer));
            }
            else
            {
                expandNode(leaf);
                for (Node child : leaf.getChildren())
                {
                    backPropagation(child, simulateRandomPlayout(child, maxPlayer));
                }
            }
        }
        while (isResourceRemaining(root, start));

        return tree;
    }

    /**
     * IS-TIME-REMAINING() of the pseudocode: tells whether the search may run another iteration.
     * The time is measured with {@link System#nanoTime()}, which is monotonic and much finer than
     * the 1 ms of {@link System#currentTimeMillis()}.
     *
     * @pre {@code root != null}.
     * @post nothing changes.
     * @param root the root of the tree being built
     * @param start the value of {@link System#nanoTime()} when the search started
     * @return {@code true} if neither the time nor the simulation limit has been reached
     */
    private boolean isResourceRemaining(Node root, long start)
    {
        return root.getState().getVisitCount() < simulationLimit
                && System.nanoTime() - start < timeLimitNanos;
    }

    /**
     * Selection: descends from the root, choosing at each node the child given by the tree policy
     * (UCT by default), until it reaches a node without children.
     *
     * @pre {@code root != null}.
     * @post the tree is unchanged; the result is a leaf of the tree.
     * @param root the root of the tree
     * @param maxPlayer the player MCTS is choosing a move for
     * @return the selected leaf
     */
    private Node selectPromisingNode(Node root, ID maxPlayer)
    {
        Node node = root;
        while (!node.isLeaf())
        {
            node = treePolicy.select(node, maxPlayer, explorationConstant);
        }
        return node;
    }

    /**
     * Expansion: attaches to {@code node} one child per successor of its layout.
     *
     * @pre {@code node != null}, {@code node.isLeaf()} and its layout is not terminal.
     * @post {@code node} has one unvisited child per available move, ordered by move index.
     * @param node the node to expand
     */
    private void expandNode(Node node)
    {
        List<Ilayout> possibleLayouts = node.getState().getLayout().children();
        for (Ilayout layout : possibleLayouts)
        {
            node.addChild(new State(layout));
        }
    }

    /**
     * Simulation: from the layout of {@code node}, plays uniformly random moves until the game
     * ends. If the layout is already terminal, no move is played and its result is returned.
     *
     * <p>
     * The layout is copied once and the moves are played on the copy. Generating every successor
     * at each step ({@link Ilayout#children()}) would copy the board once per empty cell only to
     * keep one of the copies. Each move draws a cell uniformly at random and draws again if it is
     * taken ({@link Ilayout#move(int)} returns {@code false}), so every empty cell has the same
     * probability and no list of moves has to be built.
     *
     * @pre {@code node != null}.
     * @post the tree is unchanged.
     * @param node the node where the simulation starts
     * @param maxPlayer the player MCTS is choosing a move for
     * @return the reward of the final position for {@code maxPlayer}: {@link #WIN}, {@link #DRAW}
     *         or {@link #LOSS}
     */
    private double simulateRandomPlayout(Node node, ID maxPlayer)
    {
        Ilayout current = node.getState().getLayout().clone();
        while (!current.isGameOver())
        {
            while (!current.move(random.nextInt(CELLS)))
            {
                // The cell was taken: draw another one.
            }
        }
        return reward(current.getWinner(), maxPlayer);
    }

    /**
     * Backpropagation: adds one visit and {@code result} to every node from {@code node} up to the
     * root.
     *
     * @pre {@code node != null} and {@code 0 <= result <= 1}.
     * @post every node on the path from {@code node} to the root has one more visit and its win
     *       score increased by {@code result}.
     * @param node the node where the simulation started
     * @param result the reward of the simulation, for MAX
     */
    private void backPropagation(Node node, double result)
    {
        Node tempNode = node;
        while (tempNode != null)
        {
            tempNode.getState().incrementVisit();
            tempNode.getState().addScore(result);
            tempNode = tempNode.getParent();
        }
    }

    /**
     * Converts the winner of a finished game into a reward for MAX.
     *
     * @pre {@code winner != null}.
     * @post nothing changes.
     * @param winner the winner, or {@link ID#Blank} for a draw
     * @param maxPlayer the player MCTS is choosing a move for
     * @return {@link #DRAW} for a draw, {@link #WIN} if {@code winner == maxPlayer}, and
     *         {@link #LOSS} otherwise
     */
    static double reward(ID winner, ID maxPlayer)
    {
        if (winner == ID.Blank)
        {
            return DRAW;
        }
        return winner == maxPlayer ? WIN : LOSS;
    }

    /**
     * Checks that a search can start from the given layout.
     *
     * @pre true.
     * @post nothing changes.
     * @param layout the layout to check
     * @throws IllegalArgumentException if {@code layout} is {@code null}
     * @throws IllegalStateException if the game is already over
     */
    private static void validate(Ilayout layout)
    {
        if (layout == null)
        {
            throw new IllegalArgumentException("Layout can't be null.");
        }
        if (layout.isGameOver())
        {
            throw new IllegalStateException("Game over. No moves to choose from.");
        }
    }
}
