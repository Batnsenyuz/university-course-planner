package planner;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Scanner;

public final class Main {
    private Main() {}

    static CoursePlanner load(Path directory) throws IOException {
        CoursePlanner planner = new CoursePlanner();
        read(directory.resolve("courses.tsv"), planner::add);
        read(directory.resolve("prerequisites.tsv"), planner::link);
        return planner;
    }

    private static void read(Path path, PairConsumer consumer) throws IOException {
        try (var lines = Files.newBufferedReader(path)) {
            int lineNumber = 0;
            String line;
            while ((line = lines.readLine()) != null) {
                lineNumber++;
                if (line.isBlank() || line.startsWith("#")) {
                    continue;
                }
                String[] columns = line.split("\t", -1);
                try {
                    if (columns.length != 2) {
                        throw new IllegalArgumentException("Expected two tab-separated columns.");
                    }
                    consumer.accept(columns[0], columns[1]);
                } catch (IllegalArgumentException error) {
                    throw new IOException(path + ":" + lineNumber + ": " + error.getMessage(), error);
                }
            }
        }
    }

    public static void main(String[] args) {
        if (args.length > 1) {
            System.err.println("Usage: planner.Main [dataset-directory]");
            System.exit(1);
        }
        CoursePlanner planner;
        try {
            planner = args.length == 0 ? new CoursePlanner() : load(Path.of(args[0]));
        } catch (IOException error) {
            System.err.println("Dataset error: " + error.getMessage());
            System.exit(1);
            return;
        }
        try (Scanner input = new Scanner(System.in)) {
            while (true) {
                System.out.println("""
                        University Course Planner
                        1. Add course
                        2. Remove course
                        3. Add prerequisite
                        4. Remove prerequisite
                        5. Show direct prerequisites
                        6. Plan course order
                        7. Check eligibility
                        8. Show dependencies
                        0. Exit""");
                if (!input.hasNextLine()) {
                    return;
                }
                try {
                    switch (input.nextLine().strip()) {
                        case "1" -> planner.add(prompt(input, "Course code: "), prompt(input, "Title: "));
                        case "2" -> planner.remove(prompt(input, "Course code: "));
                        case "3" -> planner.link(prompt(input, "Prerequisite code: "), prompt(input, "Dependent course: "));
                        case "4" -> planner.unlink(prompt(input, "Prerequisite code: "), prompt(input, "Dependent course: "));
                        case "5" -> show(planner.direct(prompt(input, "Course code: ")));
                        case "6" -> plan(planner.snapshot());
                        case "7" -> {
                            String entry = prompt(input, "Completed course codes (comma-separated): ");
                            show(planner.eligible(entry.isBlank() ? List.of() : List.of(entry.split(",", -1))));
                        }
                        case "8" -> {
                            List<String> dependencies = planner.dependencies();
                            if (dependencies.isEmpty()) {
                                System.out.println("No courses.");
                            }
                            dependencies.forEach(System.out::println);
                        }
                        case "0" -> { return; }
                        default -> System.out.println("Choose an option from 0 to 8.");
                    }
                } catch (IllegalArgumentException error) {
                    System.out.println("Error: " + error.getMessage());
                } catch (java.util.NoSuchElementException endOfInput) {
                    return;
                }
            }
        }
    }

    private static void plan(CoursePlanner.Curriculum curriculum) {
        var dfs = CoursePlanner.dfsOrder(curriculum.graph());
        var kahn = CoursePlanner.kahnOrder(curriculum.graph());
        if (dfs == null || kahn == null) {
            System.out.println("Circular prerequisites: " + String.join(" -> ", curriculum.cycle()));
            return;
        }
        System.out.print("DFS order: ");
        show(curriculum.names(dfs));
        System.out.print("Kahn order: ");
        show(curriculum.names(kahn));
    }

    private static String prompt(Scanner input, String message) {
        System.out.print(message);
        return input.nextLine();
    }

    private static void show(List<String> values) {
        System.out.println(values.isEmpty() ? "None." : String.join(", ", values));
    }

    @FunctionalInterface
    private interface PairConsumer {
        void accept(String first, String second);
    }
}
