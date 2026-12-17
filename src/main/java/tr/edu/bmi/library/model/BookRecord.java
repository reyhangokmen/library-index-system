package tr.edu.bmi.library.model;

import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

/**
 * <b>Fixed-length record</b> (256 bytes) — schema for {@code data.bin}.
 *
 * <h2>Byte layout (disk order)</h2>
 * <pre>
 *   id (4) | year (2) | deleted (1) | pad (1) | genre (32) | author (64) | title (152) = 256
 * </pre>
 * Title gets the remainder after fixed header and genre/author slots (152 bytes UTF-8, null-padded).
 *
 * <h2>Serialization</h2>
 * {@link #toBytes()} / {@link #fromBytes(byte[])} and {@link #readFrom} / {@link #writeTo}
 * for {@link java.io.RandomAccessFile}. Strings use {@link #truncate(String, int)} by UTF-8 byte length.
 *
 * <h2>Indexes</h2>
 * {@link tr.edu.bmi.library.load.DatasetLoader} uses {@link #canonicalTitle()},
 * {@link #canonicalAuthor()}, {@link #canonicalGenre()} as hash/secondary keys (trimmed).
 *
 * <p>Soft delete: {@code deleted=1} keeps the slot in {@code data.bin}; indexes drop the id elsewhere.</p>
 *
 * @author Burak Maydan
 * @see tr.edu.bmi.library.storage.DataFile
 */
public final class BookRecord {

    public static final int RECORD_SIZE = 256;
    public static final int MAX_TITLE = 152;
    public static final int MAX_AUTHOR = 64;
    public static final int MAX_GENRE = 32;

    private int id;
    private String title;
    private String author;
    private String genre;
    private short year;
    private boolean deleted;

    public BookRecord() {
    }

    public BookRecord(int id, String title, String author, String genre, int year) {
        this.id = id;
        this.title = title;
        this.author = author;
        this.genre = genre;
        this.year = (short) year;
        this.deleted = false;
    }

    public static BookRecord fromBytes(byte[] buf) {
        if (buf.length != RECORD_SIZE) {
            throw new IllegalArgumentException("Invalid buffer size: " + buf.length);
        }
        ByteBuffer bb = ByteBuffer.wrap(buf);
        BookRecord r = new BookRecord();
        r.id = bb.getInt();
        r.year = bb.getShort();
        r.deleted = bb.get() != 0;
        bb.get(); // padding
        r.genre = readFixed(bb, MAX_GENRE);
        r.author = readFixed(bb, MAX_AUTHOR);
        r.title = readFixed(bb, MAX_TITLE);
        return r;
    }

    public byte[] toBytes() {
        byte[] buf = new byte[RECORD_SIZE];
        ByteBuffer bb = ByteBuffer.wrap(buf);
        bb.putInt(id);
        bb.putShort(year);
        bb.put((byte) (deleted ? 1 : 0));
        bb.put((byte) 0);
        writeFixed(bb, genre, MAX_GENRE);
        writeFixed(bb, author, MAX_AUTHOR);
        writeFixed(bb, title, MAX_TITLE);
        return buf;
    }

    public void writeTo(RandomAccessFile raf, long position) throws IOException {
        raf.seek(position);
        raf.write(toBytes());
    }

    public static BookRecord readFrom(RandomAccessFile raf, long position) throws IOException {
        byte[] buf = new byte[RECORD_SIZE];
        raf.seek(position);
        int read = raf.read(buf);
        if (read != RECORD_SIZE) {
            throw new IOException("Unexpected read at " + position + ": " + read);
        }
        return fromBytes(buf);
    }

    private static String readFixed(ByteBuffer bb, int len) {
        byte[] raw = new byte[len];
        bb.get(raw);
        int end = len;
        while (end > 0 && raw[end - 1] == 0) {
            end--;
        }
        return new String(raw, 0, end, StandardCharsets.UTF_8).trim();
    }

    private static void writeFixed(ByteBuffer bb, String value, int len) {
        byte[] raw = new byte[len];
        if (value != null) {
            byte[] encoded = value.getBytes(StandardCharsets.UTF_8);
            System.arraycopy(encoded, 0, raw, 0, Math.min(encoded.length, len));
        }
        bb.put(raw);
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = truncate(title, MAX_TITLE);
    }

    public String getAuthor() {
        return author;
    }

    public void setAuthor(String author) {
        this.author = truncate(author, MAX_AUTHOR);
    }

    public String getGenre() {
        return genre;
    }

    public void setGenre(String genre) {
        this.genre = truncate(genre, MAX_GENRE);
    }

    public int getYear() {
        return year;
    }

    public void setYear(int year) {
        this.year = (short) year;
    }

    public boolean isDeleted() {
        return deleted;
    }

    public void setDeleted(boolean deleted) {
        this.deleted = deleted;
    }

    public static String truncate(String s, int maxBytes) {
        if (s == null) {
            return "";
        }
        byte[] b = s.getBytes(StandardCharsets.UTF_8);
        if (b.length <= maxBytes) {
            return s.trim();
        }
        return new String(b, 0, maxBytes, StandardCharsets.UTF_8).trim();
    }

    public String canonicalTitle() {
        return title == null ? "" : title.trim();
    }

    public String canonicalAuthor() {
        return author == null ? "" : author.trim();
    }

    public String canonicalGenre() {
        return genre == null ? "" : genre.trim();
    }

    @Override
    public String toString() {
        return "Book{id=" + id + ", title='" + title + "', author='" + author
                + "', genre='" + genre + "', year=" + year + ", deleted=" + deleted + "}";
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof BookRecord other)) {
            return false;
        }
        return id == other.id
                && year == other.year
                && deleted == other.deleted
                && ObjectsEquals(title, other.title)
                && ObjectsEquals(author, other.author)
                && ObjectsEquals(genre, other.genre);
    }

    private static boolean ObjectsEquals(String a, String b) {
        return a == null ? b == null : a.equals(b);
    }

    @Override
    public int hashCode() {
        return Arrays.hashCode(new Object[]{id, title, author, genre, year, deleted});
    }
}
