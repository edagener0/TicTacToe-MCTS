import java.util.Scanner;

/**
 * For playing in the console: a human plays X (and moves first) against an agent that plays O.
 *
 * <p>
 * The human types the index of a cell (starting at 0 and increasing from left to right and from top
 * to bottom). Invalid input (not a number, outside the board, or a cell already taken) is reported
 * and the human is asked again.
 *
 * @author Martim Neves
 */
public class Console
{
    /** Time budget, in milliseconds, of the MCTS agent when none is given on the command line. */
    static final long DEFAULT_TIME_LIMIT_MILLIS = 1000;

    /** Number of games played by {@link #main(String[])}. */
    static final int REPETITIONS = 3;

    /** The board of the game being played. */
    private final Board board;

    /** Reads the human's moves. */
    private final Scanner sc;

    /** The agent that plays O. */
    private final IAgent agent;

    /**
     * Creates a game that reads the human's moves from {@code sc} and lets {@code agent} play O.
     *
     * @pre {@code sc != null} and {@code agent != null}.
     * @post the board is empty and it is X's (the human's) turn.
     * @param sc where the human's moves are read from
     * @param agent the agent that plays O
     * @throws IllegalArgumentException if {@code sc} or {@code agent} is {@code null}
     */
    public Console(Scanner sc, IAgent agent)
    {
        if (sc == null || agent == null)
        {
            throw new IllegalArgumentException("Scanner and agent can't be null.");
        }
        this.board = new Board();
        this.sc = sc;
        this.agent = agent;
    }

    /**
     * Game on: plays moves until the game is over, then shows the result.
     *
     * @pre the game is not over.
     * @post the game is over and the result was printed.
     * @throws IllegalStateException if the input ends before the game does
     */
    void play()
    {
        while (true)
        {
            playMove();
            if (board.isGameOver())
            {
                printWinner();
                break;
            }
        }
    }

    /**
     * Handles the move to be played: asks the human if it is X's turn, or the agent otherwise.
     *
     * @pre the game is not over.
     * @post one move was played and the turn passed to the other player.
     * @throws IllegalStateException if the input ends before the human makes a valid move
     */
    private void playMove()
    {
        int position;

        if (board.getTurn() == ID.X)
        {
            position = getHumanMove();
        }
        else
        {
            position = agent.play(board);
        }
        board.move(position);
    }

    /**
     * Prints the board and whose turn it is.
     *
     * @pre true.
     * @post the board is unchanged.
     */
    private void printGameStatus()
    {
        System.out.println("\n" + board + "\n");
        System.out.println(board.getTurn().name() + "'s turn.");
    }

    /**
     * Reads the move that the user types into the console, asking again until it is valid.
     *
     * @pre the game is not over.
     * @post the board is unchanged; the result is the index of an empty cell.
     * @return the index of the chosen cell
     * @throws IllegalStateException if the input ends before a valid move is read
     */
    private int getHumanMove()
    {
        while (true)
        {
            printGameStatus();
            System.out.print("Index of move: ");

            if (!sc.hasNext())
            {
                throw new IllegalStateException("No more input.");
            }
            if (!sc.hasNextInt())
            {
                System.out.println("\nInvalid move.");
                System.out.println("\nThe move must be a number, got \"" + sc.next() + "\".");
                continue;
            }

            int move = sc.nextInt();
            if (move < 0 || move >= Ilayout.N * Ilayout.M)
            {
                System.out.println("\nInvalid move.");
                System.out.println("\nThe index of the move must be between 0 and "
                        + (Ilayout.N * Ilayout.M - 1) + ", inclusive.");
            }
            else if (!board.isBlank(move))
            {
                System.out.println("\nInvalid move.");
                System.out.println("\nThe selected index must be blank.");
            }
            else
            {
                return move;
            }
        }
    }

    /**
     * Prints the final board and the result of the game.
     *
     * @pre the game is over.
     * @post the board is unchanged.
     */
    private void printWinner()
    {
        ID winner = board.getWinner();

        System.out.println("\n" + board + "\n");

        if (winner == ID.Blank)
        {
            System.out.println("It's a draw.");
        }
        else
        {
            System.out.println("Player " + winner + " wins!");
        }
    }

    /**
     * Reads the MCTS time budget from the command-line arguments.
     *
     * @pre {@code args != null}.
     * @post nothing changes.
     * @param args the command-line arguments
     * @return {@code args[0]} as a number, or {@value #DEFAULT_TIME_LIMIT_MILLIS} if there are no
     *         arguments
     * @throws NumberFormatException if {@code args[0]} is not a whole number
     */
    static long parseTimeLimit(String[] args)
    {
        return args.length > 0 ? Long.parseLong(args[0]) : DEFAULT_TIME_LIMIT_MILLIS;
    }

    /**
     * Plays {@link #REPETITIONS} games of human (X) against MCTS (O) and prints the average time of
     * a game. All the games read from the same standard-input {@link Scanner}, so that no typed
     * move is lost between games.
     *
     * @pre {@code args} is empty, or {@code args[0]} is a positive whole number.
     * @post the games were played and the average time was printed.
     * @param args optionally, the time budget of MCTS per move, in milliseconds (default
     *        {@value #DEFAULT_TIME_LIMIT_MILLIS})
     * @throws NumberFormatException if {@code args[0]} is not a whole number
     * @throws IllegalArgumentException if {@code args[0]} is not positive
     */
    public static void main(String[] args)
    {
        IAgent agent = new MonteCarloTreeSearch(parseTimeLimit(args));
        Scanner sc = new Scanner(System.in);
        long times = 0;
        for (int i = 0; i < REPETITIONS; i++)
        {
            Console game = new Console(sc, agent);
            long startTime = System.currentTimeMillis();
            game.play();
            long totalTime = System.currentTimeMillis() - startTime;
            times += totalTime;
        }
        System.out.println("Av Time: " + times * 1.0f / REPETITIONS + " milisecs");
    }
}
