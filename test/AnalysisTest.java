import static org.junit.jupiter.api.Assertions.*;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

/**
 * Unit tests for {@link Analysis}.
 *
 * @author Martim Neves
 */
class AnalysisTest
{
    /**
     * Gives a node {@code visits} visits, {@code wins} of them won by MAX.
     *
     * @param node the node
     * @param visits number of visits
     * @param wins number of wins, at most {@code visits}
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
     * Creates a root (X to play) with every child expanded.
     *
     * @return the root
     */
    private static Node expandedRoot()
    {
        Node root = new Node(new State(new Board()));
        for (Ilayout child : new Board().children())
        {
            root.addChild(new State(child));
        }
        return root;
    }

    @Test
    void wilsonInterval()
    {
        assertEquals("98.5% [95.7, 99.5]", Analysis.wilson(197, 200));
        assertEquals("0.0% [0.0, 1.9]", Analysis.wilson(0, 200));
        assertEquals("100.0% [98.1, 100.0]", Analysis.wilson(200, 200));
        assertEquals("50.0% [9.5, 90.5]", Analysis.wilson(1, 2));
    }

    @Test
    void wilsonRejectsInvalidCounts()
    {
        assertThrows(IllegalArgumentException.class, () -> Analysis.wilson(0, 0));
        assertThrows(IllegalArgumentException.class, () -> Analysis.wilson(-1, 10));
        assertThrows(IllegalArgumentException.class, () -> Analysis.wilson(11, 10));
    }

    @Test
    void percentage()
    {
        assertEquals("87.5%", Analysis.pct(87.5));
        assertEquals("100.0%", Analysis.pct(100));
    }

    @Test
    void boardPlaysTheMovesInOrder()
    {
        assertEquals(TestUtils.boardOf(0, 4, 8), Analysis.board(0, 4, 8));
        assertEquals(new Board(), Analysis.board());
    }

    @Test
    void accuracyCountsOptimalDecisions()
    {
        Minimax minimax = new Minimax();
        Board corner = TestUtils.boardOf(0); // only the centre is optimal
        assertEquals(100.0, Analysis.accuracy(minimax, corner, trial -> layout -> 4, 4));
        assertEquals(0.0, Analysis.accuracy(minimax, corner, trial -> layout -> 8, 4));
        assertEquals(50.0, Analysis.accuracy(minimax, corner,
                trial -> layout -> trial % 2 == 0 ? 4 : 1, 4));
    }

    @Test
    void variantRejectsLeavesAndNull()
    {
        assertThrows(IllegalArgumentException.class,
                () -> Analysis.minimizeUpperBound(null, ID.X, 1.0));
        Node leaf = new Node(new State(new Board()));
        assertThrows(IllegalArgumentException.class,
                () -> Analysis.minimizeUpperBound(leaf, ID.X, 1.0));
    }

    @Test
    void variantSelectsUnvisitedChildrenFirst()
    {
        Node root = expandedRoot();
        setStats(root, 8, 4);
        List<Node> children = root.getChildren();
        for (int i = 0; i < 8; i++)
        {
            setStats(children.get(i), 1, 1);
        }
        assertSame(children.get(8), Analysis.minimizeUpperBound(root, ID.X, 1.0));
    }

    @Test
    void variantMaximizesTheUpperBoundAtMaxNodes()
    {
        Node root = expandedRoot();
        setStats(root, 100, 50);
        List<Node> children = root.getChildren();
        for (Node child : children)
        {
            setStats(child, 10, 5);
        }
        setStats(children.get(3), 1, 1); // more wins and fewer visits: highest upper bound
        assertSame(children.get(3), Analysis.minimizeUpperBound(root, ID.X, 1.0));
    }

    @Test
    void variantMinimizesTheUpperBoundAtMinNodes()
    {
        // Same win rate everywhere: minimizing the upper bound picks the most visited child,
        // which is exactly what the lower bound of the assignment avoids.
        Node root = expandedRoot();
        setStats(root, 100, 50);
        List<Node> children = root.getChildren();
        setStats(children.get(0), 2, 1);
        setStats(children.get(5), 90, 45);
        for (int i = 1; i < 9; i++)
        {
            if (i != 5)
            {
                setStats(children.get(i), 2, 1);
            }
        }
        assertSame(children.get(5), Analysis.minimizeUpperBound(root, ID.O, 1.0));
        assertNotSame(children.get(5), UCT.findBestNodeWithUCT(root, ID.O, 1.0));
    }

    @Test
    void variantBreaksTiesWithTheFirstChild()
    {
        Node root = expandedRoot();
        setStats(root, 18, 9);
        for (Node child : root.getChildren())
        {
            setStats(child, 2, 1);
        }
        assertSame(root.getChildren().get(0), Analysis.minimizeUpperBound(root, ID.X, 1.0));
        assertSame(root.getChildren().get(0), Analysis.minimizeUpperBound(root, ID.O, 1.0));
    }

    @Test
    void positionsAreConsistent()
    {
        assertEquals(Analysis.TACTICAL.length, Analysis.TACTICAL_NAMES.length);
        assertEquals(Analysis.OPENINGS.length, Analysis.OPENING_NAMES.length);
        for (int[] moves : Analysis.TACTICAL)
        {
            assertFalse(Analysis.board(moves).isGameOver());
        }
    }

    @Test
    @Timeout(60)
    void quickRunPrintsEveryExperiment()
    {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        Analysis.run(Analysis.QUICK, new PrintStream(buffer, true, StandardCharsets.UTF_8));
        String out = buffer.toString(StandardCharsets.UTF_8);
        for (int section = 1; section <= 10; section++)
        {
            assertTrue(out.contains("## " + section + ". "), "section " + section + "\n" + out);
        }
        assertTrue(out.contains("Non-terminal positions: 4520; critical: 3191;"), out);
        assertTrue(out.contains("value of the empty board: 0."), out);
        assertTrue(out.contains("| X in a corner (0) | [4] |"), out);
        assertTrue(out.contains("| **Mean** |"), out);
        assertTrue(out.contains("| Time | MCTS (X) vs Perfect (O) |"), out);
        assertTrue(out.contains("| Moves played | 50 |"), out);
    }

    @Test
    @Timeout(60)
    void mainAcceptsQuick()
    {
        String out = TestUtils.captureOutput(() -> Analysis.main(new String[] {"quick"}));
        assertTrue(out.contains("## 10. "), out);
    }

    @Test
    void configurationIsChosenFromTheArguments()
    {
        assertSame(Analysis.FULL, Analysis.configFor(new String[0]));
        assertSame(Analysis.QUICK, Analysis.configFor(new String[] {"quick"}));
    }

    @Test
    void mainRejectsUnknownArguments()
    {
        assertThrows(IllegalArgumentException.class, () -> Analysis.main(new String[] {"fast"}));
    }
}
