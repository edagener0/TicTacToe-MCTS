import java.util.Random;

/**
 * Plays many games between agents with no human involved, to measure how well MCTS plays. The
 * results are used in the "Results, analysis, and discussion" section of the report.
 *
 * <p>
 * It runs three match-ups: MCTS as X against a random O, a random X against MCTS as O, and MCTS
 * against MCTS. Perfect play in Tic-Tac-Toe always ends in a draw, so a good agent should never lose
 * to the random agent, and two good agents should always draw.
 *
 * @author Martim Neves
 */
public final class Experiment
{
    /** Default number of games per match-up. */
    static final int DEFAULT_GAMES = 50;

    /** Default time budget of MCTS per move, in milliseconds. */
    static final long DEFAULT_TIME_LIMIT_MILLIS = 100;

    /** This is a utility class: it is not meant to be instantiated. */
    private Experiment()
    {
    }

    /**
     * Plays one game between two agents, starting from an empty board.
     *
     * @pre {@code x != null} and {@code o != null}; both agents only return valid moves.
     * @post nothing outside the game changes.
     * @param x the agent that plays X (moves first)
     * @param o the agent that plays O
     * @return the winner, or {@link ID#Blank} for a draw
     * @throws IllegalArgumentException if an agent is {@code null}
     * @throws IllegalStateException if an agent chooses a cell that is already taken
     */
    static ID playGame(IAgent x, IAgent o)
    {
        if (x == null || o == null)
        {
            throw new IllegalArgumentException("Agents can't be null.");
        }
        Board board = new Board();
        while (!board.isGameOver())
        {
            IAgent current = board.getTurn() == ID.X ? x : o;
            if (!board.move(current.play(board)))
            {
                throw new IllegalStateException("Agent chose a cell that is already taken.");
            }
        }
        return board.getWinner();
    }

    /**
     * Plays several games between two agents and counts the results.
     *
     * @pre {@code x != null}, {@code o != null} and {@code games >= 0}.
     * @post nothing outside the games changes.
     * @param x the agent that plays X
     * @param o the agent that plays O
     * @param games the number of games to play
     * @return an array {@code {X wins, O wins, draws}} whose sum is {@code games}
     * @throws IllegalArgumentException if an agent is {@code null} or {@code games < 0}
     */
    static int[] playMatch(IAgent x, IAgent o, int games)
    {
        if (games < 0)
        {
            throw new IllegalArgumentException("Number of games can't be negative.");
        }
        int[] results = new int[3];
        for (int i = 0; i < games; i++)
        {
            ID winner = playGame(x, o);
            if (winner == ID.X)
            {
                results[0]++;
            }
            else if (winner == ID.O)
            {
                results[1]++;
            }
            else
            {
                results[2]++;
            }
        }
        return results;
    }

    /**
     * Formats the results of a match as one line of a Markdown table.
     *
     * @pre {@code results.length == 3}.
     * @post nothing changes.
     * @param name the name of the match-up
     * @param results {@code {X wins, O wins, draws}}
     * @return a line such as {@code | MCTS (X) vs Random (O) | 45 | 0 | 5 |}
     */
    static String formatRow(String name, int[] results)
    {
        return "| " + name + " | " + results[0] + " | " + results[1] + " | " + results[2] + " |";
    }

    /**
     * Reads the number of games per match-up from the command-line arguments.
     *
     * @pre {@code args != null}.
     * @post nothing changes.
     * @param args the command-line arguments
     * @return {@code args[0]} as a number, or {@value #DEFAULT_GAMES} if there are no arguments
     * @throws NumberFormatException if {@code args[0]} is not a whole number
     * @throws IllegalArgumentException if {@code args[0]} is not positive
     */
    static int parseGames(String[] args)
    {
        int games = args.length > 0 ? Integer.parseInt(args[0]) : DEFAULT_GAMES;
        if (games <= 0)
        {
            throw new IllegalArgumentException("Number of games must be positive.");
        }
        return games;
    }

    /**
     * Reads the MCTS time budget per move from the command-line arguments.
     *
     * @pre {@code args != null}.
     * @post nothing changes.
     * @param args the command-line arguments
     * @return {@code args[1]} as a number, or {@value #DEFAULT_TIME_LIMIT_MILLIS} if there are
     *         fewer than two arguments
     * @throws NumberFormatException if {@code args[1]} is not a whole number
     */
    static long parseTimeLimit(String[] args)
    {
        return args.length > 1 ? Long.parseLong(args[1]) : DEFAULT_TIME_LIMIT_MILLIS;
    }

    /**
     * Runs the three match-ups and prints a Markdown table with the results.
     *
     * @pre each given argument is a positive whole number.
     * @post the results were printed.
     * @param args optionally, {@code args[0]} is the number of games per match-up (default
     *        {@value #DEFAULT_GAMES}) and {@code args[1]} the MCTS time budget per move in
     *        milliseconds (default {@value #DEFAULT_TIME_LIMIT_MILLIS})
     * @throws NumberFormatException if an argument is not a whole number
     * @throws IllegalArgumentException if an argument is not positive
     */
    public static void main(String[] args)
    {
        int games = parseGames(args);
        long time = parseTimeLimit(args);

        IAgent mcts = new MonteCarloTreeSearch(time);
        IAgent randomAgent = new XAgent(new Random());

        System.out.println("Games per match-up: " + games + ", MCTS time per move: " + time + " ms");
        System.out.println();
        System.out.println("| Match-up | X wins | O wins | Draws |");
        System.out.println("|---|---|---|---|");
        System.out.println(formatRow("MCTS (X) vs Random (O)", playMatch(mcts, randomAgent, games)));
        System.out.println(formatRow("Random (X) vs MCTS (O)", playMatch(randomAgent, mcts, games)));
        System.out.println(formatRow("MCTS (X) vs MCTS (O)", playMatch(mcts, mcts, games)));
    }
}
