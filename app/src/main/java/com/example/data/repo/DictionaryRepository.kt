package com.example.data.repo

import android.util.LruCache
import com.example.data.db.DictDao
import com.example.data.db.DictReadOnlyDatabase
import com.example.data.db.EntryIndexEntity
import com.example.data.model.DbStats
import com.example.data.model.EntryDetail
import com.example.data.model.EntrySummary
import com.example.data.model.ExamplePair
import com.example.data.model.InflectionRedirect
import com.example.data.model.SearchFilter
import com.example.data.model.SearchResponse
import com.example.data.model.SearchTier
import com.example.data.model.SenseItem
import com.example.data.model.VerbForms
import com.example.data.pack.ExternalPackDatabase
import com.example.data.pack.PackMeta
import com.example.data.seed.DictionarySeedData
import com.example.data.seed.PackedSensesCodec
import com.example.data.seed.norm
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.min

private val FTS_NON_ALNUM_REGEX = Regex("[^a-zA-Z0-9]+")
private const val SEARCH_CACHE_SIZE = 64

class DictionaryRepository(private val starterDao: DictDao) {
    private val initMutex = Mutex()
    private val swapMutex = Mutex()
    private val searchCacheLock = Any()
    private val searchCache = LruCache<Pair<String, SearchFilter>, SearchResponse>(SEARCH_CACHE_SIZE)

    @Volatile
    private var initialized = false

    @Volatile
    private var starterHomographs: Set<String> = emptySet()

    @Volatile
    private var externalPack: ExternalPackDatabase? = null

    @Volatile
    private var cachedPackMeta: PackMeta? = null

    private val _packVersionTick = MutableStateFlow(0)
    val packVersionTick: StateFlow<Int> = _packVersionTick.asStateFlow()

    val isFullPackInstalled: Boolean
        get() = externalPack != null

    fun activePackMeta(): PackMeta? = cachedPackMeta

    suspend fun ensureReady() {
        if (initialized) return
        initMutex.withLock {
            if (initialized) return
            withContext(Dispatchers.IO) {
                DictionarySeedData.populateIfEmpty(starterDao)
                // Cache normalized spellings that exist in both ID and EN for starter seed homograph badges
                val allSeed = starterDao.getAllIndexEntries()
                starterHomographs = allSeed
                    .groupBy { it.normWord }
                    .filterValues { entries -> entries.map { it.lang }.toSet().size > 1 }
                    .keys
                initialized = true
            }
        }
    }

    /**
     * Opens and activates a pre-existing full pack file on app startup.
     */
    suspend fun attachExternalPack(file: File): PackMeta = swapMutex.withLock {
        withContext(Dispatchers.IO) {
            val newPack = ExternalPackDatabase.openValidated(file)
            val meta = newPack.readMeta()
            val old = externalPack
            externalPack = newPack
            cachedPackMeta = meta
            clearSearchCache()
            old?.close()
            _packVersionTick.value += 1
            meta
        }
    }

    /**
     * Atomically swaps a validated staged SQLite pack over [targetFile] and switches
     * active queries to the new pack with zero app restart.
     */
    suspend fun installExternalPackAtomically(stagedDb: File, targetFile: File): PackMeta =
        swapMutex.withLock {
            withContext(Dispatchers.IO) {
                val old = externalPack
                externalPack = null
                cachedPackMeta = null
                old?.close()

                targetFile.parentFile?.mkdirs()
                if (targetFile.exists()) {
                    targetFile.delete()
                }
                val moved = stagedDb.renameTo(targetFile)
                if (!moved) {
                    stagedDb.copyTo(targetFile, overwrite = true)
                    stagedDb.delete()
                }

                val newPack = ExternalPackDatabase.openValidated(targetFile)
                val meta = newPack.readMeta()
                externalPack = newPack
                cachedPackMeta = meta
                clearSearchCache()
                _packVersionTick.value += 1
                meta
            }
        }

    /**
     * Closes the active external pack, deletes [targetFile], and reverts to the starter seed.
     */
    suspend fun detachExternalPackAndDelete(targetFile: File) = swapMutex.withLock {
        withContext(Dispatchers.IO) {
            val old = externalPack
            externalPack = null
            cachedPackMeta = null
            clearSearchCache()
            old?.close()
            if (targetFile.exists()) {
                runCatching { targetFile.delete() }
            }
            _packVersionTick.value += 1
        }
    }

    private fun clearSearchCache() {
        synchronized(searchCacheLock) {
            searchCache.evictAll()
        }
    }

    suspend fun getStats(): DbStats = withContext(Dispatchers.IO) {
        ensureReady()
        val pack = externalPack
        val meta = cachedPackMeta
        if (pack != null && meta != null) {
            DbStats(
                entryCount = meta.entryCount,
                inflectionCount = meta.inflectionCount,
                seedVersion = meta.packVersion,
                isFullPack = true,
                installedSizeBytes = meta.sizeBytes,
                sourceSummary = meta.sourceSummary,
            )
        } else {
            DbStats(
                entryCount = starterDao.countEntries(),
                inflectionCount = starterDao.countInflections(),
                seedVersion = DictReadOnlyDatabase.SEED_VERSION,
                isFullPack = false,
                installedSizeBytes = 0L,
                sourceSummary = "Built-in starter seed (200+ ID–EN entries)",
            )
        }
    }

