import static org.junit.jupiter.api.Assertions.*;

import java.util.Random;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Unit tests for {@link MonteCarloTreeSearch}.
 *
 * <p>
 * The search is limited by time, so the number of iterations changes from run to run. The tactical
 * tests use positions where the right move is found within a few hundred iterations, far fewer than
 * any machine runs in the time given.
 *
 * @author Martim Neves
 */
class MonteCarloTreeSearchTest
{
    /** Time budget for the tests that check the quality of the moves. */
    private static final long THINK_MILLIS = 200;

    /** Time budget for the tests that only check structure. */
    private static final long QUICK_MILLIS = 20;

    /**
     * Creates an agent with a seeded random source and the default exploration constant.
     *
     * @param millis the time budget
     * @return the agent
     */
    private static MonteCarloTreeSearch agent(long millis)
    {
        return new MonteCarloTreeSearch(millis, UCT.DEFAULT_EXPLORATION, new Random(42));
    }

    @Nested
    class Construction
    {
        @ParameterizedTest
        @ValueSource(longs = {0, -1, Long.MIN_VALUE})
        void nonPositiveTimeLimitIsRejected(long millis)
        {
            assertThrows(IllegalArgumentException.class, () -> new MonteCarloTreeSearch(millis));
            assertThrows(IllegalArgumentException.class,
                    () -> new MonteCarloTreeSearch(millis, 1.0, new Random()));
        }

        @ParameterizedTest
        @ValueSource(doubles = {-0.1, Double.NaN, Double.NEGATIVE_INFINITY})
        void invalidExplorationConstantIsRejected(double c)
        {
            assertThrows(IllegalArgumentException.class,
                    () -> new MonteCarloTreeSearch(10, c, new Random()));
        }

        @Test
        void nullRandomIsRejected()
        {
            assertThrows(IllegalArgumentException.class,
                    () -> new MonteCarloTreeSearch(10, 1.0, null));
        }

        @Test
        void nullTreePolicyIsRejected()
        {
            assertThrows(IllegalArgumentException.class,
                    () -> new MonteCarloTreeSearch(10, 1.0, new Random(), null));
        }

        @Test
        void givenTreePolicyIsUsedInSelection()
        {
            int[] calls = {0};
            TreePolicy counting = (node, max, c) -> {
                calls[0]++;
                return UCT.findBestNodeWithUCT(node, max, c);
            };
            MonteCarloTreeSearch mcts =
                    new MonteCarloTreeSearch(QUICK_MILLIS, 1.0, new Random(4), counting);
            Board board = TestUtils.boardOf(4);
            assertTrue(board.getAvailableMoves().contains(mcts.play(board)));
            assertTrue(calls[0] > 0);
        }

        @Test
        void zeroExplorationIsAllowed()
        {
            MonteCarloTreeSearch greedy = new MonteCarloTreeSearch(QUICK_MILLIS, 0.0, new Random(1));
            assertTrue(new Board().getAvailableMoves().contains(greedy.play(new Board())));
        }

        @Test
        void defaultConstructorPlaysValidMoves()
        {
            MonteCarloTreeSearch mcts = new MonteCarloTreeSearch(QUICK_MILLIS);
            Board board = TestUtils.boardOf(4);
            assertTrue(board.getAvailableMoves().contains(mcts.play(board)));
        }
    }

    @Nested
    class Preconditions
    {
        @Test
        void nullLayoutIsRejected()
        {
            MonteCarloTreeSearch mcts = agent(QUICK_MILLIS);
            assertThrows(IllegalArgumentException.class, () -> mcts.play(null));
            assertThrows(IllegalArgumentException.class, () -> mcts.search(null));
        }

        @Test
        void finishedGameIsRejected()
        {
            MonteCarloTreeSearch mcts = agent(QUICK_MILLIS);
            Board won = TestUtils.boardOf(0, 3, 1, 4, 2);
            Board drawn = TestUtils.boardOf(0, 1, 2, 4, 3, 5, 7, 6, 8);
            assertThrows(IllegalStateException.class, () -> mcts.play(won));
            assertThrows(IllegalStateException.class, () -> mcts.search(won));
            assertThrows(IllegalStateException.class, () -> mcts.play(drawn));
        }
    }

