import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link Tree}.
 *
 * @author Martim Neves
 */
class TreeTest
{
    @Test
    void nullRootIsRejected()
    {
        IllegalArgumentException e =
                assertThrows(IllegalArgumentException.class, () -> new Tree(null));
        assertEquals("Root can't be null.", e.getMessage());
    }

    @Test
    void keepsItsRoot()
    {
        Node root = new Node(new State(new Board()));
        assertSame(root, new Tree(root).getRoot());
    }
}
