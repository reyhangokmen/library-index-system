package tr.edu.bmi.library.storage;

import tr.edu.bmi.library.model.BookRecord;

import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * <b>Primary data file</b> — {@code data/data.bin}, fixed {@link tr.edu.bmi.library.model.BookRecord}
 * records only (no indexes in this class).
 *
 * <h2>Addressing</h2>
 * Relative Record Number (RRN) {@code r} → byte offset {@code r × 256} via {@link #positionOfRrn(long)}.
 * {@link #append} assigns the next RRN ({@code recordCount} before increment).
 *
 * <h2>Operations</h2>
 * <ul>
 *   <li>{@link #readAtRrn(long)} — random read for search/CRUD after index lookup</li>
 *   <li>{@link #writeAtRrn(long, BookRecord)} — in-place update (same size)</li>
 *   <li>{@link #markDeleted(long)} — soft delete flag on disk</li>
 * </ul>
 *
 * <p>1M records ≈ 256 MB file size. Opened with {@link java.io.RandomAccessFile} "rw".</p>
 *
 * @author Burak Maydan
 * @see tr.edu.bmi.library.load.DatasetLoader builds this file from txt
 */
public final class DataFile implements AutoCloseable {

    private final Path path;
    private RandomAccessFile raf;
    private long recordCount;

    public DataFile(Path path) {
        this.path = path;
    }

    public void open(boolean create) throws IOException {
        if (create) {
            Files.createDirectories(path.getParent());
        }
        raf = new RandomAccessFile(path.toFile(), "rw");
        recordCount = raf.length() / BookRecord.RECORD_SIZE;
    }

    public Path getPath() {
        return path;
    }

    public long getRecordCount() {
        return recordCount;
    }

    public long positionOfRrn(long rrn) {
        return rrn * BookRecord.RECORD_SIZE;
    }

    public BookRecord readAtRrn(long rrn) throws IOException {
        return BookRecord.readFrom(raf, positionOfRrn(rrn));
    }

    public long append(BookRecord record) throws IOException {
        long rrn = recordCount;
        record.writeTo(raf, positionOfRrn(rrn));
        recordCount++;
        return rrn;
    }

    public void writeAtRrn(long rrn, BookRecord record) throws IOException {
        record.writeTo(raf, positionOfRrn(rrn));
    }

    public void markDeleted(long rrn) throws IOException {
        BookRecord rec = readAtRrn(rrn);
        rec.setDeleted(true);
        writeAtRrn(rrn, rec);
    }

    public boolean exists() {
        return Files.isRegularFile(path);
    }

    public long fileSizeBytes() {
        File f = path.toFile();
        return f.exists() ? f.length() : 0;
    }

    @Override
    public void close() throws IOException {
        if (raf != null) {
            raf.close();
            raf = null;
        }
    }
}
