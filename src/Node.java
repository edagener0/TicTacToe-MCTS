import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A node of the MCTS search tree. It holds a {@link State} (a game position and its statistics),
 * a link to its parent and the list of its children.
 *
 * <p>
 * Children are only created through {@link #addChild(State)}, so a child always points back to
 * the node that created it.
 *
 * @author Martim Neves
 */
public class Node
{
    /** The position and statistics of this node. */
    private final State state;

    /** The parent node, or {@code null} for the root. */
    private final Node parent;

    /** The children of this node (empty until the node is expanded). */
    private final List<Node> children;

    /**
     * Creates a root node (a node without a parent) and without children.
     *
     * @pre {@code state != null}.
     * @post {@code getState() == state}, {@code isRoot()} and {@code isLeaf()}.
     * @param state the state of the node
     * @throws IllegalArgumentException if {@code state} is {@code null}
     */
    public Node(State state)
    {
        this(state, null);
    }

    /**
     * Creates a node with the given parent and without children.
     *
     * @pre {@code state != null}.
     * @post {@code getState() == state}, {@code getParent() == parent} and {@code isLeaf()}.
     * @param state the state of the node
     * @param parent the parent node, or {@code null} for a root
     * @throws IllegalArgumentException if {@code state} is {@code null}
     */
    private Node(State state, Node parent)
    {
        validate(state);
        this.state = state;
        this.parent = parent;
        this.children = new ArrayList<>();
    }

    /**
     * Gets the state of this node.
     *
     * @pre true.
     * @post the node is unchanged.
     * @return the state
     */
    public State getState()
    {
        return state;
    }

    /**
     * Gets the parent of this node.
     *
     * @pre true.
     * @post the node is unchanged.
     * @return the parent, or {@code null} if this is the root
     */
    public Node getParent()
    {
        return parent;
    }

    /**
     * Gets the children of this node.
     *
     * @pre true.
     * @post the node is unchanged.
     * @return a read-only view of the children, in the order they were added
     */
    public List<Node> getChildren()
    {
        return Collections.unmodifiableList(children);
    }

    /**
     * Creates a new child of this node with the given state.
     *
     * @pre {@code state != null}.
     * @post the result is the last element of {@code getChildren()}, its parent is this node and it
     *       has no children.
     * @param state the state of the new child
     * @return the new child
     * @throws IllegalArgumentException if {@code state} is {@code null}
     */
    public Node addChild(State state)
    {
        Node child = new Node(state, this);
        children.add(child);
        return child;
    }

    /**
     * Tells whether this node has no children (it was not expanded yet, or it is terminal).
     *
     * @pre true.
     * @post the node is unchanged.
     * @return {@code true} if the node has no children
     */
    public boolean isLeaf()
    {
        return children.isEmpty();
    }

    /**
     * Tells whether this node is the root of its tree (it has no parent).
     *
     * @pre true.
     * @post the node is unchanged.
     * @return {@code true} if the node has no parent
     */
    public boolean isRoot()
    {
        return parent == null;
    }

    /**
     * Gets the child that was visited the most. This is the move MCTS recommends at the end of the
     * search ("the move whose node has the highest number of playouts"). Ties are broken in favour
     * of the first child.
     *
     * @pre {@code !isLeaf()}.
     * @post the node is unchanged.
     * @return the child with the highest visit count
     * @throws IllegalStateException if the node has no children
     */
    public Node getChildWithMaxVisits()
    {
        if (children.isEmpty())
        {
            throw new IllegalStateException("Node has no children.");
        }
        Node best = children.get(0);
        for (Node child : children)
        {
            if (child.state.getVisitCount() > best.state.getVisitCount())
            {
                best = child;
            }
        }
        return best;
    }

    /**
     * Checks that a state can be stored in a node.
     *
     * @pre true.
     * @post nothing changes.
     * @param state the state to check
     * @throws IllegalArgumentException if {@code state} is {@code null}
     */
    private static void validate(State state)
    {
        if (state == null)
        {
            throw new IllegalArgumentException("Invalid state in Node.");
        }
    }
}
