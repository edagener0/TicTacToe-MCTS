import java.util.List;

public class Node {
    private State state;
    private Node parent;
    private List<Node> children;

    public Node(State state, Node parent, List<Node> children)
    {
        this.state = state;
        this.parent = parent;
        this.children = children;
    }

    public State getState()
    {
        return state;
    }

    public Node getParent()
    {
        return parent;
    }

    public List<Node> getChildren()
    {
        return children;
    }

    public static void validate(State state)
    {
        if (state == null)
        {
            throw new IllegalArgumentException("Invalid state in Node.");
        }
    }
}
