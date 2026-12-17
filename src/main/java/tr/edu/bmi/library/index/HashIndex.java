package tr.edu.bmi.library.index;

import java.io.*;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * <b>Secondary hash index</b> — maps a string key (title or author) to a sorted list of
 * book <em>ids</em> (primary keys). Never stores RRN or file offsets (Week 9 rule).
 *
 * <h2>Instances and disk files</h2>
 * <ul>
 *   <li>{@code new HashIndex("title")} → {@code data/title.hash}</li>
 *   <li>{@code new HashIndex("author")} → {@code data/author.hash}</li>
 * </ul>
 *
 * <h2>In-memory layout</h2>
 * {@code buckets[0..tableSize-1]} — each slot is a chain ({@code List<Entry>}) of:
 * key (trimmed string), sorted id list, optional tombstone when last id removed.
 * Slot = {@link HashFn#hash(String, int)}. Collisions share the same bucket list.
 *
 * <h2>On-disk file format ({@code *.hash})</h2>
 * <pre>
 *   MAGIC (0x48494458) | VERSION | name (UTF) | tableSize | entryCount |
 *   per entry: key (UTF) | idCount | idCount × id (int)
 * </pre>
 *
 * <h2>Typical query flow</h2>
 * {@code get("Dracula")} → id list → {@link PrimaryIndex#getRrn(int)} → read {@code data.bin}.
 *
 * <p>Course: Week 12 — hashing with separate chaining.</p>
 *
 * @author Reyhan Gökmen
 * @see HashFn slot computation
 * @see GenreSecondaryIndex non-hash secondary for genre
 */
public final class HashIndex {

    private static final int MAGIC = 0x48494458;
    private static final int VERSION = 1;

    private final String name;
    private int tableSize;
    private List<Entry>[] buckets;

    public HashIndex(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

    @SuppressWarnings("unchecked")
    public void build(int expectedDistinctKeys) {
        tableSize = HashFn.nextPrime(Math.max(1024, (int) (expectedDistinctKeys * 1.35)));
        buckets = new List[tableSize];
    }

    public void clear() {
        if (buckets == null) {
            build(1024);
        }
        for (int i = 0; i < tableSize; i++) {
            buckets[i] = null;
        }
    }

    public void put(String key, int bookId) {
        ensure();
        String k = norm(key);
        int slot = HashFn.hash(k, tableSize);
        List<Entry> chain = buckets[slot];
        if (chain == null) {
            chain = new ArrayList<>();
            buckets[slot] = chain;
        }
        for (Entry e : chain) {
            if (e.key.equals(k)) {
                if (!e.ids.contains(bookId)) {
                    e.ids.add(bookId);
                    e.ids.sort(Integer::compareTo);
                }
                e.tombstone = false;
                return;
            }
        }
        Entry e = new Entry(k);
        e.ids.add(bookId);
        chain.add(e);
    }

    public List<Integer> get(String key) {
        ensure();
        String k = norm(key);
        int slot = HashFn.hash(k, tableSize);
        List<Entry> chain = buckets[slot];
        if (chain == null) {
            return List.of();
        }
        for (Entry e : chain) {
            if (e.key.equals(k) && !e.tombstone) {
                return List.copyOf(e.ids);
            }
        }
        return List.of();
    }

    public void removeId(String key, int bookId) {
        ensure();
        String k = norm(key);
        int slot = HashFn.hash(k, tableSize);
        List<Entry> chain = buckets[slot];
        if (chain == null) {
            return;
        }
        for (Entry e : chain) {
            if (e.key.equals(k)) {
                e.ids.remove((Integer) bookId);
                if (e.ids.isEmpty()) {
                    e.tombstone = true;
                }
                return;
            }
        }
    }

    public void save(File file) throws IOException {
        try (DataOutputStream out = new DataOutputStream(
                new BufferedOutputStream(new FileOutputStream(file), 1 << 20))) {
            out.writeInt(MAGIC);
            out.writeInt(VERSION);
            out.writeUTF(name);
            out.writeInt(tableSize);
            int count = 0;
            for (List<Entry> chain : buckets) {
                if (chain == null) {
                    continue;
                }
                for (Entry e : chain) {
                    if (!e.tombstone && !e.ids.isEmpty()) {
                        count++;
                    }
                }
            }
            out.writeInt(count);
            for (List<Entry> chain : buckets) {
                if (chain == null) {
                    continue;
                }
                for (Entry e : chain) {
                    if (e.tombstone || e.ids.isEmpty()) {
                        continue;
                    }
                    out.writeUTF(e.key);
                    out.writeInt(e.ids.size());
                    for (int id : e.ids) {
                        out.writeInt(id);
                    }
                }
            }
        }
    }

    public void load(File file) throws IOException {
        try (DataInputStream in = new DataInputStream(
                new BufferedInputStream(new FileInputStream(file), 1 << 20))) {
            if (in.readInt() != MAGIC) {
                throw new IOException("Bad hash index: " + file);
            }
            if (in.readInt() != VERSION) {
                throw new IOException("Bad version: " + file);
            }
            in.readUTF();
            build(in.readInt());
            int count = in.readInt();
            for (int i = 0; i < count; i++) {
                String key = in.readUTF();
                int n = in.readInt();
                for (int j = 0; j < n; j++) {
                    put(key, in.readInt());
                }
            }
        }
    }

    public int getTableSize() {
        return tableSize;
    }

    public int getEntryCount() {
        if (buckets == null) {
            return 0;
        }
        int c = 0;
        for (List<Entry> chain : buckets) {
            if (chain == null) {
                continue;
            }
            for (Entry e : chain) {
                if (!e.tombstone && !e.ids.isEmpty()) {
                    c++;
                }
            }
        }
        return c;
    }

    private void ensure() {
        if (buckets == null) {
            build(1024);
        }
    }

    private static String norm(String key) {
        return key == null ? "" : key.trim();
    }

    private static final class Entry {
        final String key;
        final List<Integer> ids = new ArrayList<>();
        boolean tombstone;

        Entry(String key) {
            this.key = key;
        }
    }
}
