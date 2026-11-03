import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Unit tests for {@link UCT}, including the exact numbers of Fig. 2 of the assignment
 * ({@code c = 0.2}).
 *
 * @author Martim Neves
 */
class UCTTest
{
    /** Exploration constant used in Fig. 2 of the assignment. */
    private static final double FIG2_C = 0.2;

    /** Tolerance for values printed with two decimals in Fig. 2. */
    private static final double TWO_DECIMALS = 0.005;

    /**
     * Gives a node {@code visits} visits, {@code wins} of them won by MAX (reward 1) and the rest
     * lost (reward 0).
     *
     * @param node the node
     * @param visits the number of visits ({@code n})
     * @param wins the number of wins ({@code w}), at most {@code visits}
     */
    private static void setStats(Node node, int visits, int wins)
    {
        for (int i = 0; i < visits; i++)
        {
            node.getState().incrementVisit();
            node.getState().addScore(i < wins ? 1.0 : 0.0);
        }
    }

    /**
     * Expands a node with the children of its layout, in index order.
     *
     * @param node the node
     * @return the new children
     */
    private static List<Node> expand(Node node)
    {
        for (Ilayout child : node.getState().getLayout().children())
        {
            node.addChild(new State(child));
        }
        return node.getChildren();
    }

    @Nested
    class Bounds
    {
        @ParameterizedTest(name = "MAX parent t={0}: child n={2}, w={1} -> {3}")
        @CsvSource({
            "11, 2, 4, 0.65", // left child of the root
            "11, 0, 1, 0.31", // middle child of the root
            "11, 3, 5, 0.74", // right child of the root (selected)
            "3, 1, 1, 1.21",  // left child of the MAX node at depth 2 (selected)
            "3, 0, 1, 0.21"   // right child of the MAX node at depth 2
        })
        void upperBoundMatchesFigure2(int t, double w, int n, double expected)
        {
            assertEquals(expected, UCT.upperBound(t, w, n, FIG2_C), TWO_DECIMALS);
        }

        @ParameterizedTest(name = "MIN parent t={0}: child n={2}, w={1} -> {3}")
        @CsvSource({
            "5, 1, 3, 0.19", // left child of the MIN node (selected)
            "5, 1, 1, 0.75"  // right child of the MIN node
        })
        void lowerBoundMatchesFigure2(int t, double w, int n, double expected)
        {
            assertEquals(expected, UCT.lowerBound(t, w, n, FIG2_C), TWO_DECIMALS);
        }

        @Test
        void exactFormula()
        {
            double exploration = Math.sqrt(2) * Math.sqrt(Math.log(10) / 4);
            assertEquals(0.75 + exploration, UCT.upperBound(10, 3, 4, Math.sqrt(2)), 1e-12);
            assertEquals(0.75 - exploration, UCT.lowerBound(10, 3, 4, Math.sqrt(2)), 1e-12);
        }

        @Test
        void withoutExplorationBothBoundsAreTheWinRate()
        {
            assertEquals(0.25, UCT.upperBound(10, 1, 4, 0.0));
            assertEquals(0.25, UCT.lowerBound(10, 1, 4, 0.0));
        }

        @Test
        void singleParentVisitHasNoExploration()
        {
            assertEquals(1.0, UCT.upperBound(1, 1, 1, 5.0));
            assertEquals(1.0, UCT.lowerBound(1, 1, 1, 5.0));
        }

        @Test
        void lessVisitedChildGetsBiggerBonus()
        {
            double rarely = UCT.upperBound(100, 5, 10, 1.0);
            double often = UCT.upperBound(100, 50, 100, 1.0);
            assertTrue(rarely > often);
            assertTrue(UCT.lowerBound(100, 5, 10, 1.0) < UCT.lowerBound(100, 50, 100, 1.0));
        }

        @ParameterizedTest(name = "t={0}, n={1}, c={2} is rejected")
        @CsvSource({"10, 0, 1.0", "10, -1, 1.0", "3, 4, 1.0", "0, 0, 1.0", "10, 1, -0.1",
            "10, 1, NaN"})
        void invalidArgumentsAreRejected(int t, int n, double c)
        {
            assertThrows(IllegalArgumentException.class, () -> UCT.upperBound(t, 0, n, c));
            assertThrows(IllegalArgumentException.class, () -> UCT.lowerBound(t, 0, n, c));
        }
    }

    @Nested
    class Selection
    {
        @Test
        void invalidArgumentsAreRejected()
        {
            Node leaf = new Node(new State(new Board()));
            Node parent = new Node(new State(new Board()));
            expand(parent);

            assertThrows(IllegalArgumentException.class,
                    () -> UCT.findBestNodeWithUCT(null, ID.X, 1.0));
            assertThrows(IllegalArgumentException.class,
                    () -> UCT.findBestNodeWithUCT(leaf, ID.X, 1.0));
            assertThrows(IllegalArgumentException.class,
                    () -> UCT.findBestNodeWithUCT(parent, null, 1.0));
            assertThrows(IllegalArgumentException.class,
                    () -> UCT.findBestNodeWithUCT(parent, ID.Blank, 1.0));
        }

