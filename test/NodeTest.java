import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link Node}.
 *
 * @author Martim Neves
 */
class NodeTest
{
    /**
     * Gives a node the requested number of visits.
     *
     * @param node the node
     * @param visits the number of visits to add
     */
    private static void visit(Node node, int visits)
    {
        for (int i = 0; i < visits; i++)
        {
            node.getState().incrementVisit();
        }
    }

    @Test
    void nullStateIsRejected()
    {
        assertThrows(IllegalArgumentException.class, () -> new Node(null));
        Node root = new Node(new State(new Board()));
        assertThrows(IllegalArgumentException.class, () -> root.addChild(null));
        assertTrue(root.isLeaf());
    }

    @Test
    void newRootIsALeafWithoutParent()
    {
        State state = new State(new Board());
        Node root = new Node(state);
        assertSame(state, root.getState());
        assertNull(root.getParent());
        assertTrue(root.isRoot());
        assertTrue(root.isLeaf());
        assertTrue(root.getChildren().isEmpty());
    }

    @Test
    void addChildLinksBothWays()
    {
        Node root = new Node(new State(new Board()));
        State childState = new State(TestUtils.boardOf(0));
        Node child = root.addChild(childState);

        assertSame(childState, child.getState());
        assertSame(root, child.getParent());
        assertFalse(child.isRoot());
        assertTrue(child.isLeaf());
        assertFalse(root.isLeaf());
        assertEquals(List.of(child), root.getChildren());
    }

    @Test
    void childrenKeepInsertionOrder()
    {
        Node root = new Node(new State(new Board()));
        Node first = root.addChild(new State(TestUtils.boardOf(0)));
        Node second = root.addChild(new State(TestUtils.boardOf(1)));
        assertEquals(List.of(first, second), root.getChildren());
    }

    @Test
    void childrenViewIsReadOnly()
    {
        Node root = new Node(new State(new Board()));
        root.addChild(new State(TestUtils.boardOf(0)));
        List<Node> children = root.getChildren();
        assertThrows(UnsupportedOperationException.class, children::clear);
        assertThrows(UnsupportedOperationException.class,
                () -> children.add(new Node(new State(new Board()))));
    }

    @Test
    void childWithMaxVisitsOfLeafIsRejected()
    {
        Node root = new Node(new State(new Board()));
        assertThrows(IllegalStateException.class, root::getChildWithMaxVisits);
    }

    @Test
    void childWithMaxVisitsIsTheMostVisited()
    {
        Node root = new Node(new State(new Board()));
        Node a = root.addChild(new State(TestUtils.boardOf(0)));
        Node b = root.addChild(new State(TestUtils.boardOf(1)));
        Node c = root.addChild(new State(TestUtils.boardOf(2)));
        visit(a, 2);
        visit(b, 5);
        visit(c, 3);
        assertSame(b, root.getChildWithMaxVisits());
    }

    @Test
    void childWithMaxVisitsBreaksTiesWithTheFirstChild()
    {
        Node root = new Node(new State(new Board()));
        Node a = root.addChild(new State(TestUtils.boardOf(0)));
        Node b = root.addChild(new State(TestUtils.boardOf(1)));
        visit(a, 4);
        visit(b, 4);
        assertSame(a, root.getChildWithMaxVisits());
    }

    @Test
    void childWithMaxVisitsOfUnvisitedChildrenIsTheFirst()
    {
        Node root = new Node(new State(new Board()));
        Node a = root.addChild(new State(TestUtils.boardOf(0)));
        root.addChild(new State(TestUtils.boardOf(1)));
        assertSame(a, root.getChildWithMaxVisits());
    }
}
