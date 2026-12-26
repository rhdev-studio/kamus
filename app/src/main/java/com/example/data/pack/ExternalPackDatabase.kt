package com.example.data.pack

import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import com.example.data.db.EntryDetailEntity
import com.example.data.db.EntryIndexEntity
import com.example.data.db.InflectionMapEntity
import java.io.File

data class PackMeta(
    val packVersion: String,
    val schemaVersion: Int,
    val entryCount: Int,
    val inflectionCount: Int,
    val sourceSummary: String,
    val sizeBytes: Long,
)

data class ExternalEntryDetailRow(
    val entity: EntryDetailEntity,
    val registerTags: List<String>,
)

/**
 * Read-only wrapper around an imported or downloaded SQLite dictionary pack (`dict_full.db`).
 * Opens directly with SQLiteDatabase.OPEN_READONLY so packs built by the offline Python ETL
 * work immediately without brittle Room schema-hash validation.
 */
class ExternalPackDatabase private constructor(
    val file: File,
    private val db: SQLiteDatabase,
    private val hasRegisterTagsColumn: Boolean,
    private val hasFtsTable: Boolean,
) {
    fun countEntries(): Int = scalarInt("SELECT COUNT(*) FROM entries_index")

    fun countInflections(): Int = scalarInt("SELECT COUNT(*) FROM inflection_map")

    fun readMeta(): PackMeta {
        val metaMap = HashMap<String, String>()
        runCatching {
            db.rawQuery("SELECT key, value FROM pack_meta", null).use { c ->
                while (c.moveToNext()) {
                    metaMap[c.getString(0)] = c.getString(1)
                }
            }
        }
        val entries = metaMap["entry_count"]?.toIntOrNull() ?: countEntries()
        val inflections = metaMap["inflection_count"]?.toIntOrNull() ?: countInflections()
        return PackMeta(
            packVersion = metaMap["pack_version"].orEmpty().ifBlank { "pack-custom" },
            schemaVersion = metaMap["schema_version"]?.toIntOrNull() ?: 1,
            entryCount = entries,
            inflectionCount = inflections,
            sourceSummary = metaMap["source_summary"].orEmpty(),
            sizeBytes = file.length(),
        )
    }

    fun findExact(exactNorm: String): List<EntryIndexEntity> = queryIndex(
        sql = """
            SELECT id, norm_word, headword, lang, pos, short_gloss, freq_rank
            FROM entries_index
            WHERE norm_word = ?
            ORDER BY freq_rank ASC, lang ASC
            LIMIT 8
        """.trimIndent(),
        args = arrayOf(exactNorm),
    )

    fun findExactByLang(exactNorm: String, lang: Int): EntryIndexEntity? = queryIndex(
        sql = """
            SELECT id, norm_word, headword, lang, pos, short_gloss, freq_rank
            FROM entries_index
            WHERE norm_word = ? AND lang = ?
            ORDER BY freq_rank ASC
            LIMIT 1
        """.trimIndent(),
        args = arrayOf(exactNorm, lang.toString()),
    ).firstOrNull()

    fun searchPrefix(
        rangeStart: String,
        rangeEnd: String,
        exactNorm: String,
        langFilter: Int,
        limit: Int = 40,
    ): List<EntryIndexEntity> {
        val args = if (langFilter == -1) {
            arrayOf(rangeStart, rangeEnd, exactNorm, limit.toString())
        } else {
            arrayOf(rangeStart, rangeEnd, langFilter.toString(), exactNorm, limit.toString())
        }
        val langClause = if (langFilter == -1) "" else "AND lang = ?"
        return queryIndex(
            sql = """
                SELECT id, norm_word, headword, lang, pos, short_gloss, freq_rank
                FROM entries_index
                WHERE norm_word >= ? AND norm_word < ? $langClause
                ORDER BY CASE WHEN norm_word = ? THEN 0 ELSE 1 END,
                         LENGTH(norm_word) ASC,
                         freq_rank ASC
                LIMIT ?
            """.trimIndent(),
            args = args,
        )
    }

    fun searchFts(
        ftsQuery: String,
        langFilter: Int,
        limit: Int = 25,
    ): List<EntryIndexEntity> {
        if (!hasFtsTable) return emptyList()
        val args = if (langFilter == -1) {
            arrayOf(ftsQuery, limit.toString())
        } else {
            arrayOf(ftsQuery, langFilter.toString(), limit.toString())
        }
        val langClause = if (langFilter == -1) "" else "AND e.lang = ?"
        return runCatching {
            queryIndex(
                sql = """
                    SELECT e.id, e.norm_word, e.headword, e.lang, e.pos, e.short_gloss, e.freq_rank
                    FROM entries_index e
                    JOIN entries_fts f ON e.id = f.rowid
                    WHERE entries_fts MATCH ? $langClause
                    ORDER BY e.freq_rank ASC
                    LIMIT ?
                """.trimIndent(),
                args = args,
            )
        }.getOrDefault(emptyList())
    }

    fun getTypoCandidates(
        rangeStart: String,
        rangeEnd: String,
        langFilter: Int,
    ): List<EntryIndexEntity> {
        val args = if (langFilter == -1) {
            arrayOf(rangeStart, rangeEnd)
        } else {
            arrayOf(rangeStart, rangeEnd, langFilter.toString())
        }
        val langClause = if (langFilter == -1) "" else "AND lang = ?"
        return queryIndex(
            sql = """
                SELECT id, norm_word, headword, lang, pos, short_gloss, freq_rank
                FROM entries_index
                WHERE norm_word >= ? AND norm_word < ? $langClause
                ORDER BY freq_rank ASC
                LIMIT 500
            """.trimIndent(),
            args = args,
        )
    }

    fun findInflectionExact(surfaceNorm: String): InflectionMapEntity? =
        db.rawQuery(
            "SELECT surface_norm, root_entry_id, form_tag, display_note FROM inflection_map WHERE surface_norm = ? LIMIT 1",
            arrayOf(surfaceNorm),
        ).use { c -> if (c.moveToFirst()) c.toInflection() else null }

    fun findInflectionPrefix(
        rangeStart: String,
        rangeEnd: String,
        exactNorm: String,
    ): List<InflectionMapEntity> {
        val out = ArrayList<InflectionMapEntity>(3)
        db.rawQuery(
            """
            SELECT surface_norm, root_entry_id, form_tag, display_note
            FROM inflection_map
            WHERE surface_norm >= ? AND surface_norm < ?
            ORDER BY CASE WHEN surface_norm = ? THEN 0 ELSE 1 END,
                     LENGTH(surface_norm) ASC
            LIMIT 3
            """.trimIndent(),
            arrayOf(rangeStart, rangeEnd, exactNorm),
        ).use { c ->
            while (c.moveToNext()) out += c.toInflection()
        }
        return out
    }

    fun getEntryIndexById(id: Int): EntryIndexEntity? = queryIndex(
        sql = "SELECT id, norm_word, headword, lang, pos, short_gloss, freq_rank FROM entries_index WHERE id = ? LIMIT 1",
        args = arrayOf(id.toString()),
    ).firstOrNull()

    fun getEntriesByIds(ids: List<Int>): List<EntryIndexEntity> {
        if (ids.isEmpty()) return emptyList()
        val placeholders = ids.joinToString(",") { "?" }
        val args = ids.map { it.toString() }.toTypedArray()
        return queryIndex(
            sql = "SELECT id, norm_word, headword, lang, pos, short_gloss, freq_rank FROM entries_index WHERE id IN ($placeholders)",
            args = args,
        )
    }

    fun findHomographsIn(normWords: Set<String>): Set<String> {
        if (normWords.isEmpty()) return emptySet()
        val list = normWords.take(64)
        val placeholders = list.joinToString(",") { "?" }
        val out = HashSet<String>()
        runCatching {
            db.rawQuery(
                "SELECT norm_word FROM entries_index WHERE norm_word IN ($placeholders) GROUP BY norm_word HAVING COUNT(DISTINCT lang) > 1",
                list.toTypedArray(),
            ).use { c ->
                while (c.moveToNext()) out += c.getString(0)
            }
        }
        return out
    }

    fun getEntryDetail(entryId: Int): ExternalEntryDetailRow? {
        val regCol = if (hasRegisterTagsColumn) ", register_tags" else ""
        return db.rawQuery(
            """
            SELECT entry_id, ipa, phonetic_respelling, v1, v2, v3, v_ing, v_s,
                   senses_packed, synonym_ids_csv, antonym_ids_csv$regCol
            FROM entries_detail
            WHERE entry_id = ?
            LIMIT 1
            """.trimIndent(),
            arrayOf(entryId.toString()),
        ).use { c ->
            if (!c.moveToFirst()) return@use null
            val entity = EntryDetailEntity(
                entryId = c.getInt(0),
                ipa = c.getString(1).orEmpty(),
                phoneticRespelling = c.getString(2).orEmpty(),
                v1 = c.nullableString(3),
                v2 = c.nullableString(4),
                v3 = c.nullableString(5),
                vIng = c.nullableString(6),
                vS = c.nullableString(7),
                sensesPacked = c.getString(8).orEmpty(),
                synonymIdsCsv = c.getString(9).orEmpty(),
                antonymIdsCsv = c.getString(10).orEmpty(),
            )
            val tags = if (hasRegisterTagsColumn) {
                c.nullableString(11).orEmpty()
                    .split(",")
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
            } else {
                emptyList()
            }
            ExternalEntryDetailRow(entity, tags)
        }
    }

    fun close() {
        runCatching { db.close() }
    }

    private fun scalarInt(sql: String): Int =
        db.rawQuery(sql, null).use { c -> if (c.moveToFirst()) c.getInt(0) else 0 }

    private fun queryIndex(sql: String, args: Array<String>): List<EntryIndexEntity> {
        val out = ArrayList<EntryIndexEntity>()
        db.rawQuery(sql, args).use { c ->
            while (c.moveToNext()) {
                out += EntryIndexEntity(
                    id = c.getInt(0),
                    normWord = c.getString(1).orEmpty(),
                    headword = c.getString(2).orEmpty(),
                    lang = c.getInt(3),
                    pos = c.getString(4).orEmpty(),
                    shortGloss = c.getString(5).orEmpty(),
                    freqRank = c.getInt(6),
                )
            }
        }
        return out
    }

    private fun Cursor.toInflection(): InflectionMapEntity = InflectionMapEntity(
        surfaceNorm = getString(0).orEmpty(),
        rootEntryId = getInt(1),
        formTag = getString(2).orEmpty(),
        displayNote = getString(3).orEmpty(),
    )

    private fun Cursor.nullableString(index: Int): String? =
        if (isNull(index)) null else getString(index)

    companion object {
        private val REQUIRED_TABLES = setOf("entries_index", "inflection_map", "entries_detail")

        private val SQLITE_MAGIC = "SQLite format 3\u0000".toByteArray(Charsets.US_ASCII)

        /**
         * Opens and validates a candidate SQLite dictionary pack. Throws [IllegalArgumentException]
         * with a clear human-readable reason if invalid or corrupted.
         */
        fun openValidated(file: File): ExternalPackDatabase {
            if (!file.exists() || file.length() < 4096L || !hasSqliteHeader(file)) {
                throw IllegalArgumentException("Selected file is not a valid SQLite dictionary pack.")
            }
            val db = SQLiteDatabase.openDatabase(
                file.absolutePath,
                null,
                SQLiteDatabase.OPEN_READONLY or SQLiteDatabase.NO_LOCALIZED_COLLATORS,
            )
            return try {
                val quickCheckIssues = runReadOnlyQuickCheck(db)
                if (quickCheckIssues.isNotEmpty()) {
                    throw IllegalArgumentException(
                        "SQLite integrity check failed: ${quickCheckIssues.first()}",
                    )
                }

                val tables = HashSet<String>()
                db.rawQuery("SELECT name FROM sqlite_master WHERE type='table'", null).use { c ->
                    while (c.moveToNext()) tables += c.getString(0)
                }
                val missing = REQUIRED_TABLES - tables
                if (missing.isNotEmpty()) {
                    throw IllegalArgumentException("Missing required pack tables: ${missing.joinToString(", ")}")
                }

                val count = db.rawQuery("SELECT COUNT(*) FROM entries_index", null).use { c ->
                    if (c.moveToFirst()) c.getInt(0) else 0
                }
                if (count <= 0) {
                    throw IllegalArgumentException("Pack database contains no dictionary entries.")
                }

                // Verify sibling core tables are readable (catches truncated pages cleanly)
                db.rawQuery("SELECT COUNT(*) FROM entries_detail", null).use { it.moveToFirst() }
                db.rawQuery("SELECT COUNT(*) FROM inflection_map", null).use { it.moveToFirst() }

                val hasRegister = hasColumn(db, "entries_detail", "register_tags")
                val hasFts = "entries_fts" in tables && isFtsReadable(db)
                ExternalPackDatabase(file, db, hasRegister, hasFts)
            } catch (e: Exception) {
                runCatching { db.close() }
                throw e
            }
        }

        private fun hasSqliteHeader(file: File): Boolean = runCatching {
            val header = ByteArray(SQLITE_MAGIC.size)
            file.inputStream().use { input ->
                var offset = 0
                while (offset < header.size) {
                    val read = input.read(header, offset, header.size - offset)
                    if (read <= 0) return@runCatching false
                    offset += read
                }
            }
            header.contentEquals(SQLITE_MAGIC)
        }.getOrDefault(false)

        /**
         * Newer Android SQLite builds invoke FTS4's `xIntegrity` handler during `PRAGMA quick_check`,
         * which reports "unable to validate the inverted index for FTS4 table ... attempt to write a
         * readonly database" when opened with OPEN_READONLY even on a completely valid file.
         */
        private fun runReadOnlyQuickCheck(db: SQLiteDatabase): List<String> {
            val realIssues = ArrayList<String>()
            db.rawQuery("PRAGMA quick_check;", null).use { c ->
                while (c.moveToNext()) {
                    val line = c.getString(0).orEmpty().trim()
                    if (line.equals("ok", ignoreCase = true)) continue
                    if (isBenignReadOnlyFtsCheckMessage(line)) continue
                    if (line.isNotEmpty()) realIssues += line
                }
            }
            return realIssues
        }

        private fun isBenignReadOnlyFtsCheckMessage(message: String): Boolean {
            val lower = message.lowercase()
            return lower.contains("unable to validate the inverted index for fts") &&
                lower.contains("readonly")
        }

        private fun isFtsReadable(db: SQLiteDatabase): Boolean = runCatching {
            db.rawQuery("SELECT rowid FROM entries_fts LIMIT 1", null).use { it.moveToFirst() }
            true
        }.getOrDefault(false)

        private fun hasColumn(db: SQLiteDatabase, table: String, column: String): Boolean {
            return runCatching {
                db.rawQuery("PRAGMA table_info($table)", null).use { c ->
                    while (c.moveToNext()) {
                        if (c.getString(1).equals(column, ignoreCase = true)) return@use true
                    }
                    false
                }
            }.getOrDefault(false)
        }
    }
}
