package com.example.data.seed

import com.example.data.db.EntryDetailEntity
import com.example.data.db.EntryIndexEntity
import com.example.data.db.InflectionMapEntity

object PackedSensesCodec {
    private const val RS = "\u001E" // record separator between senses
    private const val US = "\u001F" // unit separator between fields
    private const val GS = "\u001D" // group separator between examples

    data class SenseData(
        val definition: String,
        val translation: String,
        val examples: List<Pair<String, String>> = emptyList(),
    )

    fun encode(senses: List<SenseData>): String =
        senses.joinToString(RS) { sense ->
            val packedExamples = sense.examples.joinToString(GS) { (src, dst) ->
                "$src$US$dst"
            }
            "${sense.definition}$US${sense.translation}$US$packedExamples"
        }

    fun decode(packed: String): List<SenseData> {
        if (packed.isBlank()) return emptyList()
        return packed.split(RS).mapNotNull { block ->
            val firstUs = block.indexOf(US)
            if (firstUs < 0) return@mapNotNull null
            val secondUs = block.indexOf(US, startIndex = firstUs + 1)
            if (secondUs < 0) return@mapNotNull null
            val def = block.substring(0, firstUs)
            val trans = block.substring(firstUs + 1, secondUs)
            val exBlock = block.substring(secondUs + 1)
            val examples = if (exBlock.isBlank()) {
                emptyList()
            } else {
                exBlock.split(GS).mapNotNull { ex ->
                    val sep = ex.indexOf(US)
                    if (sep < 0) null else ex.substring(0, sep) to ex.substring(sep + 1)
                }
            }
            SenseData(def, trans, examples)
        }
    }
}

data class SeedVerbForms(
    val v1: String,
    val v2: String,
    val v3: String,
    val vIng: String,
    val vS: String,
)

data class SeedInflection(
    val surface: String,
    val tag: String,
    val note: String,
)

data class RawSeedEntry(
    val headword: String,
    /** 0 = ID, 1 = EN */
    val lang: Int,
    val pos: String,
    val shortGloss: String,
    val freqRank: Int,
    val ipa: String,
    val respelling: String,
    val verbForms: SeedVerbForms? = null,
    val senses: List<PackedSensesCodec.SenseData>,
    val synonyms: List<String> = emptyList(),
    val antonyms: List<String> = emptyList(),
    val inflections: List<SeedInflection> = emptyList(),
)

data class BuiltSeedBundle(
    val indexEntries: List<EntryIndexEntity>,
    val detailEntries: List<EntryDetailEntity>,
    val inflections: List<InflectionMapEntity>,
)

fun enSense(
    def: String,
    idTrans: String,
    vararg examples: Pair<String, String>,
) = PackedSensesCodec.SenseData(def, idTrans, examples.toList())

fun idSense(
    def: String,
    enTrans: String,
    vararg examples: Pair<String, String>,
) = PackedSensesCodec.SenseData(def, enTrans, examples.toList())

private val WHITESPACE_REGEX = Regex("\\s+")

fun norm(word: String): String =
    word.trim().lowercase().replace(WHITESPACE_REGEX, " ")