    @Nested
    class Rewards
    {
        @Test
        void rewardIsCountedForMax()
        {
            assertEquals(MonteCarloTreeSearch.WIN, MonteCarloTreeSearch.reward(ID.X, ID.X));
            assertEquals(MonteCarloTreeSearch.WIN, MonteCarloTreeSearch.reward(ID.O, ID.O));
            assertEquals(MonteCarloTreeSearch.LOSS, MonteCarloTreeSearch.reward(ID.O, ID.X));
            assertEquals(MonteCarloTreeSearch.LOSS, MonteCarloTreeSearch.reward(ID.X, ID.O));
            assertEquals(MonteCarloTreeSearch.DRAW, MonteCarloTreeSearch.reward(ID.Blank, ID.X));
            assertEquals(MonteCarloTreeSearch.DRAW, MonteCarloTreeSearch.reward(ID.Blank, ID.O));
        }

        @Test
        void rewardValues()
        {
            assertEquals(1.0, MonteCarloTreeSearch.WIN);
            assertEquals(0.5, MonteCarloTreeSearch.DRAW);
            assertEquals(0.0, MonteCarloTreeSearch.LOSS);
        }
    }

    @Nested
    class SearchTree
    {
        @Test
        void rootHoldsTheLayoutAndOneChildPerMoveInIndexOrder()
        {
            Board board = TestUtils.boardOf(0, 4);
            Tree tree = agent(QUICK_MILLIS).search(board);
            Node root = tree.getRoot();

            assertSame(board, root.getState().getLayout());
            assertTrue(root.isRoot());
            assertEquals(7, root.getChildren().size());
            int[] expectedMoves = {1, 2, 3, 5, 6, 7, 8};
            for (int i = 0; i < expectedMoves.length; i++)
            {
                Node child = root.getChildren().get(i);
                assertEquals(expectedMoves[i], child.getState().getMove());
                assertSame(root, child.getParent());
            }
        }

        @Test
        void visitsAddUp()
        {
            Node root = agent(QUICK_MILLIS).search(new Board()).getRoot();
            assertVisitsAddUp(root);
            assertTrue(root.getState().getVisitCount() > 0);
        }

        @Test
        void winScoreIsBetweenZeroAndVisits()
        {
            Node root = agent(QUICK_MILLIS).search(new Board()).getRoot();
            assertScoresInRange(root);
        }

        @Test
        void expansionSimulatesEverySuccessor()
        {
            // The first iteration expands the root and simulates once from each of its children,
            // so even the shortest search has visited every move.
            Node root = new MonteCarloTreeSearch(1, UCT.DEFAULT_EXPLORATION, new Random(3))
                    .search(TestUtils.boardOf(4)).getRoot();
            assertEquals(8, root.getChildren().size());
            assertTrue(root.getState().getVisitCount() >= 8);
            for (Node child : root.getChildren())
            {
                assertTrue(child.getState().getVisitCount() >= 1);
            }
        }

        @Test
        void searchNearTheEndReachesTerminalNodes()
        {
            // Two empty cells: the tree reaches every terminal position many times.
            Board board = TestUtils.boardOf(0, 1, 2, 4, 3, 5, 7);
            Node root = agent(QUICK_MILLIS).search(board).getRoot();
            assertEquals(2, root.getChildren().size());
            assertVisitsAddUp(root);
            assertScoresInRange(root);
            boolean foundTerminal = false;
            for (Node child : root.getChildren())
            {
                for (Node grandChild : child.getChildren())
                {
                    foundTerminal |= grandChild.getState().isTerminal();
                }
            }
            assertTrue(foundTerminal);
        }

        @Test
        void winningChildIsTerminalAndAlwaysWon()
        {
            // X to play; cell 2 wins at once, so that child is terminal and every visit is a win.
            Board board = TestUtils.boardOf(0, 3, 1, 4);
            Node root = agent(THINK_MILLIS).search(board).getRoot();
            Node win = root.getChildren().stream()
                    .filter(c -> c.getState().getMove() == 2).findFirst().orElseThrow();
            assertTrue(win.getState().isTerminal());
            assertTrue(win.isLeaf());
            assertEquals(win.getState().getVisitCount(), win.getState().getWinScore());
        }

        @Test
        void searchDoesNotChangeTheLayout()
        {
            Board board = TestUtils.boardOf(4, 0);
            Board before = board.clone();
            agent(QUICK_MILLIS).search(board);
            assertEquals(before, board);
            assertEquals(before.getTurn(), board.getTurn());
            assertEquals(before.getAvailableMoves(), board.getAvailableMoves());
            assertEquals(before.getLastMove(), board.getLastMove());
        }

