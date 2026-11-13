import java.io.PrintStream;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;
import java.util.function.IntFunction;

/**
 * Runs every experiment of the "Results, analysis and discussion" section of the report and
 * prints its tables in Markdown, so that the analysis can be reproduced with {@code make analysis}.
 *
 * <p>
 * The experiments are:
 * <ol>
 * <li>simulations per move, for several time budgets;</li>
 * <li>games against the random agent and against itself, with 95% Wilson confidence intervals;</li>
 * <li>optimal moves in every critical position, compared with exact {@link Minimax};</li>
 * <li>optimal replies in the opening positions;</li>
 * <li>accuracy in six tactical positions;</li>
 * <li>visits and estimated values of the first moves, from the empty board;</li>
 * <li>effect of the exploration constant {@code c};</li>
 * <li>ablation of the MIN rule: the tree policy of the assignment against a variant where MIN
 * minimizes the UCB1 ({@link #minimizeUpperBound(Node, ID, double)});</li>
 * <li>games against a perfect player ({@link MinimaxAgent});</li>
 * <li>optimal replies in the opening positions with a fixed number of simulations
 * ({@link MonteCarloTreeSearch#withSimulationLimit}).</li>
 * </ol>
 *
 * <p>
 * All random sources are seeded. Most searches are limited by time, so their exact numbers change
 * slightly from run to run and from machine to machine; the last experiment is limited by the
 * number of simulations, so it gives exactly the same numbers on every machine.
 *
 * @author Martim Neves
 */
public final class Analysis
{
    /** Tactical positions: the moves played so far, starting with X. */
    static final int[][] TACTICAL = {{0, 3, 1, 4}, {0, 3, 1, 4, 8}, {0, 4, 1}, {0, 4, 7, 2},
        {0, 1, 4, 8}, {0, 4, 8}};

    /** Names of the {@link #TACTICAL} positions. */
    static final String[] TACTICAL_NAMES = {"X wins now", "O wins instead of blocking",
        "O blocks", "X blocks", "X makes a fork", "O defends opposite corners"};

    /** Opening positions: the hardest decisions of the game. */
    static final int[][] OPENINGS = {{0}, {1}, {4}, {0, 4, 8}};

    /** Names of the {@link #OPENINGS}. */
    static final String[] OPENING_NAMES = {"X in a corner (0)", "X on an edge (1)",
        "X in the centre (4)", "X 0, O 4, X 8"};

    /**
     * Sizes of the experiments. {@link #FULL} gives the numbers of the report; {@link #QUICK} runs
     * every experiment in a few seconds (used by the tests).
     */
    static final class Config
    {
        /** Searches averaged per budget in the simulations experiment. */
        final int searchReps;
        /** Budgets (ms) of the simulations experiment. */
        final long[] simTimes;
        /** Longest budget (ms) of the simulations experiment, averaged over fewer searches. */
        final long longTime;
        /** Searches averaged for {@link #longTime}. */
        final int longReps;
        /** Budgets (ms) of the games experiment. */
        final long[] gameTimes;
        /** Games per match-up. */
        final int games;
        /** Budgets (ms) of the optimality experiment. */
        final long[] optimalTimes;
        /** Only every {@code positionStep}-th critical position is used (1 = all). */
        final int positionStep;
        /** Budgets (ms) of the openings experiment. */
        final long[] openingTimes;
        /** Decisions per opening position and budget. */
        final int openingTrials;
        /** Budgets (ms) of the tactical experiment. */
        final long[] tacticalTimes;
        /** Decisions per tactical position and budget. */
        final int tacticalTrials;
        /** Budget (ms) of the root experiment. */
        final long rootTime;
        /** Exploration constants compared. */
        final double[] cValues;
        /** Budget (ms) of the exploration experiment. */
        final long cTime;
        /** Games against the random agent per exploration constant (and in the ablation). */
        final int cGames;
        /** Budgets (ms) of the tactical part of the ablation. */
        final long[] ablationTimes;
        /** Budget (ms) of the games of the ablation. */
        final long ablationGameTime;
        /** Games of each side between the two rules. */
        final int ablationGames;
        /** Searches run before measuring, so that the JIT compiler has warmed up. */
        final int warmup;
        /** Budgets (ms) of the games against the perfect player. */
        final long[] perfectTimes;
        /** Games of each side against the perfect player. */
        final int perfectGames;
        /** Simulation limits of the openings experiment with a fixed number of simulations. */
        final int[] simulationLimits;

