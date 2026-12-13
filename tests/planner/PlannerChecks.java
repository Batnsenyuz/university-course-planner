package planner;

import edu.princeton.cs.algs4.Digraph;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.function.Function;

public final class PlannerChecks {
    public static void main(String[] args) throws Exception {
        CoursePlanner empty = new CoursePlanner();
        check(valid(empty.snapshot().graph(), CoursePlanner.kahnOrder(empty.snapshot().graph())),
                "T01 Empty curriculum has an empty order");

        CoursePlanner planner = Main.load(Path.of("data"));
        var curriculum = planner.snapshot();
        check(curriculum.graph().V() == 25 && curriculum.graph().E() == 44,
                "T02 Dataset has 25 courses and 44 relationships");
        check(planner.direct("cs104").equals(List.of("CS102", "CS101"))
                        && planner.eligible(List.of()).equals(List.of("CS101", "CS102", "CS103"))
                        && planner.eligible(List.of("CS101", "CS102")).contains("CS104"),
                "T03 Direct prerequisites and eligibility use normalized course codes");
        check(rejected(() -> planner.add("CS101", "Duplicate"))
                        && rejected(() -> planner.link("CS999", "CS104"))
                        && rejected(() -> planner.link("CS102", "CS104"))
                        && rejected(() -> planner.eligible(List.of("CS999"))),
                "T04 Duplicate and unknown inputs are rejected");
        Digraph graph = curriculum.graph();
        check(valid(graph, CoursePlanner.dfsOrder(graph))
                        && valid(graph, CoursePlanner.reversePostorder(graph))
                        && valid(graph, CoursePlanner.kahnOrder(graph)),
                "T05 Every edge points forward in each generated order");

        planner.link("CS104", "CS101");
        var cyclic = planner.snapshot();
        check(CoursePlanner.dfsOrder(cyclic.graph()) == null
                        && CoursePlanner.kahnOrder(cyclic.graph()) == null
                        && cyclic.cycle().size() == 3 && cyclic.cycle().contains("CS104")
                        && cyclic.cycle().getFirst().equals(cyclic.cycle().getLast()),
                "T06 Both methods reject a cycle and DirectedCycle reports a closed path");
        planner.unlink("CS104", "CS101");
        check(planner.snapshot().cycle().isEmpty(), "T07 Removing the back edge restores a DAG");
        planner.remove("CS101");
        check(!planner.direct("CS104").contains("CS101") && planner.snapshot().graph().V() == 24,
                "T08 Removing a course removes its incident edges");

        CoursePlanner isolated = new CoursePlanner();
        isolated.add("X", "Isolated");
        isolated.link("X", "X");
        var selfLoop = isolated.snapshot();
        check(CoursePlanner.kahnOrder(selfLoop.graph()) == null
                        && selfLoop.cycle().equals(List.of("X", "X")),
                "T09 Self-prerequisite is reported as a cycle");

        System.out.println("\nV,E,DFS_median_us,Kahn_median_us");
        for (int size : new int[]{25, 100, 250, 500, 1000, 2000}) {
            Digraph sample = new Digraph(size);
            for (int vertex = 3; vertex < size; vertex++) {
                sample.addEdge(vertex - 2, vertex);
                sample.addEdge(vertex - 3, vertex);
            }
            if (!valid(sample, CoursePlanner.dfsOrder(sample))
                    || !valid(sample, CoursePlanner.kahnOrder(sample))) {
                throw new AssertionError("Invalid benchmark order");
            }
            compare(sample);
        }
    }

    private static boolean rejected(Runnable operation) {
        try {
            operation.run();
            return false;
        } catch (IllegalArgumentException expected) {
            return true;
        }
    }

    private static boolean valid(Digraph graph, Iterable<Integer> order) {
        if (order == null) {
            return false;
        }
        int[] positions = new int[graph.V()];
        Arrays.fill(positions, -1);
        int count = 0;
        for (int vertex : order) {
            if (vertex < 0 || vertex >= graph.V() || positions[vertex] != -1) {
                return false;
            }
            positions[vertex] = count++;
        }
        if (count != graph.V()) {
            return false;
        }
        for (int vertex = 0; vertex < graph.V(); vertex++) {
            for (int dependent : graph.adj(vertex)) {
                if (positions[vertex] >= positions[dependent]) {
                    return false;
                }
            }
        }
        return true;
    }

    private static void check(boolean passed, String description) {
        if (!passed) {
            throw new AssertionError(description);
        }
        System.out.println("PASS " + description);
    }

    private static void compare(Digraph graph) {
        int samples = 121;
        long[] dfs = new long[samples];
        long[] kahn = new long[samples];
        for (int i = -100; i < samples; i++) {
            long first;
            long second;
            if (i % 2 == 0) {
                first = time(graph, CoursePlanner::dfsOrder);
                second = time(graph, CoursePlanner::kahnOrder);
            } else {
                second = time(graph, CoursePlanner::kahnOrder);
                first = time(graph, CoursePlanner::dfsOrder);
            }
            if (i >= 0) {
                dfs[i] = first;
                kahn[i] = second;
            }
        }
        Arrays.sort(dfs);
        Arrays.sort(kahn);
        System.out.printf(java.util.Locale.ROOT, "%d,%d,%.3f,%.3f%n",
                graph.V(), graph.E(), dfs[samples / 2] / 1000.0, kahn[samples / 2] / 1000.0);
    }

    private static volatile int checksum;

    private static long time(Digraph graph, Function<Digraph, Iterable<Integer>> algorithm) {
        long start = System.nanoTime();
        Iterable<Integer> order = algorithm.apply(graph);
        long elapsed = System.nanoTime() - start;
        int sum = 0;
        for (int vertex : order) {
            sum += vertex;
        }
        checksum = sum;
        return elapsed;
    }
}