        @Test
        void unvisitedChildIsSelectedFirst()
        {
            Node root = new Node(new State(new Board()));
            List<Node> children = expand(root);
            setStats(root, 20, 10);
            for (int i = 0; i < children.size(); i++)
            {
                if (i != 5)
                {
                    setStats(children.get(i), 2, 2);
                }
            }
            assertSame(children.get(5), UCT.findBestNodeWithUCT(root, ID.X, 1.0));
            assertSame(children.get(5), UCT.findBestNodeWithUCT(root, ID.O, 1.0));
        }

        @Test
        void firstUnvisitedChildWinsWhenSeveralAreUnvisited()
        {
            Node root = new Node(new State(new Board()));
            List<Node> children = expand(root);
            setStats(root, 1, 1);
            setStats(children.get(0), 1, 1);
            assertSame(children.get(1), UCT.findBestNodeWithUCT(root, ID.X, 1.0));
        }

        @Test
        void maxNodeMaximizesUpperBound()
        {
            Node root = new Node(new State(new Board())); // X to play: MAX when MAX is X
            List<Node> children = expand(root).subList(0, 3);
            setStats(root, 11, 5);
            setStats(children.get(0), 4, 2);
            setStats(children.get(1), 1, 0);
            setStats(children.get(2), 5, 3);
            for (Node other : root.getChildren().subList(3, 9))
            {
                setStats(other, 1, 0);
            }
            assertSame(children.get(2), UCT.findBestNodeWithUCT(root, ID.X, FIG2_C));
        }

        @Test
        void minNodeMinimizesLowerBound()
        {
            Node root = new Node(new State(new Board())); // X to play: MIN when MAX is O
            List<Node> children = expand(root);
            setStats(root, 30, 15);
            for (Node child : children)
            {
                setStats(child, 3, 2);
            }
            Node lowest = children.get(7);
            lowest.getState().incrementVisit();
            lowest.getState().addScore(0.0); // n = 4, w = 2: lowest w/n
            assertSame(lowest, UCT.findBestNodeWithUCT(root, ID.O, FIG2_C));
        }

        @Test
        void minExploresRarelyVisitedChildren()
        {
            // Two children with the same win rate. Minimizing the upper bound (the mistake the
            // assignment warns about) would always pick the most visited one and never explore
            // the other. Minimizing the lower bound gives the rarely visited one the bonus.
            Node root = new Node(new State(new Board()));
            List<Node> children = expand(root);
            setStats(root, 100, 50);
            setStats(children.get(0), 90, 45); // w/n = 0.5, visited a lot
            setStats(children.get(1), 2, 1);   // w/n = 0.5, rarely visited
            for (Node other : children.subList(2, 9))
            {
                setStats(other, 50, 50);       // clearly good for MAX: MIN avoids them
            }

            assertSame(children.get(1), UCT.findBestNodeWithUCT(root, ID.O, 1.0));

            Node minimizingUpperBound = children.get(0);
            for (Node child : children)
            {
                State s = child.getState();
                State best = minimizingUpperBound.getState();
                if (UCT.upperBound(100, s.getWinScore(), s.getVisitCount(), 1.0)
                        < UCT.upperBound(100, best.getWinScore(), best.getVisitCount(), 1.0))
                {
                    minimizingUpperBound = child;
                }
            }
            assertSame(children.get(0), minimizingUpperBound);
        }

        @Test
        void tiesGoToTheFirstChild()
        {
            Node root = new Node(new State(new Board()));
            List<Node> children = expand(root);
            setStats(root, 18, 9);
            for (Node child : children)
            {
                setStats(child, 2, 1);
            }
            assertSame(children.get(0), UCT.findBestNodeWithUCT(root, ID.X, 1.0));
            assertSame(children.get(0), UCT.findBestNodeWithUCT(root, ID.O, 1.0));
        }

        @Test
        void followsThePathOfFigure2()
        {
            // Depth 0 (MAX, X to play): v=11, w=5 with children (4,2), (1,0), (5,3).
            Node root = new Node(new State(new Board()));
            List<Node> level1 = expand(root);
            setStats(root, 11, 5);
            setStats(level1.get(0), 4, 2);
            setStats(level1.get(1), 1, 0);
            setStats(level1.get(2), 5, 3);
            // The figure only shows three children; give the rest a value MAX never prefers.
            for (Node other : level1.subList(3, 9))
            {
                setStats(other, 1, 0);
            }
            Node minNode = UCT.findBestNodeWithUCT(root, ID.X, FIG2_C);
            assertSame(level1.get(2), minNode);

            // Depth 1 (MIN, O to play): v=5, w=3 with children (3,1), (1,1).
            List<Node> level2 = expand(minNode);
            setStats(level2.get(0), 3, 1);
            setStats(level2.get(1), 1, 1);
            for (Node other : level2.subList(2, level2.size()))
            {
                setStats(other, 1, 1);
            }
            Node maxNode = UCT.findBestNodeWithUCT(minNode, ID.X, FIG2_C);
            assertSame(level2.get(0), maxNode);

            // Depth 2 (MAX, X to play): v=3, w=1 with children (1,1), (1,0).
            List<Node> level3 = expand(maxNode);
            setStats(level3.get(0), 1, 1);
            for (Node other : level3.subList(1, level3.size()))
            {
                setStats(other, 1, 0);
            }
            assertSame(level3.get(0), UCT.findBestNodeWithUCT(maxNode, ID.X, FIG2_C));
        }
    }
}
