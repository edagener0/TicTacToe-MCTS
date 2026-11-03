/**
 * Identifies the content of a board cell and, by extension, a player.
 *
 * <p>
 * The same enumeration is used for three purposes:
 * <ul>
 * <li>the content of a cell ({@link #Blank}, {@link #X} or {@link #O});</li>
 * <li>the player whose turn it is ({@link #X} or {@link #O});</li>
 * <li>the winner of a finished game ({@link #X}, {@link #O}, or {@link #Blank} for a draw).</li>
 * </ul>
 *
 * @author Martim Neves
 */
public enum ID
{
    /** An empty cell. As a game result it means that nobody won (a draw). */
    Blank,

    /** Player X. X always makes the first move of a game. */
    X,

    /** Player O. O always makes the second move of a game. */
    O
}