        /**
         * Creates a configuration.
         *
         * @pre every count is {@code >= 1}, every time is {@code >= 1} and every array is non-empty.
         * @post the configuration holds the given values.
         * @param searchReps searches averaged per budget in the simulations experiment
         * @param simTimes budgets (ms) of the simulations experiment
         * @param longTime longest budget (ms) of the simulations experiment
         * @param longReps searches averaged for {@code longTime}
         * @param gameTimes budgets (ms) of the games experiment
         * @param games games per match-up
         * @param optimalTimes budgets (ms) of the optimality experiment
         * @param positionStep only every {@code positionStep}-th critical position is used
         * @param openingTimes budgets (ms) of the openings experiment
         * @param openingTrials decisions per opening position and budget
         * @param tacticalTimes budgets (ms) of the tactical experiment
         * @param tacticalTrials decisions per tactical position and budget
         * @param rootTime budget (ms) of the root experiment
         * @param cValues exploration constants compared
         * @param cTime budget (ms) of the exploration experiment
         * @param cGames games against the random agent per constant and in the ablation
         * @param ablationTimes budgets (ms) of the tactical part of the ablation
         * @param ablationGameTime budget (ms) of the games of the ablation
         * @param ablationGames games of each side between the two rules
         * @param warmup searches run before measuring
         * @param perfectTimes budgets (ms) of the games against the perfect player
         * @param perfectGames games of each side against the perfect player
         * @param simulationLimits simulation limits of the fixed-simulations experiment
         */
        Config(int searchReps, long[] simTimes, long longTime, int longReps, long[] gameTimes,
                int games, long[] optimalTimes, int positionStep, long[] openingTimes,
                int openingTrials, long[] tacticalTimes, int tacticalTrials, long rootTime,
                double[] cValues, long cTime, int cGames, long[] ablationTimes, long ablationGameTime,
                int ablationGames, int warmup, long[] perfectTimes, int perfectGames,
                int[] simulationLimits)
        {
            this.searchReps = searchReps;
            this.simTimes = simTimes;
            this.longTime = longTime;
            this.longReps = longReps;
            this.gameTimes = gameTimes;
            this.games = games;
            this.optimalTimes = optimalTimes;
            this.positionStep = positionStep;
            this.openingTimes = openingTimes;
            this.openingTrials = openingTrials;
            this.tacticalTimes = tacticalTimes;
            this.tacticalTrials = tacticalTrials;
            this.rootTime = rootTime;
            this.cValues = cValues;
            this.cTime = cTime;
            this.cGames = cGames;
            this.ablationTimes = ablationTimes;
            this.ablationGameTime = ablationGameTime;
            this.ablationGames = ablationGames;
            this.warmup = warmup;
            this.perfectTimes = perfectTimes;
            this.perfectGames = perfectGames;
            this.simulationLimits = simulationLimits;
        }
    }

    /** The configuration that produces the numbers of the report (a few minutes). */
    static final Config FULL = new Config(20, new long[] {1, 2, 5, 10, 50, 100}, 1000, 5,
            new long[] {1, 10}, 200, new long[] {1, 2, 5, 10}, 1, new long[] {1, 2, 5, 10}, 200,
            new long[] {1, 2, 5, 10, 50}, 100, 1000, new double[] {0, 0.2, 0.5, 1, Math.sqrt(2), 2, 4},
            2, 200, new long[] {2, 10}, 5, 100, 30, new long[] {1, 2, 5, 10}, 200,
            new int[] {250, 500, 1000, 2000, 5000, 10000});

