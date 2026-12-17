/**
 * Text dataset parsing (BMI3241 — Burak Maydan,.
 *
 * <p>{@link RecordParser} converts each line of {@code books_dataset.txt} to a
 * {@link tr.edu.bmi.library.model.BookRecord}, handling commas inside titles via
 * right-to-left field extraction and 15 known genre strings (longest match first).</p>
 *
 * @see tr.edu.bmi.library.load.DatasetLoader bulk load orchestration
 * @see docs/BURAK_STORAGE_MODULE.md
 */
package tr.edu.bmi.library.parse;
