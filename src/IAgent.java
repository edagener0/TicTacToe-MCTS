/**
 * An agent (player) that, given a game layout, decides where to play.
 *
 * <p>
 * Every player of the game, whether a random agent ({@link XAgent}) or a search-based agent
 * ({@link MonteCarloTreeSearch}), implements this interface, so the console and the experiments
 * can use them interchangeably.
 *
 * @author Martim Neves
 */
public interface IAgent
{
    /**
     * Chooses the position where the agent wants to play. The layout given is not changed.
     *
     * @pre {@code layout != null} and {@code !layout.isGameOver()}.
     * @post {@code layout} is unchanged; the result is one of {@code layout.getAvailableMoves()}.
     * @param layout the current game layout
     * @return the index of the chosen cell (starts at 0 and increases from left to right and from
     *         top to bottom)
     */
    int play(Ilayout layout);
}