    /** A tiny configuration that runs every experiment in a few seconds. */
    static final Config QUICK = new Config(1, new long[] {1}, 2, 1, new long[] {1}, 2,
            new long[] {1}, 400, new long[] {1}, 2, new long[] {1}, 2, 5,
            new double[] {0, Math.sqrt(2)}, 1, 2, new long[] {1}, 1, 1, 1, new long[] {1}, 1,
            new int[] {50});

    /** This is a utility class: it is not meant to be instantiated. */
    private Analysis()
    {
    }

    /**
     * Builds a board by playing the given moves in order, starting with X.
     *
     * @pre every move is an empty cell when it is played and the game is not over before the last.
     * @post nothing else changes.
     * @param moves the cell indexes to play
     * @return the resulting board
     */
    static Board board(int... moves)
    {
        Board board = new Board();
        for (int move : moves)
        {
            board.move(move);
        }
        return board;
    }

    /**
     * Formats a proportion with its 95% Wilson confidence interval, for example
     * {@code 98.5% [95.7, 99.5]}.
     *
     * @pre {@code 0 <= successes <= n} and {@code n > 0}.
     * @post nothing changes.
     * @param successes number of successes
     * @param n number of trials
     * @return the proportion and its interval, in percent with one decimal
     * @throws IllegalArgumentException if the preconditions do not hold
     */
    static String wilson(int successes, int n)
    {
        if (n <= 0 || successes < 0 || successes > n)
        {
            throw new IllegalArgumentException("Need 0 <= successes <= n and n > 0.");
        }
        double z = 1.96;
        double p = (double) successes / n;
        double denominator = 1 + z * z / n;
        double centre = (p + z * z / (2.0 * n)) / denominator;
        double half = z * Math.sqrt(p * (1 - p) / n + z * z / (4.0 * n * n)) / denominator;
        return String.format(Locale.ROOT, "%.1f%% [%.1f, %.1f]", 100 * p,
                100 * Math.max(0, centre - half), 100 * Math.min(1, centre + half));
    }

    /**
     * Formats a percentage with one decimal, for example {@code 87.5%}.
     *
     * @pre true.
     * @post nothing changes.
     * @param value the percentage
     * @return the formatted percentage
     */
    static String pct(double value)
    {
        return String.format(Locale.ROOT, "%.1f%%", value);
    }

    /**
     * The tree policy of the ablation experiment: the same as
     * {@link UCT#findBestNodeWithUCT(Node, ID, double)}, except that at MIN nodes it minimizes the
     * UCB1 (the upper bound) instead of the lower bound. This is the mistake the assignment warns
     * against.
     *
     * @pre {@code node != null}, {@code !node.isLeaf()} and {@code c >= 0}.
     * @post the tree is unchanged; the result is the first unvisited child if there is one;
     *       otherwise the child with the highest upper bound at MAX nodes and the lowest upper bound
     *       at MIN nodes (ties go to the first child).
     * @param node the node whose children are compared
     * @param maxPlayer the player the search is choosing a move for
     * @param c the exploration constant
     * @return the selected child
     * @throws IllegalArgumentException if {@code node} is {@code null} or a leaf
     */
    static Node minimizeUpperBound(Node node, ID maxPlayer, double c)
    {
        if (node == null || node.isLeaf())
        {
            throw new IllegalArgumentException("Node must have children.");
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
            double bound = UCT.upperBound(parentVisit, s.getWinScore(), s.getVisitCount(), c);
            double value = isMaxTurn ? bound : -bound;
            if (best == null || value > bestValue)
            {
                best = child;
                bestValue = value;
            }
        }
        return best;
    }

