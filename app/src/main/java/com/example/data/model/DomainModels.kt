package com.example.data.model

import androidx.compose.runtime.Immutable

enum class SearchFilter(val langCode: Int) {
    ALL(-1),
    EN_TO_ID(1),
    ID_TO_EN(0),
}

enum class SearchTier {
    PREFIX,
    FTS_FALLBACK,
    TYPO_SUGGESTION,
}

@Immutable
data class EntrySummary(
    val id: Int,
    val headword: String,
    val normWord: String,
    /** 0 = ID, 1 = EN */
    val lang: Int,
    val pos: String,
    val shortGloss: String,
    val isHomograph: Boolean = false,
    val tier: SearchTier = SearchTier.PREFIX,
) {
    val isEnglish: Boolean get() = lang == 1
    val langBadge: String get() = if (isEnglish) "EN" else "ID"
}

@Immutable
data class InflectionRedirect(
    val surface: String,
    val formTag: String,
    val displayNote: String,
    val rootEntry: EntrySummary,
)

@Immutable
data class VerbForms(
    val v1: String,
    val v2: String,
    val v3: String,
    val vIng: String,
    val vS: String,
)

@Immutable
data class ExamplePair(
    val source: String,
    val translation: String,
)

@Immutable
data class SenseItem(
    val index: Int,
    val definition: String,
    val translation: String,
    val examples: List<ExamplePair>,
)

@Immutable
data class EntryDetail(
    val summary: EntrySummary,
    val ipa: String,
    val phoneticRespelling: String,
    val verbForms: VerbForms?,
    val senses: List<SenseItem>,
    val synonyms: List<EntrySummary>,
    val antonyms: List<EntrySummary>,
    val registerTags: List<String> = emptyList(),
)

@Immutable
data class SearchResponse(
    val query: String,
    val redirects: List<InflectionRedirect>,
    val results: List<EntrySummary>,
    val typoSuggestions: List<EntrySummary>,
)

@Immutable
data class DbStats(
    val entryCount: Int,
    val inflectionCount: Int,
    val seedVersion: String,
    val isFullPack: Boolean = false,
    val installedSizeBytes: Long = 0L,
    val sourceSummary: String = "",
)
