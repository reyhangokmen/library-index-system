/**
 * In-memory and on-disk record model for the library system (BMI3241 — Burak Maydan,.
 *
 * <p>{@link BookRecord} defines the fixed 256-byte layout written to {@code data.bin} by
 * {@link tr.edu.bmi.library.storage.DataFile}. Field sizes: id(4)+year(2)+flags(2)+genre(32)
 * +author(64)+title(152).</p>
 *
 * @see tr.edu.bmi.library.storage.DataFile RRN-based access
 * @see docs/BURAK_STORAGE_MODULE.md
 */
package tr.edu.bmi.library.model;
