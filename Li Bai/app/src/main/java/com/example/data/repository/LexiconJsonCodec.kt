package com.example.data.repository

import android.content.Context
import android.util.JsonReader
import android.util.JsonToken
import androidx.annotation.Keep
import androidx.room.withTransaction
import com.example.data.local.LiBaiDao
import com.example.data.local.LiBaiDatabase
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.ListWordCrossRef
import com.example.data.local.entity.WordEntity
import com.example.data.local.entity.WordListEntity
import com.example.data.model.ExampleJsonCodec
import com.example.data.model.ExampleSentence
import com.example.data.model.HskLevel
import com.example.data.model.SearchNormalizer
import kotlinx.coroutines.runBlocking
import java.io.BufferedInputStream
import java.io.BufferedReader
import java.io.ByteArrayInputStream
import java.io.FileNotFoundException
import java.io.InputStream
import java.io.InputStreamReader
import java.util.UUID
import java.util.zip.GZIPInputStream

@Keep
data class ImportResult(
    val importedCount: Int,
    val skippedCount: Int,
    val createdListTitle: String? = null
)

object LexiconJsonCodec {

    private const val SEED_BATCH_SIZE = 500
    private const val ASSET_JSON_GZ = "li_bai_lexicon.json.gz"
    private const val ASSET_JSON = "li_bai_lexicon.json"

    private val basicHskIds = listOf(
        "hsk1_001", "hsk1_002", "hsk1_003", "hsk1_004", "hsk1_005",
        "hsk1_011", "hsk1_012", "hsk1_013", "hsk1_014", "hsk1_015",
        "hsk1_016", "hsk1_017", "hsk1_018", "hsk2_001", "hsk2_003"
    )

    private val poetryIds = listOf(
        "hsk1_006", "hsk1_007", "hsk1_009", "hsk1_020", "hsk6_001",
        "hsk6_004", "hsk6_014", "hsk6_015", "hsk6_025", "hsk7_001",
        "hsk7_002", "hsk7_003", "hsk7_011", "hsk7_019", "extra_001",
        "extra_005", "extra_006", "extra_007"
    )

    private val dailyIds = listOf(
        "hsk2_002", "hsk2_004", "hsk2_006", "hsk2_007", "hsk2_011",
        "hsk2_012", "hsk2_013", "hsk3_001", "hsk3_002", "hsk3_005",
        "hsk3_008", "hsk3_015", "hsk4_001", "hsk4_004", "hsk4_007"
    )

    private val starterCandidateIds: Set<String> = (basicHskIds + poetryIds + dailyIds).toSet()

    suspend fun seedIfNeeded(
        context: Context,
        database: LiBaiDatabase,
        dao: LiBaiDao
    ) {
        if (dao.getWordCount() > 0) return
        openAssetLexiconStream(context).use { stream ->
            seedFromStream(database, dao, stream)
        }
    }

    internal fun openAssetLexiconStream(context: Context): InputStream {
        return try {
            GZIPInputStream(
                BufferedInputStream(context.assets.open(ASSET_JSON_GZ), 32 * 1024)
            )
        } catch (_: FileNotFoundException) {
            BufferedInputStream(context.assets.open(ASSET_JSON), 32 * 1024)
        }
    }

