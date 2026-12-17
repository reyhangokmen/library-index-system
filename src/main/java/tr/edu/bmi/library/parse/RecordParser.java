package tr.edu.bmi.library.parse;

import tr.edu.bmi.library.model.BookRecord;

import java.util.Arrays;
import java.util.List;

/**
 * <b>Comma-safe line parser</b> for {@code books_dataset.txt}.
 *
 * <h2>Format</h2>
 * Logical fields: {@code id, title, author, genre, year} — but title may contain commas
 * (~25k lines). Simple {@code split(",")} breaks those rows.
 *
 * <h2>Algorithm (right-to-left)</h2>
 * <ol>
 *   <li>Last comma → year</li>
 *   <li>{@link #matchGenre} on suffix — {@link #KNOWN_GENRES} longest-first
 *       (e.g. "Science Fiction" before "Fiction")</li>
 *   <li>Comma before genre → author</li>
 *   <li>First comma in remainder → id | rest → title</li>
 * </ol>
 *
 * @author Burak Maydan
 * @see tr.edu.bmi.library.load.DatasetLoader
 */
public final class RecordParser {

    /** Longest names first so "Science Fiction" wins over "Fiction". */
    private static final List<String> KNOWN_GENRES = Arrays.asList(
            "Historical Fiction", "Science Fiction", "Non-Fiction", "Children's",
            "Adventure", "Biography", "Classics", "Fantasy", "Fiction", "Horror",
            "Mystery", "Poetry", "Romance", "Thriller", "Drama"
    );

    private RecordParser() {
    }

    public static BookRecord parseLine(String line) {
        String trimmed = line.trim();
        if (trimmed.isEmpty()) {
            throw new IllegalArgumentException("Empty line");
        }

        int lastComma = trimmed.lastIndexOf(',');
        if (lastComma < 0) {
            throw new IllegalArgumentException("Invalid line: " + trimmed);
        }
        int year = Integer.parseInt(trimmed.substring(lastComma + 1).trim());
        trimmed = trimmed.substring(0, lastComma).trim();

        String genre = matchGenre(trimmed);
        if (genre == null) {
            throw new IllegalArgumentException("Unknown genre in: " + line);
        }
        int genreStart = trimmed.lastIndexOf(", " + genre);
        if (genreStart < 0) {
            genreStart = trimmed.lastIndexOf(',' + genre);
        }
        if (genreStart < 0) {
            throw new IllegalArgumentException("Cannot locate genre in: " + line);
        }
        trimmed = trimmed.substring(0, genreStart).trim();

        int lastComma2 = trimmed.lastIndexOf(',');
        if (lastComma2 < 0) {
            throw new IllegalArgumentException("Cannot locate author in: " + line);
        }
        String author = trimmed.substring(lastComma2 + 1).trim();
        trimmed = trimmed.substring(0, lastComma2).trim();

        int firstComma = trimmed.indexOf(',');
        if (firstComma < 0) {
            throw new IllegalArgumentException("Cannot locate id/title in: " + line);
        }
        int id = Integer.parseInt(trimmed.substring(0, firstComma).trim());
        String title = trimmed.substring(firstComma + 1).trim();

        return new BookRecord(id, title, author, genre, year);
    }

    private static String matchGenre(String prefix) {
        for (String g : KNOWN_GENRES) {
            if (!prefix.endsWith(g)) {
                continue;
            }
            if (prefix.length() == g.length()) {
                return g;
            }
            int start = prefix.length() - g.length();
            if (start >= 2 && prefix.substring(start - 2, start).equals(", ")) {
                return g;
            }
        }
        return null;
    }
}