    /**
     * Measures how often an agent chooses an optimal move in a position.
     *
     * @pre {@code minimax}, {@code layout} and {@code agentForTrial} are not {@code null}, the game
     *      is not over and {@code trials >= 1}.
     * @post {@code layout} is unchanged.
     * @param minimax the reference
     * @param layout the position
     * @param agentForTrial creates the agent of each trial (for example, with a different seed)
     * @param trials number of decisions
     * @return the percentage of decisions that were optimal
     */
    static double accuracy(Minimax minimax, Ilayout layout, IntFunction<IAgent> agentForTrial,
            int trials)
    {
        Set<Integer> optimal = minimax.optimalMoves(layout);
        int hits = 0;
        for (int trial = 0; trial < trials; trial++)
        {
            if (optimal.contains(agentForTrial.apply(trial).play(layout)))
            {
                hits++;
            }
        }
        return 100.0 * hits / trials;
    }

    /**
     * Creates a seeded MCTS agent.
     *
     * @pre {@code millis > 0} and {@code c >= 0}.
     * @post nothing else changes.
     * @param millis time budget per move
     * @param c exploration constant
     * @param seed seed of the simulations
     * @param policy the tree policy
     * @return the agent
     */
    private static IAgent mcts(long millis, double c, long seed, TreePolicy policy)
    {
        return new MonteCarloTreeSearch(millis, c, new Random(seed), policy);
    }

    /**
     * Mean accuracy over the {@link #TACTICAL} positions.
     *
     * @pre the arguments are valid for {@link #accuracy}.
     * @post nothing changes.
     * @param minimax the reference
     * @param millis time budget per move
     * @param c exploration constant
     * @param policy the tree policy
     * @param trials decisions per position
     * @return the accuracy of each position, in the order of {@link #TACTICAL}
     */
    private static double[] tacticalAccuracy(Minimax minimax, long millis, double c,
            TreePolicy policy, int trials)
    {
        double[] result = new double[TACTICAL.length];
        for (int p = 0; p < TACTICAL.length; p++)
        {
            final int position = p;
            result[p] = accuracy(minimax, board(TACTICAL[p]),
                    trial -> mcts(millis, c, 1000L * position + trial, policy), trials);
        }
        return result;
    }

    /**
     * Mean of an array.
     *
     * @pre {@code values.length > 0}.
     * @post nothing changes.
     * @param values the values
     * @return their mean
     */
    private static double mean(double[] values)
    {
        double sum = 0;
        for (double v : values)
        {
            sum += v;
        }
        return sum / values.length;
    }

    /**
     * Runs every experiment and prints its tables.
     *
     * @pre {@code config != null} and {@code out != null}.
     * @post the tables were printed to {@code out}.
     * @param config the sizes of the experiments
     * @param out where the tables are printed
     */
    static void run(Config config, PrintStream out)
    {
        for (int i = 0; i < config.warmup; i++)
        {
            new MonteCarloTreeSearch(10).search(new Board());
        }
        Minimax minimax = new Minimax();
        TreePolicy uct = UCT::findBestNodeWithUCT;

        simulations(config, out);
        games(config, out);
        optimality(config, minimax, out);
        openings(config, minimax, out);
        tactics(config, minimax, uct, out);
        root(config, out);
        exploration(config, minimax, uct, out);
        ablation(config, minimax, uct, out);
        perfect(config, minimax, out);
        fixedSimulations(config, minimax, out);
    }

    /**
     * Experiment 1: simulations per move.
     *
     * @param config the sizes of the experiments
     * @param out where the table is printed
     */
    private static void simulations(Config config, PrintStream out)
    {
        out.println("## 1. Simulations per move");
        out.println();
        out.println("| Time per move | Empty board | After 2 moves |");
        out.println("|---|---|---|");
        long[] times = new long[config.simTimes.length + 1];
        System.arraycopy(config.simTimes, 0, times, 0, config.simTimes.length);
        times[times.length - 1] = config.longTime;
        for (int i = 0; i < times.length; i++)
        {
            int reps = i == times.length - 1 ? config.longReps : config.searchReps;
            long empty = 0;
            long afterTwo = 0;
            for (int r = 0; r < reps; r++)
            {
                empty += new MonteCarloTreeSearch(times[i]).search(new Board())
                        .getRoot().getState().getVisitCount();
                afterTwo += new MonteCarloTreeSearch(times[i]).search(board(4, 0))
                        .getRoot().getState().getVisitCount();
            }
            out.println("| " + times[i] + " ms | " + empty / reps + " | " + afterTwo / reps + " |");
        }
        out.println();
    }