        @Test
        @Timeout(5)
        void searchRespectsTheTimeLimit()
        {
            long start = System.nanoTime();
            agent(100).search(new Board());
            long elapsed = (System.nanoTime() - start) / 1_000_000;
            assertTrue(elapsed >= 100, "searched for " + elapsed + " ms");
            assertTrue(elapsed < 1000, "searched for " + elapsed + " ms");
        }

        /**
         * Checks, for every node, that its visits equal the visits of its children plus the
         * simulations that started on the node itself: none for the root (it is expanded in the
         * first iteration), exactly one for any other non-terminal node (made right after it was
         * attached), and every selection for a terminal leaf. Since expansion simulates every new
         * successor, no node is ever left unvisited.
         *
         * @param node the root of the subtree to check
         */
        private void assertVisitsAddUp(Node node)
        {
            int childVisits = 0;
            for (Node child : node.getChildren())
            {
                assertTrue(child.getState().getVisitCount() >= 1, "unvisited child");
                childVisits += child.getState().getVisitCount();
                assertVisitsAddUp(child);
            }
            int own = node.getState().getVisitCount() - childVisits;
            if (node.isRoot())
            {
                assertEquals(0, own, "the root never starts a simulation");
            }
            else if (!node.getState().isTerminal())
            {
                assertEquals(1, own, "own simulations of a non-terminal node");
            }
            else
            {
                assertTrue(node.isLeaf());
            }
        }

        /**
         * Checks that every node has {@code 0 <= w <= n}.
         *
         * @param node the root of the subtree to check
         */
        private void assertScoresInRange(Node node)
        {
            State s = node.getState();
            assertTrue(s.getWinScore() >= 0 && s.getWinScore() <= s.getVisitCount());
            for (Node child : node.getChildren())
            {
                assertScoresInRange(child);
            }
        }
    }

    @Nested
    class Play
    {
        @Test
        void onlyMoveIsReturnedWithoutSearching()
        {
            Board board = TestUtils.boardOf(0, 1, 2, 4, 3, 5, 7, 6);
            long start = System.currentTimeMillis();
            assertEquals(8, new MonteCarloTreeSearch(10_000).play(board));
            assertTrue(System.currentTimeMillis() - start < 1000);
        }

        @Test
        void playDoesNotChangeTheLayout()
        {
            Board board = TestUtils.boardOf(4);
            Board before = board.clone();
            agent(QUICK_MILLIS).play(board);
            assertEquals(before, board);
            assertEquals(before.getTurn(), board.getTurn());
        }

        @RepeatedTest(5)
        void playReturnsAnAvailableMove()
        {
            Board board = TestUtils.boardOf(0, 4);
            assertTrue(board.getAvailableMoves().contains(
                    new MonteCarloTreeSearch(QUICK_MILLIS).play(board)));
        }

        @Test
        void xTakesAnImmediateWin()
        {
            // X . .     X has 0 and 1: cell 2 wins.
            // O O .     O threatens 5.
            // . . .
            assertEquals(2, agent(THINK_MILLIS).play(TestUtils.boardOf(0, 3, 1, 4)));
        }

        @Test
        void oPrefersWinningToBlocking()
        {
            // X X .     X threatens 2, but O wins at once on 5.
            // O O .
            // . . X
            assertEquals(5, agent(THINK_MILLIS).play(TestUtils.boardOf(0, 3, 1, 4, 8)));
        }

        @Test
        void oBlocksAnImmediateThreat()
        {
            // X X .     O must block on 2.
            // . O .
            // . . .
            assertEquals(2, agent(THINK_MILLIS).play(TestUtils.boardOf(0, 4, 1)));
        }

        @Test
        void xBlocksAnImmediateThreat()
        {
            // X . O     O threatens the anti-diagonal 2-4-6: X must block on 6.
            // . O .
            // . X .
            assertEquals(6, agent(THINK_MILLIS).play(TestUtils.boardOf(0, 4, 7, 2)));
        }

        @Test
        void xCreatesAFork()
        {
            // X O .     No one can win at once. X on 3 (threatens 5 and 6) or X on 6 (threatens
            // . X .     2 and 3) makes two threats; O can only block one, so X wins.
            // . . O
            int move = agent(THINK_MILLIS).play(TestUtils.boardOf(0, 1, 4, 8));
            assertTrue(move == 3 || move == 6, "played " + move);
        }

