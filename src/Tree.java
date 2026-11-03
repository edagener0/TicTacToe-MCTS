public class Tree {
    
    private Node root;

    public Tree(Node root)
    {
        validateRoot(root);
        this.root = root;
    }

    public Node getRoot()
    {
        return root;
    }

    public void setRoot(Node root)
    {
        validateRoot(root);
        this.root = root;
    }

    private static void validateRoot(Node root)
    {
        if (root == null)
        {
            throw new IllegalArgumentException("Root can't be null.");
        }
    }
}