    /**
     * Experiment 2: games against the random agent and against itself.
     *
     * @param config the sizes of the experiments
     * @param out where the table is printed
     */
    private static void games(Config config, PrintStream out)
    {
        int n = config.games;
        out.println("## 2. Games (" + n + " per match-up; X wins / O wins / draws)");
        out.println();
        out.println("| Time | Match-up | X / O / D | Proportion [95% CI] |");
        out.println("|---|---|---|---|");
        for (long t : config.gameTimes)
        {
            IAgent mcts = new MonteCarloTreeSearch(t, UCT.DEFAULT_EXPLORATION, new Random(10 + t));
            IAgent random = new XAgent(new Random(20 + t));
            int[] a = Experiment.playMatch(mcts, random, n);
            int[] b = Experiment.playMatch(random, mcts, n);
            int[] s = Experiment.playMatch(mcts, mcts, n);
            out.println("| " + t + " ms | MCTS (X) vs Random (O) | " + a[0] + " / " + a[1] + " / "
                    + a[2] + " | MCTS wins: " + wilson(a[0], n) + " |");
            out.println("| " + t + " ms | Random (X) vs MCTS (O) | " + b[0] + " / " + b[1] + " / "
                    + b[2] + " | MCTS wins: " + wilson(b[1], n) + " |");
            out.println("| " + t + " ms | MCTS (X) vs MCTS (O) | " + s[0] + " / " + s[1] + " / "
                    + s[2] + " | draws: " + wilson(s[2], n) + " |");
        }
        out.println();
    }

    /**
     * Experiment 3: optimal moves in the critical positions, by number of empty cells.
     *
     * @param config the sizes of the experiments
     * @param minimax the reference
     * @param out where the table is printed
     */
    private static void optimality(Config config, Minimax minimax, PrintStream out)
    {
        List<Ilayout> all = Minimax.reachablePositions(new Board());
        int critical = 0;
        int[] count = new int[Ilayout.N * Ilayout.M + 1];
        List<Ilayout> used = new java.util.ArrayList<>();
        for (Ilayout layout : all)
        {
            if (minimax.isCritical(layout))
            {
                if (critical % config.positionStep == 0)
                {
                    used.add(layout);
                    count[layout.getAvailableMoves().size()]++;
                }
                critical++;
            }
        }
        out.println("## 3. Optimal moves in the critical positions");
        out.println();
        out.println("Non-terminal positions: " + all.size() + "; critical: " + critical
                + "; used: " + used.size() + "; value of the empty board: "
                + minimax.value(new Board()) + ".");
        out.println();

        StringBuilder header = new StringBuilder("| Time |");
        StringBuilder rule = new StringBuilder("|---|");
        for (int empty = 8; empty >= 2; empty--)
        {
            header.append(' ').append(empty).append(" (").append(count[empty]).append(") |");
            rule.append("---|");
        }
        out.println(header.append(" Total |"));
        out.println(rule.append("---|"));

        for (long t : config.optimalTimes)
        {
            double[] hits = new double[count.length];
            double total = 0;
            for (int i = 0; i < used.size(); i++)
            {
                Ilayout layout = used.get(i);
                final int seed = i;
                // One decision per position: its accuracy is 100 if it was optimal and 0 if not.
                double hit = accuracy(minimax, layout,
                        trial -> mcts(t, UCT.DEFAULT_EXPLORATION, seed, UCT::findBestNodeWithUCT), 1)
                        / 100;
                hits[layout.getAvailableMoves().size()] += hit;
                total += hit;
            }
            StringBuilder row = new StringBuilder("| " + t + " ms |");
            for (int empty = 8; empty >= 2; empty--)
            {
                row.append(' ').append(count[empty] == 0 ? "-" : pct(100.0 * hits[empty] / count[empty]))
                        .append(" |");
            }
            out.println(row.append(' ').append(pct(100.0 * total / used.size())).append(" |"));
        }
        out.println();
    }

