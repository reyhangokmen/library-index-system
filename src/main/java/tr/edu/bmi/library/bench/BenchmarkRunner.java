package tr.edu.bmi.library.bench;

import tr.edu.bmi.library.db.LibraryDatabase;
import tr.edu.bmi.library.model.BookRecord;

import java.io.IOException;
import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

/**
 * Measures time and memory at 10K, 100K, 1M scales (assignment requirement).
 */
public final class BenchmarkRunner {

    private final Path datasetTxt;
    private final Path benchRoot;

    public BenchmarkRunner(Path datasetTxt, Path benchRoot) {
        this.datasetTxt = datasetTxt;
        this.benchRoot = benchRoot;
    }

    public void runAll() throws IOException {
        Files.createDirectories(benchRoot);
        Path report = benchRoot.resolve("benchmark_results.csv");
        try (PrintWriter pw = new PrintWriter(Files.newBufferedWriter(report))) {
            pw.println("scale,operation,ms,memory_bytes,notes");
            for (long scale : new long[]{10_000, 100_000, 1_000_000}) {
                runScale(scale, pw);
            }
        }
        System.out.println("Benchmark report: " + report.toAbsolutePath());
    }

    private void runScale(long scale, PrintWriter pw) throws IOException {
        Path dir = benchRoot.resolve("scale_" + scale);
        if (Files.exists(dir)) {
            deleteRecursive(dir);
        }
        Files.createDirectories(dir);

        Runtime rt = Runtime.getRuntime();
        long t0 = System.nanoTime();
        try (LibraryDatabase db = new LibraryDatabase(dir, datasetTxt)) {
            db.open();
            db.buildFromDataset(scale);
            long buildMs = (System.nanoTime() - t0) / 1_000_000;
            long memAfterBuild = rt.totalMemory() - rt.freeMemory();
            pw.printf(Locale.US, "%d,build,%d,%d,%s%n", scale, buildMs, memAfterBuild, "load+index+save");

            // Indexes already in memory after build — no reload (1M reload would take minutes).
            String sampleAuthor = "Arthur Conan Doyle";
            String sampleTitle = "Dracula";
            String sampleGenre = "Fantasy";
            String missAuthor = "___NO_SUCH_AUTHOR___";

            pw.printf(Locale.US, "%d,%s,%d,%d,%s%n", scale, "search_author_hit",
                    timeMs(() -> db.searchByAuthor(sampleAuthor)), mem(), sampleAuthor);
            pw.printf(Locale.US, "%d,%s,%d,%d,%s%n", scale, "search_title_hit",
                    timeMs(() -> db.searchByTitle(sampleTitle)), mem(), sampleTitle);
            pw.printf(Locale.US, "%d,%s,%d,%d,%s%n", scale, "search_genre_hit",
                    timeMs(() -> db.searchByGenre(sampleGenre)), mem(), sampleGenre);
            pw.printf(Locale.US, "%d,%s,%d,%d,%s%n", scale, "search_author_miss",
                    timeMs(() -> db.searchByAuthor(missAuthor)), mem(), "empty");

            int probeId = (int) Math.min(scale / 2, 500_000);
            pw.printf(Locale.US, "%d,%s,%d,%d,%s%n", scale, "read_by_id",
                    timeMs(() -> db.getById(probeId)), mem(), "id=" + probeId);

            BookRecord ins = new BookRecord(0, "Bench Insert Book", "Bench Author", "Fiction", 2024);
            pw.printf(Locale.US, "%d,%s,%d,%d,%s%n", scale, "insert",
                    timeMs(() -> db.insert(ins)), mem(), "new record");

            pw.printf(Locale.US, "%d,%s,%d,%d,%s%n", scale, "update",
                    timeMs(() -> db.update(ins.getId(), "Bench Updated", "Bench Author", "Drama", 2025)),
                    mem(), "id=" + ins.getId());

            pw.printf(Locale.US, "%d,%s,%d,%d,%s%n", scale, "delete",
                    timeMs(() -> db.delete(ins.getId())), mem(), "id=" + ins.getId());

            System.out.println("Scale " + scale + " done. Records=" + db.getRecordCount());
        }
        System.out.flush();
    }

    private long timeMs(IoRunnable action) throws IOException {
        long s = System.nanoTime();
        action.run();
        return (System.nanoTime() - s) / 1_000_000;
    }

    private long mem() {
        Runtime rt = Runtime.getRuntime();
        rt.gc();
        return rt.totalMemory() - rt.freeMemory();
    }

    private static void deleteRecursive(Path path) throws IOException {
        if (Files.isDirectory(path)) {
            try (var stream = Files.list(path)) {
                for (Path p : stream.toList()) {
                    deleteRecursive(p);
                }
            }
        }
        Files.deleteIfExists(path);
    }

    @FunctionalInterface
    private interface IoRunnable {
        void run() throws IOException;
    }
}