    suspend fun seedFromStream(
        database: LiBaiDatabase,
        dao: LiBaiDao,
        inputStream: InputStream
    ) {
        database.withTransaction {
            if (dao.getWordCount() > 0) return@withTransaction

            val foundStarterIds = HashSet<String>(starterCandidateIds.size)
            var insertedWords = 0

            streamWordsFromJson(
                inputStream = inputStream,
                isCustomOrImported = false,
                batchSize = SEED_BATCH_SIZE
            ) { batch ->
                dao.insertWords(batch)
                insertedWords += batch.size
                for (word in batch) {
                    if (word.id in starterCandidateIds) {
                        foundStarterIds.add(word.id)
                    }
                }
            }

            if (insertedWords == 0) return@withTransaction

            val categories = listOf(
                CategoryEntity(
                    name = "Основы HSK",
                    description = "Базовая лексика и повседневные выражения уровней HSK 1–4",
                    sortOrder = 0
                ),
                CategoryEntity(
                    name = "Поэзия и образы",
                    description = "Классическая эстетика, образы природы и лирика эпохи Тан",
                    sortOrder = 1
                )
            )

            val catIdMap = mutableMapOf<Int, Long>()
            categories.forEachIndexed { index, cat ->
                catIdMap[index] = dao.insertCategory(cat)
            }

            fun keepValid(ids: List<String>) = ids.filter { it in foundStarterIds }

            val starterLists = listOf(
                Triple(
                    WordListEntity(
                        title = "Базовые слова (HSK 1–2)",
                        description = "Первые необходимые слова для уверенного старта в китайском языке"
                    ),
                    0,
                    keepValid(basicHskIds)
                ),
                Triple(
                    WordListEntity(
                        title = "Образы классической поэзии",
                        description = "Лексика луны, ветра, гор, вина и эстетики эпохи Тан"
                    ),
                    1,
                    keepValid(poetryIds)
                ),
                Triple(
                    WordListEntity(
                        title = "Повседневное общение",
                        description = "Живые глаголы, связки и выражения для ежедневных бесед"
                    ),
                    0,
                    keepValid(dailyIds)
                )
            )

            val now = System.currentTimeMillis()
            for ((listEntity, catIndex, wordIds) in starterLists) {
                val resolvedCatId = catIdMap[catIndex]
                val listId = dao.insertWordList(listEntity.copy(categoryId = resolvedCatId))
                if (wordIds.isNotEmpty()) {
                    val refs = wordIds.mapIndexed { idx, wId ->
                        ListWordCrossRef(
                            listId = listId,
                            wordId = wId,
                            addedAt = now - (wordIds.size - idx) * 1000L,
                            masteryLevel = 0
                        )
                    }
                    dao.addWordsToList(refs)
                }
            }
        }
    }

    suspend fun streamWordsFromJson(
        inputStream: InputStream,
        isCustomOrImported: Boolean,
        batchSize: Int = SEED_BATCH_SIZE,
        onBatch: suspend (List<WordEntity>) -> Unit
    ) {
        val batch = ArrayList<WordEntity>(batchSize)

        suspend fun emitWord(word: WordEntity?) {
            if (word == null) return
            batch.add(word)
            if (batch.size >= batchSize) {
                onBatch(ArrayList(batch))
                batch.clear()
            }
        }

        JsonReader(InputStreamReader(inputStream, Charsets.UTF_8)).use { reader ->
            reader.isLenient = true
            when (reader.peek()) {
                JsonToken.BEGIN_ARRAY -> {
                    reader.beginArray()
                    while (reader.hasNext()) {
                        if (reader.peek() == JsonToken.BEGIN_OBJECT) {
                            emitWord(readWordObject(reader, isCustomOrImported))
                        } else {
                            reader.skipValue()
                        }
                    }
                    reader.endArray()
                }
                JsonToken.BEGIN_OBJECT -> {
                    parseRootObject(reader, isCustomOrImported, ::emitWord)
                }
                else -> reader.skipValue()
            }
        }

        if (batch.isNotEmpty()) {
            onBatch(batch)
        }
    }

    private suspend fun parseRootObject(
        reader: JsonReader,
        isCustomOrImported: Boolean,
        emitWord: suspend (WordEntity?) -> Unit
    ) {
        reader.beginObject()
        var foundWrapperArray = false
        val singleFields = HashMap<String, Any?>()

        while (reader.hasNext()) {
            val name = reader.nextName()
            if ((name == "words" || name == "data") && reader.peek() == JsonToken.BEGIN_ARRAY) {
                foundWrapperArray = true
                reader.beginArray()
                while (reader.hasNext()) {
                    if (reader.peek() == JsonToken.BEGIN_OBJECT) {
                        emitWord(readWordObject(reader, isCustomOrImported))
                    } else {
                        reader.skipValue()
                    }
                }
                reader.endArray()
            } else if (!foundWrapperArray) {
                when (name) {
                    "examples" -> singleFields["examples"] = readExamplesArray(reader)
                    else -> singleFields[name] = readScalarAsString(reader)
                }
            } else {
                reader.skipValue()
            }
        }
        reader.endObject()

        if (!foundWrapperArray && singleFields.isNotEmpty()) {
            emitWord(buildWordEntityFromFields(singleFields, isCustomOrImported))
        }
    }

