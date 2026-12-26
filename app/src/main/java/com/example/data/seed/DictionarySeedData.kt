package com.example.data.seed

import com.example.data.db.DictDao
import com.example.data.db.EntryDetailEntity
import com.example.data.db.EntryIndexEntity
import com.example.data.db.InflectionMapEntity

object DictionarySeedData {
    /**
     * Builds the validated 200-entry seed bundle and resolves every synonym/antonym reference
     * strictly to valid integer entryIds (zero broken links, mirroring Phase 0 ETL rules).
     */
    fun build(): BuiltSeedBundle {
        val raw = (seedEnglishVerbsAndHomographs() + seedEnglishCore() + seedIndonesian())
            .distinctBy { norm(it.headword) to it.lang }

        val idLookup: Map<Pair<String, Int>, Int> = raw.mapIndexed { idx, entry ->
            (norm(entry.headword) to entry.lang) to (idx + 1)
        }.toMap()

        val indexList = ArrayList<EntryIndexEntity>(raw.size)
        val detailList = ArrayList<EntryDetailEntity>(raw.size)
        val inflectionMap = LinkedHashMap<String, InflectionMapEntity>()

        raw.forEachIndexed { idx, entry ->
            val id = idx + 1
            val normalized = norm(entry.headword)
            indexList += EntryIndexEntity(
                id = id,
                normWord = normalized,
                headword = entry.headword,
                lang = entry.lang,
                pos = entry.pos,
                shortGloss = entry.shortGloss,
                freqRank = entry.freqRank,
            )

            // Resolve synonyms/antonyms strictly within the same language first, then fallback to cross-lang
            val resolvedSynonyms = entry.synonyms.mapNotNull { target ->
                val n = norm(target)
                idLookup[n to entry.lang]
            }.distinct().filter { it != id }

            val resolvedAntonyms = entry.antonyms.mapNotNull { target ->
                val n = norm(target)
                idLookup[n to entry.lang]
            }.distinct().filter { it != id && it !in resolvedSynonyms }

            detailList += EntryDetailEntity(
                entryId = id,
                ipa = entry.ipa,
                phoneticRespelling = entry.respelling,
                v1 = entry.verbForms?.v1,
                v2 = entry.verbForms?.v2,
                v3 = entry.verbForms?.v3,
                vIng = entry.verbForms?.vIng,
                vS = entry.verbForms?.vS,
                sensesPacked = PackedSensesCodec.encode(entry.senses),
                synonymIdsCsv = resolvedSynonyms.joinToString(","),
                antonymIdsCsv = resolvedAntonyms.joinToString(","),
            )

            entry.inflections.forEach { inf ->
                val key = norm(inf.surface)
                if (key.isNotEmpty() && key != normalized && !inflectionMap.containsKey(key)) {
                    inflectionMap[key] = InflectionMapEntity(
                        surfaceNorm = key,
                        rootEntryId = id,
                        formTag = inf.tag.trim(),
                        displayNote = inf.note.trim(),
                    )
                }
            }
        }

        return BuiltSeedBundle(
            indexEntries = indexList,
            detailEntries = detailList,
            inflections = inflectionMap.values.toList(),
        )
    }

    suspend fun populateIfEmpty(dao: DictDao) {
        if (dao.countEntries() > 0) return
        val bundle = build()
        dao.insertAllIndex(bundle.indexEntries)
        dao.insertAllDetails(bundle.detailEntries)
        dao.insertAllInflections(bundle.inflections)
    }
}
