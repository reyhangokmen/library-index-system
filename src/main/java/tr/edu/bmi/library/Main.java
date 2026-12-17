package tr.edu.bmi.library;

import tr.edu.bmi.library.bench.BenchmarkRunner;
import tr.edu.bmi.library.db.LibraryDatabase;
import tr.edu.bmi.library.model.BookRecord;

import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Scanner;

/**
 * CLI for BMI3241 library file-organization project.
 * Team: Burak Maydan, Reyhan Gökmen, Omer Semih Uzun (BMI3241)
 */
public final class Main {

    private Main() {
    }

    public static void main(String[] args) throws Exception {
        Path projectRoot = Paths.get(".").toAbsolutePath().normalize();
        Path dataset = resolveDataset(projectRoot);
        Path dataDir = projectRoot.resolve("data");

        if (args.length > 0) {
            switch (args[0].toLowerCase()) {
                case "build" -> {
                    long max = args.length > 1 ? Long.parseLong(args[1]) : 0;
                    build(dataDir, dataset, max);
                    return;
                }
                case "bench" -> {
                    new BenchmarkRunner(dataset, projectRoot.resolve("benchmark")).runAll();
                    return;
                }
                case "help" -> {
                    printHelp();
                    return;
                }
                default -> System.out.println("Unknown command. Use: build | bench | help");
            }
        }

        runMenu(dataDir, dataset);
    }

    private static Path resolveDataset(Path projectRoot) {
        Path inProject = projectRoot.resolve("..").resolve("books_dataset.txt").normalize();
        if (inProject.toFile().exists()) {
            return inProject;
        }
        Path desktop = Paths.get(System.getProperty("user.home"), "Desktop");
        try {
            var folders = java.nio.file.Files.list(desktop)
                    .filter(p -> p.getFileName().toString().toLowerCase().startsWith("file"))
                    .toList();
            for (Path f : folders) {
                Path candidate = f.resolve("books_dataset.txt");
                if (candidate.toFile().exists()) {
                    return candidate;
                }
            }
        } catch (IOException ignored) {
        }
        return inProject;
    }

    private static void build(Path dataDir, Path dataset, long max) throws IOException {
        try (LibraryDatabase db = new LibraryDatabase(dataDir, dataset)) {
            db.open();
            db.buildFromDataset(max);
        }
    }

