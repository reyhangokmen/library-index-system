package tr.edu.bmi.library.index;

import java.io.*;
import java.util.Arrays;

/**
 * <b>Primary (dense) index</b> — maps the primary key {@code id} to a Relative Record Number (RRN)
 * in {@code data.bin}. Required after every secondary-index lookup.
 *
 * <h2>In-memory layout</h2>
 * Two parallel sorted arrays: {@code ids[i]} ↔ {@code rrns[i]}. Lookup via
 * {@link java.util.Arrays#binarySearch(int[], int)} — O(log N).
 *
 * <h2>On-disk file: {@code primary.idx}</h2>
 * <pre>
 *   MAGIC (0x5052494D) | VERSION (1) | count |
 *   repeat count times: id (int) | rrn (long) | trailing pad byte
 * </pre>
 * Loaded/saved by {@link tr.edu.bmi.library.db.LibraryDatabase}.
 *
 * <h2>Performance note</h2>
 * During dataset load, ids arrive as 1,2,3,… so {@link #put(int, long)} uses O(1) append.
 * Random inserts use binary search + array insert — O(N) shift.
 *
 * <p>Course: Week 9 — primary index on ordering key. Does <em>not</em> store title/author/genre.</p>
 *
 * @author Reyhan Gökmen
 * @see HashIndex secondary indexes that return id lists
 */
public final class PrimaryIndex {

    private static final int MAGIC = 0x5052494D;
    private static final int VERSION = 1;

    private int[] ids = new int[0];
    private long[] rrns = new long[0];
    private boolean dirty;

    public void clear() {
        ids = new int[0];
        rrns = new long[0];
        dirty = true;
    }

    public void put(int id, long rrn) {
        if (ids.length > 0 && id > ids[ids.length - 1]) {
            append(id, rrn);
            dirty = true;
            return;
        }
        if (ids.length > 0 && id == ids[ids.length - 1]) {
            rrns[ids.length - 1] = rrn;
            dirty = true;
            return;
        }
        int pos = Arrays.binarySearch(ids, id);
        if (pos >= 0) {
            rrns[pos] = rrn;
        } else {
            int ins = -(pos + 1);
            ids = insertInt(ids, ins, id);
            rrns = insertLong(rrns, ins, rrn);
        }
        dirty = true;
    }

    private void append(int id, long rrn) {
        int n = ids.length;
        ids = Arrays.copyOf(ids, n + 1);
        rrns = Arrays.copyOf(rrns, n + 1);
        ids[n] = id;
        rrns[n] = rrn;
    }

    public Long getRrn(int id) {
        int pos = Arrays.binarySearch(ids, id);
        return pos >= 0 ? rrns[pos] : null;
    }

    public void remove(int id) {
        int pos = Arrays.binarySearch(ids, id);
        if (pos < 0) {
            return;
        }
        ids = removeInt(ids, pos);
        rrns = removeLong(rrns, pos);
        dirty = true;
    }

    public int size() {
        return ids.length;
    }

    public int maxId() {
        return ids.length == 0 ? 0 : ids[ids.length - 1];
    }

    public void save(File file) throws IOException {
        try (DataOutputStream out = new DataOutputStream(
                new BufferedOutputStream(new FileOutputStream(file), 1 << 20))) {
            out.writeInt(MAGIC);
            out.writeInt(VERSION);
            out.writeInt(ids.length);
            for (int i = 0; i < ids.length; i++) {
                out.writeInt(ids[i]);
                out.writeLong(rrns[i]);
            }
            out.writeByte(0);
        }
        dirty = false;
    }

    public void load(File file) throws IOException {
        try (DataInputStream in = new DataInputStream(
                new BufferedInputStream(new FileInputStream(file), 1 << 20))) {
            if (in.readInt() != MAGIC) {
                throw new IOException("Bad primary index: " + file);
            }
            if (in.readInt() != VERSION) {
                throw new IOException("Bad version");
            }
            int n = in.readInt();
            ids = new int[n];
            rrns = new long[n];
            for (int i = 0; i < n; i++) {
                ids[i] = in.readInt();
                rrns[i] = in.readLong();
            }
            in.readByte();
        }
        dirty = false;
    }

    public boolean isDirty() {
        return dirty;
    }

    private static int[] insertInt(int[] arr, int pos, int val) {
        int[] n = new int[arr.length + 1];
        System.arraycopy(arr, 0, n, 0, pos);
        n[pos] = val;
        System.arraycopy(arr, pos, n, pos + 1, arr.length - pos);
        return n;
    }

    private static long[] insertLong(long[] arr, int pos, long val) {
        long[] n = new long[arr.length + 1];
        System.arraycopy(arr, 0, n, 0, pos);
        n[pos] = val;
        System.arraycopy(arr, pos, n, pos + 1, arr.length - pos);
        return n;
    }

    private static int[] removeInt(int[] arr, int pos) {
        int[] n = new int[arr.length - 1];
        System.arraycopy(arr, 0, n, 0, pos);
        System.arraycopy(arr, pos + 1, n, pos, arr.length - pos - 1);
        return n;
    }

    private static long[] removeLong(long[] arr, int pos) {
        long[] n = new long[arr.length - 1];
        System.arraycopy(arr, 0, n, 0, pos);
        System.arraycopy(arr, pos + 1, n, pos, arr.length - pos - 1);
        return n;
    }
}
