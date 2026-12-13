package planner;

import edu.princeton.cs.algs4.DepthFirstOrder;
import edu.princeton.cs.algs4.Digraph;
import edu.princeton.cs.algs4.DirectedCycle;
import edu.princeton.cs.algs4.SeparateChainingHashST;
import edu.princeton.cs.algs4.Topological;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

final class CoursePlanner {
    private final Map<String, String> courses = new LinkedHashMap<>();
    private final Map<String, Set<String>> prerequisites = new LinkedHashMap<>();

    void add(String code, String title) {
        code = normalize(code);
        title = title.strip();
        if (!code.matches("[A-Z0-9][A-Z0-9_-]*") || title.isEmpty()) {
            throw new IllegalArgumentException("Enter a valid course code and a nonempty title.");
        }
        if (courses.putIfAbsent(code, title) != null) {
            throw new IllegalArgumentException("Duplicate course: " + code);
        }
        prerequisites.put(code, new LinkedHashSet<>());
    }

    void remove(String code) {
        String existing = require(code);
        courses.remove(existing);
        prerequisites.remove(existing);
        for (Set<String> direct : prerequisites.values()) {
            direct.remove(existing);
        }
    }

    void link(String prerequisite, String course) {
        prerequisite = require(prerequisite);
        course = require(course);
        if (!prerequisites.get(course).add(prerequisite)) {
            throw new IllegalArgumentException("That prerequisite already exists.");
        }
    }

    void unlink(String prerequisite, String course) {
        if (!prerequisites.get(require(course)).remove(require(prerequisite))) {
            throw new IllegalArgumentException("That prerequisite does not exist.");
        }
    }

    List<String> direct(String course) {
        return List.copyOf(prerequisites.get(require(course)));
    }

    List<String> eligible(List<String> completed) {
        Set<String> known = new LinkedHashSet<>();
        for (String code : completed) {
            known.add(require(code));
        }
        List<String> result = new ArrayList<>();
        for (String code : courses.keySet()) {
            if (!known.contains(code) && known.containsAll(prerequisites.get(code))) {
                result.add(code);
            }
        }
        return result;
    }

    List<String> dependencies() {
        List<String> lines = new ArrayList<>();
        for (String code : courses.keySet()) {
            Set<String> direct = prerequisites.get(code);
            lines.add(code + " (" + courses.get(code) + ") requires "
                    + (direct.isEmpty() ? "none" : String.join(", ", direct)));
        }
        return lines;
    }

    Curriculum snapshot() {
        List<String> codes = List.copyOf(courses.keySet());
        SeparateChainingHashST<String, Integer> indices = new SeparateChainingHashST<>();
        Digraph graph = new Digraph(codes.size());
        for (int index = 0; index < codes.size(); index++) {
            indices.put(codes.get(index), index);
        }
        for (String code : codes) {
            for (String prerequisite : prerequisites.get(code)) {
                graph.addEdge(indices.get(prerequisite), indices.get(code));
            }
        }
        return new Curriculum(graph, codes);
    }

    private String require(String code) {
        String normalized = normalize(code);
        if (!courses.containsKey(normalized)) {
            throw new IllegalArgumentException("Unknown course: " + normalized);
        }
        return normalized;
    }

    private static String normalize(String code) {
        return code.strip().toUpperCase(Locale.ROOT);
    }

    record Curriculum(Digraph graph, List<String> codes) {
        List<String> names(Iterable<Integer> vertices) {
            List<String> result = new ArrayList<>();
            for (int vertex : vertices) {
                result.add(codes.get(vertex));
            }
            return result;
        }

        List<String> cycle() {
            DirectedCycle detector = new DirectedCycle(graph);
            return detector.hasCycle() ? names(detector.cycle()) : List.of();
        }
    }

    static Iterable<Integer> dfsOrder(Digraph graph) {
        return new Topological(graph).order();
    }

    static Iterable<Integer> reversePostorder(Digraph graph) {
        return new DepthFirstOrder(graph).reversePost();
    }

    // A null result indicates that some vertices are trapped by a cycle.
    static List<Integer> kahnOrder(Digraph graph) {
        int[] remaining = new int[graph.V()];
        ArrayDeque<Integer> ready = new ArrayDeque<>();
        for (int vertex = 0; vertex < graph.V(); vertex++) {
            remaining[vertex] = graph.indegree(vertex);
            if (remaining[vertex] == 0) {
                ready.addLast(vertex);
            }
        }
        List<Integer> order = new ArrayList<>();
        while (!ready.isEmpty()) {
            int vertex = ready.removeFirst();
            order.add(vertex);
            for (int dependent : graph.adj(vertex)) {
                remaining[dependent]--;
                if (remaining[dependent] == 0) {
                    ready.addLast(dependent);
                }
            }
        }
        return order.size() == graph.V() ? order : null;
    }
}
