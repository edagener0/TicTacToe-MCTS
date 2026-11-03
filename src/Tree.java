/**
 * The MCTS search tree. Its root holds the current game position, the one the search is choosing a
 * move for; the rest of the tree grows from it during the search.
 *
 * @author Martim Neves
 */
public class Tree
{
    /** The root of the tree. */
    private final Node root;

    /**
     * Creates a tree with the given root.
     *
     * @pre {@code root != null}.
     * @post {@code getRoot() == root}.
     * @param root the root node
     * @throws IllegalArgumentException if {@code root} is {@code null}
     */
    public Tree(Node root)
    {
        if (root == null)
        {
            throw new IllegalArgumentException("Root can't be null.");
        }
        this.root = root;
    }

    /**
     * Gets the root of the tree.
     *
     * @pre true.
     * @post the tree is unchanged.
     * @return the root node
     */
    public Node getRoot()
    {
        return root;
    }
}