    private fun readWordObject(reader: JsonReader, isCustomOrImported: Boolean): WordEntity? {
        val fields = HashMap<String, Any?>(12)
        reader.beginObject()
        while (reader.hasNext()) {
            val name = reader.nextName()
            when (name) {
                "examples" -> fields["examples"] = readExamplesArray(reader)
                else -> fields[name] = readScalarAsString(reader)
            }
        }
        reader.endObject()
        return buildWordEntityFromFields(fields, isCustomOrImported)
    }

    @Suppress("UNCHECKED_CAST")
    private fun buildWordEntityFromFields(
        fields: Map<String, Any?>,
        isCustomOrImported: Boolean
    ): WordEntity? {
        fun str(key: String): String = (fields[key] as? String)?.trim().orEmpty()

        val simplified = str("simplified")
        val russian = str("russianTranslation")
            .ifBlank { str("russian") }
            .ifBlank { str("translation") }
        if (simplified.isBlank() || russian.isBlank()) return null

        val traditional = str("traditional").ifBlank { simplified }
        val pinyin = str("pinyin")
        val pinyinNumeric = str("pinyinNumeric").ifBlank { pinyin }
        val hskRaw = str("hskLevel").ifBlank { str("hsk") }
        val hsk = HskLevel.fromString(hskRaw)
        val pos = str("partOfSpeech")
            .ifBlank { str("pos") }
            .ifBlank { "слово" }
        val measure = str("measureWord").ifBlank { null }
        val detailed = str("detailedMeaning").ifBlank { russian }
        val id = str("id").ifBlank {
            "imp_${simplified}_${pinyin.hashCode()}_${UUID.randomUUID().toString().take(6)}"
        }
        val examplesList = (fields["examples"] as? List<ExampleSentence>).orEmpty()

        return WordEntity(
            id = id,
            simplified = simplified,
            traditional = traditional,
            pinyin = pinyin,
            pinyinSearch = SearchNormalizer.normalizePinyin(pinyin),
            pinyinNumeric = pinyinNumeric,
            hskLevel = hsk,
            partOfSpeech = pos,
            measureWord = measure,
            russianTranslation = russian,
            russianSearch = SearchNormalizer.normalizeRussian("$russian $detailed"),
            detailedMeaning = detailed,
            examplesJson = ExampleJsonCodec.encode(examplesList),
            isCustomOrImported = isCustomOrImported
        )
    }

    private fun readExamplesArray(reader: JsonReader): List<ExampleSentence> {
        if (reader.peek() != JsonToken.BEGIN_ARRAY) {
            reader.skipValue()
            return emptyList()
        }
        val examples = ArrayList<ExampleSentence>(3)
        reader.beginArray()
        while (reader.hasNext()) {
            if (reader.peek() != JsonToken.BEGIN_OBJECT) {
                reader.skipValue()
                continue
            }
            var zh = ""
            var pinyin = ""
            var ru = ""
            var contextTag = ""
            reader.beginObject()
            while (reader.hasNext()) {
                when (reader.nextName()) {
                    "zh" -> zh = readScalarAsString(reader).orEmpty().trim()
                    "pinyin" -> pinyin = readScalarAsString(reader).orEmpty().trim()
                    "ru" -> ru = readScalarAsString(reader).orEmpty().trim()
                    "contextTag" -> contextTag = readScalarAsString(reader).orEmpty().trim()
                    else -> reader.skipValue()
                }
            }
            reader.endObject()
            if (zh.isNotBlank() && ru.isNotBlank()) {
                examples.add(
                    ExampleSentence(
                        zh = zh,
                        pinyin = pinyin,
                        ru = ru,
                        contextTag = contextTag.ifBlank { "Контекст" }
                    )
                )
            }
        }
        reader.endArray()
        return examples
    }

    private fun readScalarAsString(reader: JsonReader): String? {
        return when (reader.peek()) {
            JsonToken.NULL -> {
                reader.nextNull()
                null
            }
            JsonToken.STRING -> reader.nextString()
            JsonToken.NUMBER -> reader.nextString()
            JsonToken.BOOLEAN -> reader.nextBoolean().toString()
            else -> {
                reader.skipValue()
                null
            }
        }
    }

    fun parseWordsFromJson(jsonText: String, isCustomOrImported: Boolean): List<WordEntity> {
        val trimmed = jsonText.trim()
        if (trimmed.isEmpty()) return emptyList()
        val collected = mutableListOf<WordEntity>()
        runBlocking {
            ByteArrayInputStream(trimmed.toByteArray(Charsets.UTF_8)).use { stream ->
                streamWordsFromJson(stream, isCustomOrImported = isCustomOrImported) { batch ->
                    collected.addAll(batch)
                }
            }
        }
        return collected
    }

