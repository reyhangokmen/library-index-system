/**
 * One-pass dataset load into data file and indexes (BMI3241 — Burak Maydan,.
 *
 * <p>{@link DatasetLoader#loadFromText} reads {@code books_dataset.txt}, parses with
 * {@link tr.edu.bmi.library.parse.RecordParser}, appends to
 * {@link tr.edu.bmi.library.storage.DataFile}, and populates
 * {@link tr.edu.bmi.library.index.PrimaryIndex} and secondary indexes.</p>
 *
 * @see docs/BURAK_STORAGE_MODULE.md
 */
package tr.edu.bmi.library.load;
