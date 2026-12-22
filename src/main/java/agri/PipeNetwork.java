package agri;
import java.util.*;
/** Immutable directed pipe network with recursive route search. */
public final class PipeNetwork {
    private final Map<String, List<String>> links;
    /**
     * Precondition: links and its lists non-null. Postcondition: deep copy taken.
     * @param links downstream neighbours of each node
     * @throws NullPointerException if links, a list or an element is null
     */
    public PipeNetwork(Map<String, List<String>> links) {
        Map<String, List<String>> copy = new HashMap<>();
        links.forEach((k, v) -> copy.put(k, List.copyOf(v)));
        this.links = Map.copyOf(copy);
    }
    /**
     * Precondition: from and to non-null.
     * Postcondition: returns a simple path from..to (not necessarily shortest), or an empty list if unreachable.
     * Termination: each call that recurses first adds a new node to the visited set; the node set is finite,
     * so the number of unvisited nodes strictly decreases. Base cases: target found, or node already visited.
     * @param from start node
     * @param to target node
     * @return the path
     */
    public List<String> route(String from, String to) {
        Deque<String> path = new ArrayDeque<>();
        return search(from, to, new HashSet<>(), path) ? List.copyOf(path) : List.of();
    }
    private boolean search(String at, String to, Set<String> seen, Deque<String> path) {
        if (!seen.add(at)) return false;
        path.addLast(at);
        if (at.equals(to)) return true;
        for (String next : links.getOrDefault(at, List.of()))
            if (search(next, to, seen, path)) return true;
        path.removeLast();
        return false;
    }
}
