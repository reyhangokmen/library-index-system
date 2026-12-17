/**
 * Index layer for the library system (BMI3241 — Reyhan Gökmen,.
 *
 * <h2>On-disk files (under {@code data/} or benchmark scale folders)</h2>
 * <ul>
 *   <li>{@code primary.idx} — {@link PrimaryIndex}: primary key {@code id} → RRN</li>
 *   <li>{@code title.hash} — {@link HashIndex} named "title": book title → sorted list of ids</li>
 *   <li>{@code author.hash} — {@link HashIndex} named "author": author name → sorted list of ids</li>
 *   <li>{@code genre.idx} — {@link GenreSecondaryIndex}: genre → sorted list of ids</li>
 * </ul>
 *
 * <h2>Query pattern (secondary search)</h2>
 * Secondary index returns <b>primary keys (ids)</b> only — never byte offsets.
 * Each id is resolved via {@link PrimaryIndex#getRrn(int)} then
 * {@link tr.edu.bmi.library.storage.DataFile} at offset {@code RRN × 256}.
 *
 * <h2>Classes</h2>
 * <ul>
 *   <li>{@link HashFn} — hash slot + prime table size (Week 12 slides)</li>
 *   <li>{@link HashIndex} — hash + separate chaining for title/author</li>
 *   <li>{@link PrimaryIndex} — sorted id→RRN, binary search (Week 9)</li>
 *   <li>{@link GenreSecondaryIndex} — sorted TreeMap for 15 genres (Week 9 secondary)</li>
 * </ul>
 *
 * <p>Wired by {@link tr.edu.bmi.library.db.LibraryDatabase}.</p>
 *
 * @see docs/REYHAN_INDEX_MODULE.md detailed Turkish module guide
 */
package tr.edu.bmi.library.index;