    /**
     * Experiment 4: optimal replies in the opening positions.
     *
     * @param config the sizes of the experiments
     * @param minimax the reference
     * @param out where the table is printed
     */
    private static void openings(Config config, Minimax minimax, PrintStream out)
    {
        out.println("## 4. Optimal replies in the openings (" + config.openingTrials
                + " decisions each)");
        out.println();
        StringBuilder header = new StringBuilder("| Moves played | Optimal replies |");
        StringBuilder rule = new StringBuilder("|---|---|");
        for (long t : config.openingTimes)
        {
            header.append(' ').append(t).append(" ms |");
            rule.append("---|");
        }
        out.println(header);
        out.println(rule);
        for (int p = 0; p < OPENINGS.length; p++)
        {
            Board layout = board(OPENINGS[p]);
            StringBuilder row = new StringBuilder("| " + OPENING_NAMES[p] + " | "
                    + minimax.optimalMoves(layout) + " |");
            for (long t : config.openingTimes)
            {
                row.append(' ').append(pct(accuracy(minimax, layout,
                        trial -> mcts(t, UCT.DEFAULT_EXPLORATION, trial, UCT::findBestNodeWithUCT),
                        config.openingTrials))).append(" |");
            }
            out.println(row);
        }
        out.println();
    }

    /**
     * Experiment 5: accuracy in the tactical positions.
     *
     * @param config the sizes of the experiments
     * @param minimax the reference
     * @param uct the tree policy of the assignment
     * @param out where the table is printed
     */
    private static void tactics(Config config, Minimax minimax, TreePolicy uct, PrintStream out)
    {
        out.println("## 5. Tactical positions (" + config.tacticalTrials + " decisions each)");
        out.println();
        StringBuilder header = new StringBuilder("| Position | Optimal |");
        StringBuilder rule = new StringBuilder("|---|---|");
        double[][] acc = new double[config.tacticalTimes.length][];
        for (int i = 0; i < config.tacticalTimes.length; i++)
        {
            header.append(' ').append(config.tacticalTimes[i]).append(" ms |");
            rule.append("---|");
            acc[i] = tacticalAccuracy(minimax, config.tacticalTimes[i], UCT.DEFAULT_EXPLORATION, uct,
                    config.tacticalTrials);
        }
        out.println(header);
        out.println(rule);
        for (int p = 0; p < TACTICAL.length; p++)
        {
            StringBuilder row = new StringBuilder("| " + TACTICAL_NAMES[p] + " | "
                    + minimax.optimalMoves(board(TACTICAL[p])) + " |");
            for (double[] a : acc)
            {
                row.append(' ').append(pct(a[p])).append(" |");
            }
            out.println(row);
        }
        out.println();
    }

    /**
     * Experiment 6: visits and estimated values of the first moves.
     *
     * @param config the sizes of the experiments
     * @param out where the table is printed
     */
    private static void root(Config config, PrintStream out)
    {
        Node root = new MonteCarloTreeSearch(config.rootTime, UCT.DEFAULT_EXPLORATION, new Random(5))
                .search(new Board()).getRoot();
        int total = root.getState().getVisitCount();
        out.println("## 6. Root of the empty board (" + config.rootTime + " ms, " + total
                + " simulations): visits and w/n for X");
        out.println();
        out.println("| | | |");
        out.println("|---|---|---|");
        StringBuilder row = new StringBuilder("|");
        for (Node child : root.getChildren())
        {
            State s = child.getState();
            row.append(' ').append(pct(100.0 * s.getVisitCount() / total))
                    .append(String.format(Locale.ROOT, " / %.3f", s.getWinScore() / s.getVisitCount()))
                    .append(" |");
            if (s.getMove() % Ilayout.M == Ilayout.M - 1)
            {
                out.println(row);
                row = new StringBuilder("|");
            }
        }
        out.println();
    }

