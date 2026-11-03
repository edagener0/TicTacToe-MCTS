/**
 * A tree policy: the rule MCTS uses in the selection phase to choose which child of a node to
 * descend into.
 *
 * <p>
 * The agent uses {@link UCT#findBestNodeWithUCT(Node, ID, double)} by default. Other policies can be
 * given to {@link MonteCarloTreeSearch} to compare them with exactly the same search, as
 * {@link Analysis} does to measure the effect of the rule used at MIN nodes.
 *
 * @author Martim Neves
 */
@FunctionalInterface
public interface TreePolicy
{
    /**
     * Selects the child of {@code node} that the search descends into.
     *
     * @pre {@code node != null}, {@code !node.isLeaf()}, {@code maxPlayer} is {@link ID#X} or
     *      {@link ID#O}, and {@code c >= 0}.
     * @post the tree is unchanged; the result is one of {@code node.getChildren()}.
     * @param node the node whose children are compared
     * @param maxPlayer the player the search is choosing a move for (MAX)
     * @param c the exploration constant
     * @return the selected child
     */
    Node select(Node node, ID maxPlayer, double c);
}