    suspend fun search(rawQuery: String, filter: SearchFilter): SearchResponse =
        withContext(Dispatchers.IO) {
            ensureReady()
            val q = norm(rawQuery)
            if (q.isEmpty()) {
                return@withContext SearchResponse(
                    query = "",
                    redirects = emptyList(),
                    results = emptyList(),
                    typoSuggestions = emptyList(),
                )
            }

            val cacheKey = q to filter
            synchronized(searchCacheLock) {
                searchCache.get(cacheKey)?.let { cached ->
                    return@withContext if (cached.query == rawQuery) cached else cached.copy(query = rawQuery)
                }
            }

            val pack = externalPack
            val qUpper = "$q\uffff"

            // Tier 0: Smart Inflection Redirect
            val exactInflection = pack?.findInflectionExact(q) ?: starterDao.findInflectionExact(q)
            val inflections = if (exactInflection != null) {
                listOf(exactInflection)
            } else if (q.length >= 3) {
                pack?.findInflectionPrefix(q, qUpper, q) ?: starterDao.findInflectionPrefix(q, qUpper, q)
            } else {
                emptyList()
            }

            val rawRedirects = inflections.mapNotNull { inf ->
                val root = (pack?.getEntryIndexById(inf.rootEntryId)
                    ?: starterDao.getEntryIndexById(inf.rootEntryId)) ?: return@mapNotNull null
                if (filter != SearchFilter.ALL && root.lang != filter.langCode) return@mapNotNull null
                inf to root
            }

            // Tier 1: Fast B-Tree index range prefix scan (exact matches are ordered first by SQL CASE)
            val prefixRows = pack?.searchPrefix(q, qUpper, q, filter.langCode, 40)
                ?: starterDao.searchPrefix(q, qUpper, q, filter.langCode, 40)

            val combinedEntities = ArrayList<Pair<EntryIndexEntity, SearchTier>>(prefixRows.size + 10)
            val seenIds = HashSet<Int>(prefixRows.size + 10)

            prefixRows.forEach { entity ->
                if (seenIds.add(entity.id)) {
                    combinedEntities += entity to SearchTier.PREFIX
                }
            }

            // Tier 2: Bidirectional FTS4 fallback on headword & short_gloss
            if (q.length >= 2 && combinedEntities.size < 10) {
                val safeFts = sanitizeFtsQuery(q)
                if (safeFts.isNotEmpty()) {
                    val ftsRows = runCatching {
                        pack?.searchFts(safeFts, filter.langCode, 20)
                            ?: starterDao.searchFts(safeFts, filter.langCode, 20)
                    }.getOrDefault(emptyList())
                    ftsRows.forEach { entity ->
                        if (seenIds.add(entity.id)) {
                            combinedEntities += entity to SearchTier.FTS_FALLBACK
                        }
                    }
                }
            }

            // Tier 3: Lightweight typo tolerance across both languages
            val rawTypos = if (combinedEntities.isEmpty() && rawRedirects.isEmpty() && q.length >= 2) {
                val firstStart = q.first().toString()
                val firstEnd = "$firstStart\uffff"
                val candidates = pack?.getTypoCandidates(firstStart, firstEnd, filter.langCode)
                    ?: starterDao.getTypoCandidates(firstStart, firstEnd, filter.langCode)
                val maxDist = if (q.length <= 4) 1 else 2
                candidates
                    .mapNotNull { candidate ->
                        val d = levenshtein(q, candidate.normWord, maxDist)
                        if (d in 1..maxDist) candidate to d else null
                    }
                    .sortedWith(compareBy({ it.second }, { it.first.freqRank }))
                    .take(6)
                    .map { it.first }
            } else {
                emptyList()
            }

            // Compute homograph flags cleanly without loading 100k+ rows into RAM
            val candidateNorms = buildSet {
                rawRedirects.forEach { add(it.second.normWord) }
                combinedEntities.forEach { add(it.first.normWord) }
                rawTypos.forEach { add(it.normWord) }
            }
            val homographs = if (pack != null) {
                pack.findHomographsIn(candidateNorms)
            } else {
                starterHomographs
            }

            val response = SearchResponse(
                query = rawQuery,
                redirects = rawRedirects.map { (inf, root) ->
                    InflectionRedirect(
                        surface = inf.surfaceNorm,
                        formTag = inf.formTag,
                        displayNote = inf.displayNote,
                        rootEntry = root.toSummary(SearchTier.PREFIX, homographs),
                    )
                },
                results = combinedEntities.map { (entity, tier) ->
                    entity.toSummary(tier, homographs)
                },
                typoSuggestions = rawTypos.map { it.toSummary(SearchTier.TYPO_SUGGESTION, homographs) },
            )
            synchronized(searchCacheLock) {
                searchCache.put(cacheKey, response)
            }
            response
        }

