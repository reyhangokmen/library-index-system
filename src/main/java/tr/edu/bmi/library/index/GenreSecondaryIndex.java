package tr.edu.bmi.library.index;

import java.io.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * <b>Secondary sorted index</b> for genre (category) — {@code genre} → sorted list of book ids.
 * Same secondary rule as {@link HashIndex}: values are primary keys only, not RRNs.
 *
 * <h2>Why TreeMap instead of hash?</h2>
 * Dataset has ~15 fixed genre strings; few keys, very long id lists per genre.
 * {@link java.util.TreeMap} gives sorted keys and O(log G) lookup with tiny G.
 *
 * <h2>On-disk file: {@code genre.idx}</h2>
 * <pre>
 *   MAGIC (0x47454E52) | VERSION (1) | keyCount |
 *   per key: genre (UTF) | idCount | idCount × id (int)
 * </pre>
 *
 * <h2>Typical query flow</h2>
 * {@code get("Fantasy")} → large id list → for each id {@link PrimaryIndex#getRrn(int)}
 * → {@code data.bin}. Often slowest search at 1M because lists are longest.
 *
 * <p>Course: Week 9 — secondary index (non-clustered, duplicate keys allowed).</p>
 *
 * @author Reyhan Gökmen
 * @see HashIndex used for title and author at larger key cardinality
 */
public final class GenreSecondaryIndex {

    private static final int MAGIC = 0x47454E52; // GENR
    private static final int VERSION = 1;

    private final TreeMap<String, List<Integer>> map = new TreeMap<>();

    public void clear() {
        map.clear();
    }

    public void add(String genre, int bookId) {
        String g = norm(genre);
        List<Integer> ids = map.computeIfAbsent(g, k -> new ArrayList<>());
        if (!ids.contains(bookId)) {
            ids.add(bookId);
            ids.sort(Integer::compareTo);
        }
    }

    public List<Integer> get(String genre) {
        List<Integer> ids = map.get(norm(genre));
        return ids == null ? List.of() : List.copyOf(ids);
    }

    public void removeId(String genre, int bookId) {
        List<Integer> ids = map.get(norm(genre));
        if (ids != null) {
            ids.remove((Integer) bookId);
            if (ids.isEmpty()) {
                map.remove(norm(genre));
            }
        }
    }

    public void save(File file) throws IOException {
        try (DataOutputStream out = new DataOutputStream(new BufferedOutputStream(new FileOutputStream(file)))) {
            out.writeInt(MAGIC);
            out.writeInt(VERSION);
            out.writeInt(map.size());
            for (Map.Entry<String, List<Integer>> e : map.entrySet()) {
                out.writeUTF(e.getKey());
                out.writeInt(e.getValue().size());
                for (int id : e.getValue()) {
                    out.writeInt(id);
                }
            }
        }
    }

    public void load(File file) throws IOException {
        clear();
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(new FileInputStream(file)))) {
            if (in.readInt() != MAGIC) {
                throw new IOException("Bad genre index");
            }
            if (in.readInt() != VERSION) {
                throw new IOException("Bad version");
            }
            int n = in.readInt();
            for (int i = 0; i < n; i++) {
                String key = in.readUTF();
                int cnt = in.readInt();
                for (int j = 0; j < cnt; j++) {
                    add(key, in.readInt());
                }
            }
        }
    }

    public int keyCount() {
        return map.size();
    }

    private static String norm(String g) {
        return g == null ? "" : g.trim();
    }
}
