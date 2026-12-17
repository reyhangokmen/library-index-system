package tr.edu.bmi.library.db;

import tr.edu.bmi.library.index.GenreSecondaryIndex;
import tr.edu.bmi.library.index.HashIndex;
import tr.edu.bmi.library.index.PrimaryIndex;
import tr.edu.bmi.library.load.DatasetLoader;
import tr.edu.bmi.library.model.BookRecord;
import tr.edu.bmi.library.storage.DataFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Core library data manager: data file + primary + secondary indexes (Week 9 pattern).
 */
public final class LibraryDatabase implements AutoCloseable {

    private final Path dataDir;
    private final Path txtPath;
    private final DataFile dataFile;
    private final PrimaryIndex primaryIndex = new PrimaryIndex();
    private final HashIndex titleIndex = new HashIndex("title");
    private final HashIndex authorIndex = new HashIndex("author");
    private final GenreSecondaryIndex genreIndex = new GenreSecondaryIndex();
    private boolean open;

    public LibraryDatabase(Path dataDir, Path datasetTxt) {
        this.dataDir = dataDir;
        this.txtPath = datasetTxt;
        this.dataFile = new DataFile(dataDir.resolve("data.bin"));
    }

    public void open() throws IOException {
        Files.createDirectories(dataDir);
        dataFile.open(true);
        open = true;
    }

    public boolean isBuilt() {
        return Files.isRegularFile(dataDir.resolve("data.bin"))
                && Files.isRegularFile(dataDir.resolve("primary.idx"));
    }

    public long buildFromDataset(long maxRecords) throws IOException {
        if (!open) {
            open();
        }
        Path bin = dataDir.resolve("data.bin");
        if (Files.exists(bin)) {
            dataFile.close();
            Files.delete(bin);
            dataFile.open(true);
        }
        System.out.println("Building from dataset (maxRecords=" + (maxRecords <= 0 ? "ALL" : maxRecords) + ")...");
        long start = System.nanoTime();
        long n = DatasetLoader.loadFromText(
                txtPath,
                dataFile,
                primaryIndex,
                titleIndex,
                authorIndex,
                genreIndex,
                maxRecords,
                (loaded, hint) -> System.out.println("  loaded " + loaded + " records...")
        );
        System.out.println("Saving indexes to disk...");
        long tSave = System.nanoTime();
        saveIndexes();
        long saveMs = (System.nanoTime() - tSave) / 1_000_000;
        long ms = (System.nanoTime() - start) / 1_000_000;
        System.out.println("Build complete: " + n + " records in " + ms + " ms (save indexes: " + saveMs + " ms)");
        return n;
    }

    public void loadIndexes() throws IOException {
        Path p = dataDir.resolve("primary.idx");
        if (!Files.isRegularFile(p)) {
            return;
        }
        primaryIndex.load(p.toFile());
        titleIndex.load(dataDir.resolve("title.hash").toFile());
        authorIndex.load(dataDir.resolve("author.hash").toFile());
        genreIndex.load(dataDir.resolve("genre.idx").toFile());
    }

    public void saveIndexes() throws IOException {
        primaryIndex.save(dataDir.resolve("primary.idx").toFile());
        titleIndex.save(dataDir.resolve("title.hash").toFile());
        authorIndex.save(dataDir.resolve("author.hash").toFile());
        genreIndex.save(dataDir.resolve("genre.idx").toFile());
    }

    public List<BookRecord> searchByTitle(String title) throws IOException {
        return resolveIds(titleIndex.get(title));
    }

    public List<BookRecord> searchByAuthor(String author) throws IOException {
        return resolveIds(authorIndex.get(author));
    }

    public List<BookRecord> searchByGenre(String genre) throws IOException {
        return resolveIds(genreIndex.get(genre));
    }

    public BookRecord getById(int id) throws IOException {
        Long rrn = primaryIndex.getRrn(id);
        if (rrn == null) {
            return null;
        }
        BookRecord rec = dataFile.readAtRrn(rrn);
        return rec.isDeleted() ? null : rec;
    }

    public BookRecord insert(BookRecord rec) throws IOException {
        int newId = primaryIndex.maxId() + 1;
        rec.setId(newId);
        long rrn = dataFile.append(rec);
        primaryIndex.put(newId, rrn);
        titleIndex.put(rec.canonicalTitle(), newId);
        authorIndex.put(rec.canonicalAuthor(), newId);
        genreIndex.add(rec.canonicalGenre(), newId);
        return rec;
    }

    public boolean update(int id, String title, String author, String genre, int year) throws IOException {
        BookRecord old = getById(id);
        if (old == null) {
            return false;
        }
        Long rrn = primaryIndex.getRrn(id);
        if (rrn == null) {
            return false;
        }

        if (!old.canonicalTitle().equals(title.trim())) {
            titleIndex.removeId(old.canonicalTitle(), id);
            titleIndex.put(title.trim(), id);
        }
        if (!old.canonicalAuthor().equals(author.trim())) {
            authorIndex.removeId(old.canonicalAuthor(), id);
            authorIndex.put(author.trim(), id);
        }
        if (!old.canonicalGenre().equals(genre.trim())) {
            genreIndex.removeId(old.canonicalGenre(), id);
            genreIndex.add(genre.trim(), id);
        }

        BookRecord updated = new BookRecord(id, title, author, genre, year);
        dataFile.writeAtRrn(rrn, updated);
        return true;
    }

    public boolean delete(int id) throws IOException {
        BookRecord old = getById(id);
        if (old == null) {
            return false;
        }
        Long rrn = primaryIndex.getRrn(id);
        dataFile.markDeleted(rrn);
        titleIndex.removeId(old.canonicalTitle(), id);
        authorIndex.removeId(old.canonicalAuthor(), id);
        genreIndex.removeId(old.canonicalGenre(), id);
        return true;
    }

    private List<BookRecord> resolveIds(List<Integer> ids) throws IOException {
        List<BookRecord> out = new ArrayList<>();
        for (int id : ids) {
            BookRecord r = getById(id);
            if (r != null) {
                out.add(r);
            }
        }
        return out;
    }

    public long getRecordCount() {
        return dataFile.getRecordCount();
    }

    public Path getDataDir() {
        return dataDir;
    }

    public PrimaryIndex getPrimaryIndex() {
        return primaryIndex;
    }

    public HashIndex getTitleIndex() {
        return titleIndex;
    }

    public HashIndex getAuthorIndex() {
        return authorIndex;
    }

    public GenreSecondaryIndex getGenreIndex() {
        return genreIndex;
    }

    @Override
    public void close() throws IOException {
        if (open) {
            saveIndexes();
            dataFile.close();
            open = false;
        }
    }
}