    /**
     * Loads entry detail safely. If [entryId] no longer matches after upgrading or removing a pack,
     * seamlessly resolves by `(fallbackHeadword, fallbackLang)` so saved bookmarks & history keep working.
     */
    suspend fun getEntryDetail(
        entryId: Int,
        fallbackHeadword: String? = null,
        fallbackLang: Int? = null,
    ): EntryDetail? = withContext(Dispatchers.IO) {
        ensureReady()
        val pack = externalPack

        val index = resolveIndex(pack, entryId, fallbackHeadword, fallbackLang)
            ?: return@withContext null

        val detailRow = pack?.getEntryDetail(index.id)
        val detail = detailRow?.entity ?: starterDao.getEntryDetail(index.id)
            ?: return@withContext null
        val registerTags = detailRow?.registerTags ?: emptyList()

        val synIds = parseCsvIds(detail.synonymIdsCsv)
        val antIds = parseCsvIds(detail.antonymIdsCsv)
        val relatedIds = (synIds + antIds).distinct()
        val relatedList = if (relatedIds.isNotEmpty()) {
            pack?.getEntriesByIds(relatedIds) ?: starterDao.getEntriesByIds(relatedIds)
        } else {
            emptyList()
        }
        val relatedMap = relatedList.associateBy { it.id }

        val homographCheck = buildSet {
            add(index.normWord)
            relatedList.forEach { add(it.normWord) }
        }
        val homographs = pack?.findHomographsIn(homographCheck) ?: starterHomographs

        val verbForms = if (detail.v1 != null && detail.v2 != null && detail.v3 != null) {
            VerbForms(
                v1 = detail.v1,
                v2 = detail.v2,
                v3 = detail.v3,
                vIng = detail.vIng.orEmpty(),
                vS = detail.vS.orEmpty(),
            )
        } else {
            null
        }

        val senses = PackedSensesCodec.decode(detail.sensesPacked).mapIndexed { idx, s ->
            SenseItem(
                index = idx + 1,
                definition = s.definition,
                translation = s.translation,
                examples = s.examples.map { ExamplePair(it.first, it.second) },
            )
        }

        EntryDetail(
            summary = index.toSummary(SearchTier.PREFIX, homographs),
            ipa = detail.ipa,
            phoneticRespelling = detail.phoneticRespelling,
            verbForms = verbForms,
            senses = senses,
            synonyms = synIds.mapNotNull { relatedMap[it]?.toSummary(SearchTier.PREFIX, homographs) },
            antonyms = antIds.mapNotNull { relatedMap[it]?.toSummary(SearchTier.PREFIX, homographs) },
            registerTags = registerTags,
        )
    }

    private suspend fun resolveIndex(
        pack: ExternalPackDatabase?,
        entryId: Int,
        fallbackHeadword: String?,
        fallbackLang: Int?,
    ): EntryIndexEntity? {
        val byId = if (pack != null) {
            pack.getEntryIndexById(entryId)
        } else {
            starterDao.getEntryIndexById(entryId)
        }
        // Prefer exact headword match when pack changed and numeric IDs shifted
        if (fallbackHeadword != null && fallbackLang != null) {
            val wantedNorm = norm(fallbackHeadword)
            if (byId != null && byId.normWord == wantedNorm && byId.lang == fallbackLang) {
                return byId
            }
            val byName = if (pack != null) {
                pack.findExactByLang(wantedNorm, fallbackLang)
            } else {
                starterDao.findExact(wantedNorm).firstOrNull { it.lang == fallbackLang }
            }
            if (byName != null) return byName
        }
        return byId
    }

    private fun EntryIndexEntity.toSummary(tier: SearchTier, homographs: Set<String>): EntrySummary =
        EntrySummary(
            id = id,
            headword = headword,
            normWord = normWord,
            lang = lang,
            pos = pos,
            shortGloss = shortGloss,
            isHomograph = normWord in homographs,
            tier = tier,
        )

    private fun parseCsvIds(csv: String): List<Int> {
        if (csv.isBlank()) return emptyList()
        return csv.split(",").mapNotNull { it.trim().toIntOrNull() }
    }

    private fun sanitizeFtsQuery(query: String): String {
        val tokens = query.split(FTS_NON_ALNUM_REGEX)
            .filter { it.length >= 2 }
        return if (tokens.isEmpty()) "" else tokens.joinToString(" ") { "$it*" }
    }

    private fun levenshtein(a: String, b: String, maxDistance: Int): Int {
        if (kotlin.math.abs(a.length - b.length) > maxDistance) return maxDistance + 1
        var prev = IntArray(b.length + 1) { it }
        var curr = IntArray(b.length + 1)
        for (i in 1..a.length) {
            curr[0] = i
            var rowMin = curr[0]
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                curr[j] = min(
                    min(curr[j - 1] + 1, prev[j] + 1),
                    prev[j - 1] + cost,
                )
                if (curr[j] < rowMin) rowMin = curr[j]
            }
            if (rowMin > maxDistance) return maxDistance + 1
            val tmp = prev
            prev = curr
            curr = tmp
        }
        return prev[b.length]
    }
}