    private static void runMenu(Path dataDir, Path dataset) throws IOException {
        try (LibraryDatabase db = new LibraryDatabase(dataDir, dataset);
             Scanner sc = new Scanner(System.in)) {
            db.open();
            if (!db.isBuilt()) {
                System.out.println("No index found. Building first 10000 records for quick start...");
                db.buildFromDataset(10_000);
            } else {
                db.loadIndexes();
                System.out.println("Loaded existing data: " + db.getRecordCount() + " records.");
            }

            boolean running = true;
            while (running) {
                printMenu();
                String choice = sc.nextLine().trim();
                switch (choice) {
                    case "1" -> {
                        System.out.print("Title: ");
                        String q = sc.nextLine();
                        TimedResult<List<BookRecord>> tr = timed(() -> db.searchByTitle(q));
                        printBooks(tr.result);
                        printTiming(tr.elapsedMs, tr.result.size() + " result(s)");
                    }
                    case "2" -> {
                        System.out.print("Author: ");
                        String q = sc.nextLine();
                        TimedResult<List<BookRecord>> tr = timed(() -> db.searchByAuthor(q));
                        printBooks(tr.result);
                        printTiming(tr.elapsedMs, tr.result.size() + " result(s)");
                    }
                    case "3" -> {
                        System.out.print("Genre: ");
                        String q = sc.nextLine();
                        TimedResult<List<BookRecord>> tr = timed(() -> db.searchByGenre(q));
                        printBooks(tr.result);
                        printTiming(tr.elapsedMs, tr.result.size() + " result(s)");
                    }
                    case "4" -> {
                        System.out.print("Id: ");
                        int id = Integer.parseInt(sc.nextLine().trim());
                        TimedResult<BookRecord> tr = timed(() -> db.getById(id));
                        System.out.println(tr.result == null ? "  Not found." : "  " + tr.result);
                        printTiming(tr.elapsedMs, tr.result == null ? "miss" : "hit");
                    }
                    case "5" -> {
                        System.out.print("Title: ");
                        String t = sc.nextLine();
                        System.out.print("Author: ");
                        String a = sc.nextLine();
                        System.out.print("Genre: ");
                        String g = sc.nextLine();
                        System.out.print("Year: ");
                        int y = Integer.parseInt(sc.nextLine().trim());
                        BookRecord created = db.insert(new BookRecord(0, t, a, g, y));
                        db.saveIndexes();
                        System.out.println("Inserted: " + created);
                    }
                    case "6" -> {
                        System.out.print("Id: ");
                        int id = Integer.parseInt(sc.nextLine().trim());
                        System.out.print("New title: ");
                        String t = sc.nextLine();
                        System.out.print("New author: ");
                        String a = sc.nextLine();
                        System.out.print("New genre: ");
                        String g = sc.nextLine();
                        System.out.print("New year: ");
                        int y = Integer.parseInt(sc.nextLine().trim());
                        System.out.println(db.update(id, t, a, g, y) ? "Updated." : "Not found.");
                        db.saveIndexes();
                    }
                    case "7" -> {
                        System.out.print("Id to delete: ");
                        int id = Integer.parseInt(sc.nextLine().trim());
                        System.out.println(db.delete(id) ? "Deleted." : "Not found.");
                        db.saveIndexes();
                    }
                    case "8" -> {
                        System.out.print("How many records to load (0=all)? ");
                        long max = Long.parseLong(sc.nextLine().trim());
                        db.buildFromDataset(max);
                    }
                    case "9" -> {
                        new BenchmarkRunner(dataset, Paths.get("benchmark").toAbsolutePath()).runAll();
                    }
                    case "0" -> running = false;
                    default -> System.out.println("Invalid option.");
                }
            }
        }
    }

    private static void printTiming(long elapsedMs, String detail) {
        System.out.println("  >> Query time: " + elapsedMs + " ms (" + detail + ")");
    }

    @FunctionalInterface
    private interface IoSupplier<T> {
        T get() throws IOException;
    }

    private static <T> TimedResult<T> timed(IoSupplier<T> action) throws IOException {
        long start = System.nanoTime();
        T result = action.get();
        long ms = (System.nanoTime() - start) / 1_000_000;
        return new TimedResult<>(result, ms);
    }

    private record TimedResult<T>(T result, long elapsedMs) {
    }

    private static void printBooks(List<BookRecord> books) {
        if (books.isEmpty()) {
            System.out.println("  (no results)");
            return;
        }
        int limit = Math.min(books.size(), 20);
        for (int i = 0; i < limit; i++) {
            System.out.println("  " + books.get(i));
        }
        if (books.size() > limit) {
            System.out.println("  ... and " + (books.size() - limit) + " more");
        }
    }

    private static void printMenu() {
        System.out.println();
        System.out.println("=== Library Index System (BMI3241) ===");
        System.out.println("1 Search by title");
        System.out.println("2 Search by author");
        System.out.println("3 Search by genre");
        System.out.println("4 Get by id");
        System.out.println("5 Insert");
        System.out.println("6 Update");
        System.out.println("7 Delete");
        System.out.println("8 Rebuild from dataset");
        System.out.println("9 Run benchmark (10K/100K/1M)");
        System.out.println("0 Exit");
        System.out.print("Choice: ");
    }

    private static void printHelp() {
        System.out.println("Usage:");
        System.out.println("  java -cp out tr.edu.bmi.library.Main");
        System.out.println("  java -cp out tr.edu.bmi.library.Main build [maxRecords]");
        System.out.println("  java -cp out tr.edu.bmi.library.Main bench");
    }
}