    /**
     * Experiment 7: effect of the exploration constant.
     *
     * @param config the sizes of the experiments
     * @param minimax the reference
     * @param uct the tree policy of the assignment
     * @param out where the table is printed
     */
    private static void exploration(Config config, Minimax minimax, TreePolicy uct, PrintStream out)
    {
        out.println("## 7. Exploration constant (" + config.cTime + " ms; tactical accuracy; "
                + config.cGames + " games as O against the random agent)");
        out.println();
        out.println("| c | Tactical accuracy | Wins | Losses | Draws |");
        out.println("|---|---|---|---|---|");
        for (double c : config.cValues)
        {
            double acc = mean(tacticalAccuracy(minimax, config.cTime, c, uct, config.tacticalTrials));
            int[] r = Experiment.playMatch(new XAgent(new Random(1)), mcts(config.cTime, c, 2, uct),
                    config.cGames);
            out.println(String.format(Locale.ROOT, "| %.2f | %s | %d | %d | %d |", c, pct(acc), r[1],
                    r[0], r[2]));
        }
        out.println();
    }

    /**
     * Experiment 8: ablation of the MIN rule.
     *
     * @param config the sizes of the experiments
     * @param minimax the reference
     * @param uct the tree policy of the assignment
     * @param out where the tables are printed
     */
    private static void ablation(Config config, Minimax minimax, TreePolicy uct, PrintStream out)
    {
        TreePolicy variant = Analysis::minimizeUpperBound;
        out.println("## 8. MIN rule: lower bound (assignment) vs minimizing the UCB1 (variant)");
        out.println();
        StringBuilder header = new StringBuilder("| Position |");
        StringBuilder rule = new StringBuilder("|---|");
        double[][] good = new double[config.ablationTimes.length][];
        double[][] bad = new double[config.ablationTimes.length][];
        for (int i = 0; i < config.ablationTimes.length; i++)
        {
            long t = config.ablationTimes[i];
            header.append(" Assignment ").append(t).append(" ms | Variant ").append(t).append(" ms |");
            rule.append("---|---|");
            good[i] = tacticalAccuracy(minimax, t, UCT.DEFAULT_EXPLORATION, uct,
                    config.tacticalTrials);
            bad[i] = tacticalAccuracy(minimax, t, UCT.DEFAULT_EXPLORATION, variant,
                    config.tacticalTrials);
        }
        out.println(header);
        out.println(rule);
        for (int p = 0; p <= TACTICAL.length; p++)
        {
            StringBuilder row = new StringBuilder("| "
                    + (p < TACTICAL.length ? TACTICAL_NAMES[p] : "**Mean**") + " |");
            for (int i = 0; i < good.length; i++)
            {
                double g = p < TACTICAL.length ? good[i][p] : mean(good[i]);
                double b = p < TACTICAL.length ? bad[i][p] : mean(bad[i]);
                row.append(' ').append(pct(g)).append(" | ").append(pct(b)).append(" |");
            }
            out.println(row);
        }
        out.println();

        long t = config.ablationGameTime;
        IAgent assignment = mcts(t, UCT.DEFAULT_EXPLORATION, 31, uct);
        IAgent wrong = mcts(t, UCT.DEFAULT_EXPLORATION, 32, variant);
        int[] randomVsWrong = Experiment.playMatch(new XAgent(new Random(33)), wrong, config.cGames);
        int[] randomVsGood = Experiment.playMatch(new XAgent(new Random(33)), assignment,
                config.cGames);
        int[] goodVsWrong = Experiment.playMatch(assignment, wrong, config.ablationGames);
        int[] wrongVsGood = Experiment.playMatch(wrong, assignment, config.ablationGames);
        out.println("| Games (" + t + " ms) | X wins | O wins | Draws |");
        out.println("|---|---|---|---|");
        out.println(Experiment.formatRow("Random (X) vs Assignment (O)", randomVsGood));
        out.println(Experiment.formatRow("Random (X) vs Variant (O)", randomVsWrong));
        out.println(Experiment.formatRow("Assignment (X) vs Variant (O)", goodVsWrong));
        out.println(Experiment.formatRow("Variant (X) vs Assignment (O)", wrongVsGood));
        out.println();
    }