    /**
     * Supports flexible CSV:
     * Header optional: simplified,pinyin,hskLevel,russianTranslation,partOfSpeech,traditional,measureWord,detailedMeaning
     * Delimiters: comma or semicolon or tab.
     */
    fun parseWordsFromCsv(inputStream: InputStream): List<WordEntity> {
        val reader = BufferedReader(InputStreamReader(inputStream, Charsets.UTF_8))
        val lines = reader.readLines().filter { it.isNotBlank() }
        if (lines.isEmpty()) return emptyList()

        val firstLine = lines.first().trimStart('\uFEFF')
        val delimiter = when {
            firstLine.contains('\t') -> '\t'
            firstLine.count { it == ';' } >= firstLine.count { it == ',' } && firstLine.contains(';') -> ';'
            else -> ','
        }

        val hasHeader = firstLine.lowercase().let {
            it.contains("simplified") || it.contains("pinyin") || it.contains("russian")
        }
        val dataLines = if (hasHeader) lines.drop(1) else lines

        val result = mutableListOf<WordEntity>()
        for (rawLine in dataLines) {
            val cols = parseCsvLine(rawLine, delimiter)
            if (cols.size < 3) continue
            val simplified = cols[0].trim()
            val pinyin = cols[1].trim()
            val third = cols[2].trim()
            val hasHskCol = cols.size >= 4 && (
                third.uppercase().contains("HSK") ||
                    third.toIntOrNull() in 1..9 ||
                    third.uppercase() == "EXTRA"
                )
            val hsk = if (hasHskCol) HskLevel.fromString(third) else HskLevel.EXTRA
            val russian = (if (hasHskCol) cols.getOrNull(3) else third)?.trim().orEmpty()
            if (simplified.isBlank() || russian.isBlank()) continue

            val pos = (if (hasHskCol) cols.getOrNull(4) else cols.getOrNull(3))?.trim()?.ifBlank { "слово" } ?: "слово"
            val traditional = (if (hasHskCol) cols.getOrNull(5) else cols.getOrNull(4))?.trim()?.ifBlank { simplified } ?: simplified
            val measure = (if (hasHskCol) cols.getOrNull(6) else cols.getOrNull(5))?.trim()?.ifBlank { null }
            val detailed = (if (hasHskCol) cols.getOrNull(7) else cols.getOrNull(6))?.trim()?.ifBlank { russian } ?: russian

            val examples = mutableListOf<ExampleSentence>()
            val exZh = (if (hasHskCol) cols.getOrNull(8) else cols.getOrNull(7))?.trim().orEmpty()
            val exPinyin = (if (hasHskCol) cols.getOrNull(9) else cols.getOrNull(8))?.trim().orEmpty()
            val exRu = (if (hasHskCol) cols.getOrNull(10) else cols.getOrNull(9))?.trim().orEmpty()
            if (exZh.isNotBlank() && exRu.isNotBlank()) {
                examples.add(ExampleSentence(exZh, exPinyin, exRu, "Импорт"))
            }

            result.add(
                WordEntity(
                    id = "csv_${simplified}_${pinyin.hashCode()}_${UUID.randomUUID().toString().take(6)}",
                    simplified = simplified,
                    traditional = traditional,
                    pinyin = pinyin,
                    pinyinSearch = SearchNormalizer.normalizePinyin(pinyin),
                    pinyinNumeric = pinyin,
                    hskLevel = hsk,
                    partOfSpeech = pos,
                    measureWord = measure,
                    russianTranslation = russian,
                    russianSearch = SearchNormalizer.normalizeRussian("$russian $detailed"),
                    detailedMeaning = detailed,
                    examplesJson = ExampleJsonCodec.encode(examples),
                    isCustomOrImported = true
                )
            )
        }
        return result
    }

    private fun parseCsvLine(line: String, delimiter: Char): List<String> {
        val tokens = mutableListOf<String>()
        val sb = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                ch == '"' -> {
                    if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                        sb.append('"')
                        i++
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                ch == delimiter && !inQuotes -> {
                    tokens.add(sb.toString())
                    sb.clear()
                }
                else -> sb.append(ch)
            }
            i++
        }
        tokens.add(sb.toString())
        return tokens
    }
}