        @Test
        void oDefendsAgainstTheOppositeCornersTrap()
        {
            // X . .     After X takes opposite corners, O must play an edge, not a corner,
            // . O .     or X forks and wins.
            // . . X
            int move = agent(500).play(TestUtils.boardOf(0, 4, 8));
            assertTrue(move == 1 || move == 3 || move == 5 || move == 7, "played " + move);
        }

        @Test
        void neverLosesToARandomPlayer()
        {
            IAgent mcts = agent(30);
            for (int game = 0; game < 10; game++)
            {
                IAgent random = new XAgent(new Random(game));
                assertNotEquals(ID.O, Experiment.playGame(mcts, random), "game " + game);
                assertNotEquals(ID.X, Experiment.playGame(random, mcts), "game " + game);
            }
        }

        @Test
        void selfPlayEndsInADraw()
        {
            IAgent mcts = agent(THINK_MILLIS);
            assertEquals(ID.Blank, Experiment.playGame(mcts, mcts));
        }

        @Test
        void neverLosesToAPerfectPlayer()
        {
            IAgent mcts = agent(THINK_MILLIS);
            Minimax minimax = new Minimax();
            for (int game = 0; game < 3; game++)
            {
                IAgent perfect = new MinimaxAgent(minimax, new Random(game));
                assertEquals(ID.Blank, Experiment.playGame(mcts, perfect), "game " + game);
                assertEquals(ID.Blank, Experiment.playGame(perfect, mcts), "game " + game);
            }
        }
    }

    @Nested
    class SimulationLimit
    {
        /**
         * Creates an agent limited by the number of simulations.
         *
         * @param simulations the simulation limit
         * @param seed the seed of the simulations
         * @return the agent
         */
        private MonteCarloTreeSearch limited(int simulations, long seed)
        {
            return MonteCarloTreeSearch.withSimulationLimit(simulations, UCT.DEFAULT_EXPLORATION,
                    new Random(seed), UCT::findBestNodeWithUCT);
        }

        @ParameterizedTest
        @ValueSource(ints = {0, -1, Integer.MIN_VALUE})
        void nonPositiveLimitIsRejected(int simulations)
        {
            assertThrows(IllegalArgumentException.class, () -> limited(simulations, 1));
        }

        @Test
        void otherArgumentsAreChecked()
        {
            assertThrows(IllegalArgumentException.class, () -> MonteCarloTreeSearch
                    .withSimulationLimit(10, -1, new Random(), UCT::findBestNodeWithUCT));
            assertThrows(IllegalArgumentException.class, () -> MonteCarloTreeSearch
                    .withSimulationLimit(10, 1, null, UCT::findBestNodeWithUCT));
            assertThrows(IllegalArgumentException.class,
                    () -> MonteCarloTreeSearch.withSimulationLimit(10, 1, new Random(), null));
        }

        @ParameterizedTest
        @ValueSource(ints = {1, 9, 100, 1000, 5000})
        void stopsRightAfterTheLimit(int simulations)
        {
            // The first iteration simulates once from each of the 9 children, and every later
            // iteration adds at most 9 simulations, so the search stops before limit + 9.
            int visits = limited(simulations, 3).search(new Board()).getRoot().getState()
                    .getVisitCount();
            assertTrue(visits >= Math.max(simulations, 9), "visits " + visits);
            assertTrue(visits < Math.max(simulations, 9) + 9, "visits " + visits);
        }

        @Test
        void sameSeedBuildsTheSameTree()
        {
            Board board = TestUtils.boardOf(0);
            Node a = limited(2000, 7).search(board).getRoot();
            Node b = limited(2000, 7).search(board).getRoot();
            assertEquals(a.getState().getVisitCount(), b.getState().getVisitCount());
            for (int i = 0; i < a.getChildren().size(); i++)
            {
                State sa = a.getChildren().get(i).getState();
                State sb = b.getChildren().get(i).getState();
                assertEquals(sa.getVisitCount(), sb.getVisitCount(), "child " + i);
                assertEquals(sa.getWinScore(), sb.getWinScore(), "child " + i);
            }
        }

        @Test
        void findsTheTacticalMoves()
        {
            assertEquals(2, limited(2000, 1).play(TestUtils.boardOf(0, 3, 1, 4)));
            assertEquals(2, limited(2000, 1).play(TestUtils.boardOf(0, 4, 1)));
        }
    }
}