    /**
     * Experiment 9: games against a perfect player, on both sides.
     *
     * @param config the sizes of the experiments
     * @param minimax the reference
     * @param out where the table is printed
     */
    private static void perfect(Config config, Minimax minimax, PrintStream out)
    {
        int n = config.perfectGames;
        out.println("## 9. Games against a perfect player (" + n + " per side; X wins / O wins / draws)");
        out.println();
        out.println("| Time | MCTS (X) vs Perfect (O) | Perfect (X) vs MCTS (O) | MCTS losses [95% CI] |");
        out.println("|---|---|---|---|");
        for (long t : config.perfectTimes)
        {
            IAgent mcts = new MonteCarloTreeSearch(t, UCT.DEFAULT_EXPLORATION, new Random(40 + t));
            IAgent perfect = new MinimaxAgent(minimax, new Random(50 + t));
            int[] a = Experiment.playMatch(mcts, perfect, n);
            int[] b = Experiment.playMatch(perfect, mcts, n);
            out.println("| " + t + " ms | " + a[0] + " / " + a[1] + " / " + a[2] + " | " + b[0]
                    + " / " + b[1] + " / " + b[2] + " | " + wilson(a[1] + b[0], 2 * n) + " |");
        }
        out.println();
    }

    /**
     * Experiment 10: optimal replies in the openings with a fixed number of simulations, which
     * gives the same numbers on every machine.
     *
     * @param config the sizes of the experiments
     * @param minimax the reference
     * @param out where the table is printed
     */
    private static void fixedSimulations(Config config, Minimax minimax, PrintStream out)
    {
        out.println("## 10. Optimal replies in the openings with a fixed number of simulations ("
                + config.openingTrials + " decisions each)");
        out.println();
        StringBuilder header = new StringBuilder("| Moves played |");
        StringBuilder rule = new StringBuilder("|---|");
        for (int limit : config.simulationLimits)
        {
            header.append(' ').append(limit).append(" |");
            rule.append("---|");
        }
        out.println(header);
        out.println(rule);
        for (int p = 0; p < OPENINGS.length; p++)
        {
            StringBuilder row = new StringBuilder("| " + OPENING_NAMES[p] + " |");
            for (int limit : config.simulationLimits)
            {
                row.append(' ').append(pct(accuracy(minimax, board(OPENINGS[p]),
                        trial -> MonteCarloTreeSearch.withSimulationLimit(limit,
                                UCT.DEFAULT_EXPLORATION, new Random(trial), UCT::findBestNodeWithUCT),
                        config.openingTrials))).append(" |");
            }
            out.println(row);
        }
        out.println();
    }

    /**
     * Chooses the configuration from the command-line arguments.
     *
     * @pre {@code args != null}.
     * @post nothing changes.
     * @param args the command-line arguments
     * @return {@link #FULL} if there are no arguments, {@link #QUICK} if {@code args[0]} is
     *         {@code "quick"}
     * @throws IllegalArgumentException if {@code args[0]} is not {@code "quick"}
     */
    static Config configFor(String[] args)
    {
        if (args.length == 0)
        {
            return FULL;
        }
        if (!"quick".equals(args[0]))
        {
            throw new IllegalArgumentException("Usage: Analysis [quick]");
        }
        return QUICK;
    }

    /**
     * Runs every experiment and prints the tables to the standard output.
     *
     * @pre {@code args} is empty (full experiments, a few minutes) or {@code args[0]} is
     *      {@code "quick"} (tiny experiments, a few seconds).
     * @post the tables were printed.
     * @param args optionally, {@code "quick"}
     * @throws IllegalArgumentException if the argument is not {@code "quick"}
     */
    public static void main(String[] args)
    {
        run(configFor(args), System.out);
    }
}
