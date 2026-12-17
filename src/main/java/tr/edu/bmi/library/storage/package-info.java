/**
 * Primary data file layer (BMI3241 — Burak Maydan,.
 *
 * <p>{@link DataFile} manages {@code data/data.bin}: fixed records, RRN → offset
 * {@code RRN × 256}, append/update/soft-delete via {@link tr.edu.bmi.library.model.BookRecord}.</p>
 *
 * <p>Indexes live in separate files ({@code primary.idx}, {@code *.hash}, {@code genre.idx});
 * this package does not implement search — only physical record I/O.</p>
 *
 * @see docs/BURAK_STORAGE_MODULE.md
 */
package tr.edu.bmi.library.storage;
