package com.example.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Fts4
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "entries_index",
    indices = [
        Index(value = ["norm_word"]),
        Index(value = ["lang", "norm_word"]),
        Index(value = ["freq_rank"]),
    ],
)
data class EntryIndexEntity(
    @PrimaryKey val id: Int,
    @ColumnInfo(name = "norm_word") val normWord: String,
    val headword: String,
    /** 0 = ID (Indonesian), 1 = EN (English) */
    val lang: Int,
    val pos: String,
    @ColumnInfo(name = "short_gloss") val shortGloss: String,
    @ColumnInfo(name = "freq_rank") val freqRank: Int,
)

@Entity(
    tableName = "inflection_map",
    indices = [Index(value = ["root_entry_id"])],
)
data class InflectionMapEntity(
    @PrimaryKey @ColumnInfo(name = "surface_norm") val surfaceNorm: String,
    @ColumnInfo(name = "root_entry_id") val rootEntryId: Int,
    @ColumnInfo(name = "form_tag") val formTag: String,
    @ColumnInfo(name = "display_note") val displayNote: String,
)

@Entity(tableName = "entries_detail")
data class EntryDetailEntity(
    @PrimaryKey @ColumnInfo(name = "entry_id") val entryId: Int,
    val ipa: String,
    @ColumnInfo(name = "phonetic_respelling") val phoneticRespelling: String,
    val v1: String? = null,
    val v2: String? = null,
    val v3: String? = null,
    @ColumnInfo(name = "v_ing") val vIng: String? = null,
    @ColumnInfo(name = "v_s") val vS: String? = null,
    /**
     * Compact zero-reflection record format mirroring Phase 2 binary payloads:
     * senses separated by \u001E (RS), fields separated by \u001F (US), examples separated by \u001D (GS).
     */
    @ColumnInfo(name = "senses_packed") val sensesPacked: String,
    @ColumnInfo(name = "synonym_ids_csv") val synonymIdsCsv: String,
    @ColumnInfo(name = "antonym_ids_csv") val antonymIdsCsv: String,
)

@Fts4(contentEntity = EntryIndexEntity::class)
@Entity(tableName = "entries_fts")
data class EntryFtsEntity(
    val headword: String,
    @ColumnInfo(name = "short_gloss") val shortGloss: String,
)
