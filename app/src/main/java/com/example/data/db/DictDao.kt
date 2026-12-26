package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface DictDao {
    @Query("SELECT COUNT(*) FROM entries_index")
    suspend fun countEntries(): Int

    @Query("SELECT COUNT(*) FROM inflection_map")
    suspend fun countInflections(): Int

    @Query(
        """
        SELECT * FROM entries_index
        WHERE norm_word = :exactNorm
        ORDER BY freq_rank ASC, lang ASC
        LIMIT 8
        """,
    )
    suspend fun findExact(exactNorm: String): List<EntryIndexEntity>

    @Query("SELECT * FROM entries_index")
    suspend fun getAllIndexEntries(): List<EntryIndexEntity>

    @Query(
        """
        SELECT * FROM entries_index
        WHERE norm_word >= :rangeStart AND norm_word < :rangeEnd
          AND (:langFilter = -1 OR lang = :langFilter)
        ORDER BY CASE WHEN norm_word = :exactNorm THEN 0 ELSE 1 END,
                 LENGTH(norm_word) ASC,
                 freq_rank ASC
        LIMIT :limit
        """,
    )
    suspend fun searchPrefix(
        rangeStart: String,
        rangeEnd: String,
        exactNorm: String,
        langFilter: Int,
        limit: Int = 40,
    ): List<EntryIndexEntity>

    @Query(
        """
        SELECT e.* FROM entries_index e
        JOIN entries_fts f ON e.id = f.rowid
        WHERE entries_fts MATCH :ftsQuery
          AND (:langFilter = -1 OR e.lang = :langFilter)
        ORDER BY e.freq_rank ASC
        LIMIT :limit
        """,
    )
    suspend fun searchFts(
        ftsQuery: String,
        langFilter: Int,
        limit: Int = 25,
    ): List<EntryIndexEntity>

    @Query(
        """
        SELECT * FROM entries_index
        WHERE norm_word >= :rangeStart AND norm_word < :rangeEnd
          AND (:langFilter = -1 OR lang = :langFilter)
        ORDER BY freq_rank ASC
        LIMIT 500
        """,
    )
    suspend fun getTypoCandidates(
        rangeStart: String,
        rangeEnd: String,
        langFilter: Int,
    ): List<EntryIndexEntity>

    @Query("SELECT * FROM inflection_map WHERE surface_norm = :surfaceNorm LIMIT 1")
    suspend fun findInflectionExact(surfaceNorm: String): InflectionMapEntity?

    @Query(
        """
        SELECT * FROM inflection_map
        WHERE surface_norm >= :rangeStart AND surface_norm < :rangeEnd
        ORDER BY CASE WHEN surface_norm = :exactNorm THEN 0 ELSE 1 END,
                 LENGTH(surface_norm) ASC
        LIMIT 3
        """,
    )
    suspend fun findInflectionPrefix(
        rangeStart: String,
        rangeEnd: String,
        exactNorm: String,
    ): List<InflectionMapEntity>

    @Query("SELECT * FROM entries_index WHERE id = :id LIMIT 1")
    suspend fun getEntryIndexById(id: Int): EntryIndexEntity?

    @Query("SELECT * FROM entries_index WHERE id IN (:ids)")
    suspend fun getEntriesByIds(ids: List<Int>): List<EntryIndexEntity>

    @Query("SELECT * FROM entries_detail WHERE entry_id = :entryId LIMIT 1")
    suspend fun getEntryDetail(entryId: Int): EntryDetailEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllIndex(items: List<EntryIndexEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllInflections(items: List<InflectionMapEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllDetails(items: List<EntryDetailEntity>)
}
