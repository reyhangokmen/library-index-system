package tr.edu.bmi.library.load;

import tr.edu.bmi.library.index.GenreSecondaryIndex;
import tr.edu.bmi.library.index.HashIndex;
import tr.edu.bmi.library.index.PrimaryIndex;
import tr.edu.bmi.library.model.BookRecord;
import tr.edu.bmi.library.parse.RecordParser;
import tr.edu.bmi.library.storage.DataFile;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * <b>Batch load pipeline</b> — one pass over {@code books_dataset.txt}:
 * parse → append {@code data.bin} → fill primary and secondary indexes.
 *
 * <h2>Per line</h2>
 * {@link tr.edu.bmi.library.parse.RecordParser#parseLine(String)} →
 * {@link tr.edu.bmi.library.storage.DataFile#append} →
 * {@link tr.edu.bmi.library.index.PrimaryIndex#put(int, long)} and
 * title/author hash + genre secondary {@code put}/{@code add} with canonical keys.
 *
 * <h2>Scale</h2>
 * {@code maxRecords} limits rows for 10K/100K/1M benchmarks.
 * Progress callback every 50_000 lines. Hash tables sized before the loop via
 * {@link tr.edu.bmi.library.index.HashIndex#build(int)}.
 *
 * <p>After load, {@link tr.edu.bmi.library.db.LibraryDatabase} saves index files;
 * restart does not re-parse txt.</p>
 *
 * @author Burak Maydan
 * @see docs/BURAK_STORAGE_MODULE.md
 */
public final class DatasetLoader {

    public interface Progress {
        void onProgress(long loaded, long totalHint);
    }

    private DatasetLoader() {
    }

    public static long loadFromText(
            Path txtPath,
            DataFile dataFile,
            PrimaryIndex primary,
            HashIndex titleIndex,
            HashIndex authorIndex,
            GenreSecondaryIndex genreIndex,
            long maxRecords,
            Progress progress
    ) throws IOException {
        dataFile.open(true);
        primary.clear();
        titleIndex.clear();
        authorIndex.clear();
        genreIndex.clear();

        titleIndex.build((int) Math.min(maxRecords, 1_200_000));
        authorIndex.build((int) Math.min(maxRecords / 2, 600_000));

        long count = 0;
        try (BufferedReader reader = Files.newBufferedReader(txtPath, StandardCharsets.UTF_8)) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (maxRecords > 0 && count >= maxRecords) {
                    break;
                }
                BookRecord rec = RecordParser.parseLine(line);
                long rrn = dataFile.append(rec);
                primary.put(rec.getId(), rrn);
                titleIndex.put(rec.canonicalTitle(), rec.getId());
                authorIndex.put(rec.canonicalAuthor(), rec.getId());
                genreIndex.add(rec.canonicalGenre(), rec.getId());
                count++;
                if (progress != null && count % 50_000 == 0) {
                    progress.onProgress(count, maxRecords > 0 ? maxRecords : -1);
                }
            }
        }
        return count;
    }
}
