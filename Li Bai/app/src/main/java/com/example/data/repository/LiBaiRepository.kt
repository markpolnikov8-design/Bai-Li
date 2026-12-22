package com.example.data.repository

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.example.data.local.LiBaiDao
import com.example.data.local.LiBaiDatabase
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.ListWordCrossRef
import com.example.data.local.entity.WordEntity
import com.example.data.local.entity.WordListEntity
import com.example.data.local.entity.WordListSummary
import com.example.data.local.entity.WordSummary
import com.example.data.local.entity.WordWithMastery
import com.example.data.model.HskLevel
import com.example.data.model.ReviewQuality
import com.example.data.model.SearchNormalizer
import com.example.data.model.SpacedRepetitionScheduler
import com.example.data.model.SrsScheduleResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.util.Calendar
import java.util.zip.GZIPInputStream

sealed interface SeedingState {
    data object Loading : SeedingState
    data object Ready : SeedingState
}

class LiBaiRepository(
    private val context: Context,
    private val database: LiBaiDatabase,
    private val dao: LiBaiDao
) {

    private val _seedingState = MutableStateFlow<SeedingState>(SeedingState.Loading)
    val seedingState: StateFlow<SeedingState> = _seedingState.asStateFlow()

    suspend fun ensureSeeded() {
        if (_seedingState.value == SeedingState.Ready && dao.getWordCount() > 0) return
        _seedingState.value = SeedingState.Loading
        try {
            withContext(Dispatchers.IO) {
                LexiconJsonCodec.seedIfNeeded(context, database, dao)
            }
        } finally {
            _seedingState.value = SeedingState.Ready
        }
    }

    fun observeWordCount(): Flow<Int> = dao.observeWordCount()

    fun observeWordCountByHsk(level: HskLevel?): Flow<Int> =
        if (level == null) dao.observeWordCount() else dao.observeWordCountByHsk(level)

    fun observeWordSummaries(level: HskLevel?, limit: Int = 200): Flow<List<WordSummary>> =
        if (level == null) {
            dao.observeWordSummaries(limit = limit)
        } else {
            dao.observeWordSummariesByHsk(level = level, limit = limit)
        }

    fun searchWordSummaries(
        query: String,
        level: HskLevel? = null,
        limit: Int = 80
    ): Flow<List<WordSummary>> {
        val raw = query.trim()
        val normPinyin = SearchNormalizer.normalizePinyin(raw)
        val normPinyinU = SearchNormalizer.normalizePinyinWithUFallback(raw)
        val normRu = SearchNormalizer.normalizeRussian(raw)
        return if (level == null) {
            dao.searchWordSummaries(
                rawQuery = raw,
                normalizedPinyin = normPinyin,
                normalizedPinyinU = normPinyinU,
                normalizedRu = normRu,
                limit = limit
            )
        } else {
            dao.searchWordSummariesByHsk(
                rawQuery = raw,
                normalizedPinyin = normPinyin,
                normalizedPinyinU = normPinyinU,
                normalizedRu = normRu,
                level = level,
                limit = limit
            )
        }
    }

    fun observeWordById(wordId: String): Flow<WordEntity?> = dao.observeWordById(wordId)

    suspend fun getWordById(wordId: String): WordEntity? = withContext(Dispatchers.IO) {
        dao.getWordById(wordId)
    }

    fun observeCategories(): Flow<List<CategoryEntity>> = dao.observeCategories()

    fun observeWordListSummaries(): Flow<List<WordListSummary>> = dao.observeWordListSummaries()

    fun observeWordList(listId: Long): Flow<WordListEntity?> = dao.observeWordList(listId)

    fun observeWordsInList(listId: Long): Flow<List<WordWithMastery>> = dao.observeWordsInList(listId)

    fun observeListIdsForWord(wordId: String): Flow<List<Long>> = dao.observeListIdsForWord(wordId)

    suspend fun createCategory(name: String, description: String = ""): Long =
        withContext(Dispatchers.IO) {
            dao.insertCategory(
                CategoryEntity(
                    name = name.trim(),
                    description = description.trim()
                )
            )
        }

    suspend fun renameCategory(category: CategoryEntity, newName: String) =
        withContext(Dispatchers.IO) {
            dao.updateCategory(category.copy(name = newName.trim()))
        }

    suspend fun deleteCategory(categoryId: Long) = withContext(Dispatchers.IO) {
        dao.deleteCategoryById(categoryId)
    }

    suspend fun createWordList(
        title: String,
        description: String = "",
        categoryId: Long? = null
    ): Long = withContext(Dispatchers.IO) {
        dao.insertWordList(
            WordListEntity(
                title = title.trim(),
                description = description.trim(),
                categoryId = categoryId
            )
        )
    }

    suspend fun updateWordList(list: WordListEntity, newTitle: String, newCategoryId: Long?) =
        withContext(Dispatchers.IO) {
            dao.updateWordList(list.copy(title = newTitle.trim(), categoryId = newCategoryId))
        }

    suspend fun deleteWordList(listId: Long) = withContext(Dispatchers.IO) {
        dao.deleteWordListById(listId)
    }

    suspend fun toggleWordInList(wordId: String, listId: Long, shouldBeInList: Boolean) =
        withContext(Dispatchers.IO) {
            if (shouldBeInList) {
                dao.addWordToList(ListWordCrossRef(listId = listId, wordId = wordId))
            } else {
                dao.removeWordFromList(listId = listId, wordId = wordId)
            }
        }

    suspend fun addWordsToList(listId: Long, wordIds: List<String>) = withContext(Dispatchers.IO) {
        val refs = wordIds.map { ListWordCrossRef(listId = listId, wordId = it) }
        dao.addWordsToList(refs)
    }

    fun observeDueWordsCount(): Flow<Int> =
        dao.observeDueWordsCount(SpacedRepetitionScheduler.endOfTodayMillis())

    suspend fun loadStudyWords(
        listId: Long?,
        categoryId: Long?,
        dueOnly: Boolean = false
    ): List<WordWithMastery> = withContext(Dispatchers.IO) {
        val cutoff = SpacedRepetitionScheduler.endOfTodayMillis()
        when {
            dueOnly -> dao.getDueWordsSnapshot(cutoff)
            listId != null && listId > 0L -> dao.getWordsInListSnapshot(listId, cutoff)
            categoryId != null && categoryId > 0L -> dao.getWordsInCategorySnapshot(categoryId, cutoff)
            else -> emptyList()
        }
    }

    suspend fun recordSpacedStudyOutcome(
        listId: Long?,
        item: WordWithMastery,
        quality: ReviewQuality
    ): SrsScheduleResult = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val schedule = SpacedRepetitionScheduler.schedule(
            currentIntervalDays = item.intervalDays,
            currentEaseFactor = item.easeFactor,
            currentMasteryLevel = item.masteryLevel,
            quality = quality,
            nowMillis = now
        )
        val delta = if (quality != ReviewQuality.AGAIN) 1 else 0
        if (listId != null && listId > 0L) {
            dao.updateSpacedReview(
                listId = listId,
                wordId = item.word.id,
                masteryLevel = schedule.masteryLevel,
                correctDelta = delta,
                reviewedAt = now,
                nextReviewAt = schedule.nextReviewAt,
                intervalDays = schedule.intervalDays,
                easeFactor = schedule.easeFactor
            )
        } else {
            dao.updateSpacedReviewAcrossLists(
                wordId = item.word.id,
                masteryLevel = schedule.masteryLevel,
                correctDelta = delta,
                reviewedAt = now,
                nextReviewAt = schedule.nextReviewAt,
                intervalDays = schedule.intervalDays,
                easeFactor = schedule.easeFactor
            )
        }
        schedule
    }

    /**
     * Picks [count] distractor words for quizzes & cloze tests.
     * Prioritizes other words in the active list; if the list has fewer than 4 words,
     * supplements from the built-in archive matching closest HSK level and part of speech.
     */
    suspend fun pickDistractors(
        target: WordEntity,
        listPool: List<WordEntity>,
        count: Int = 3
    ): List<WordEntity> = withContext(Dispatchers.IO) {
        val fromList = listPool
            .filter { it.id != target.id && it.simplified != target.simplified }
            .shuffled()
            .take(count)

        if (fromList.size >= count) return@withContext fromList

        val needed = count - fromList.size
        val excludedIds = (fromList.map { it.id } + target.id).distinct()

        val sameLevelCandidates = dao.getDistractorCandidatesByHsk(
            hskLevel = target.hskLevel,
            targetSimplified = target.simplified,
            excludedIds = excludedIds,
            limit = 40
        )
        val extraCandidates = if (sameLevelCandidates.size < needed * 3) {
            dao.getDistractorCandidatesFallback(
                targetSimplified = target.simplified,
                excludedIds = (excludedIds + sameLevelCandidates.map { it.id }).distinct(),
                limit = 40
            )
        } else {
            emptyList()
        }

        val picked = (sameLevelCandidates + extraCandidates)
            .sortedBy { if (it.partOfSpeech == target.partOfSpeech) 0 else 1 }
            .take(maxOf(needed * 4, 12))
            .shuffled()
            .distinctBy { it.simplified }
            .take(needed)

        (fromList + picked).take(count)
    }

    suspend fun importDictionaryFromUri(
        uri: Uri,
        contentResolver: ContentResolver,
        displayName: String?
    ): ImportResult = withContext(Dispatchers.IO) {
        val lowerName = displayName?.lowercase().orEmpty()
        val isGzip = lowerName.endsWith(".gz")
        val isCsv = lowerName.endsWith(".csv") ||
            contentResolver.getType(uri)?.contains("csv") == true

        var importedCount = 0
        val smallBatchIds = mutableListOf<String>()

        contentResolver.openInputStream(uri)?.use { rawStream ->
            val stream = if (isGzip) {
                GZIPInputStream(BufferedInputStream(rawStream, 32 * 1024))
            } else {
                BufferedInputStream(rawStream, 32 * 1024)
            }

            if (isCsv) {
                val parsedWords = LexiconJsonCodec.parseWordsFromCsv(stream)
                if (parsedWords.isNotEmpty()) {
                    database.withTransaction {
                        parsedWords.chunked(500).forEach { chunk ->
                            dao.insertWords(chunk)
                        }
                    }
                    importedCount = parsedWords.size
                    if (importedCount <= 300) {
                        smallBatchIds.addAll(parsedWords.map { it.id })
                    }
                }
            } else if (isGzip || lowerName.endsWith(".json") ||
                contentResolver.getType(uri)?.contains("json") == true
            ) {
                database.withTransaction {
                    LexiconJsonCodec.streamWordsFromJson(
                        inputStream = stream,
                        isCustomOrImported = true,
                        batchSize = 500
                    ) { chunk ->
                        dao.insertWords(chunk)
                        importedCount += chunk.size
                        if (importedCount <= 300) {
                            smallBatchIds.addAll(chunk.map { it.id })
                        } else {
                            smallBatchIds.clear()
                        }
                    }
                }
            } else {
                val text = stream.bufferedReader(Charsets.UTF_8).readText()
                val parsedWords = if (text.trimStart().startsWith("[") || text.trimStart().startsWith("{")) {
                    LexiconJsonCodec.parseWordsFromJson(text, isCustomOrImported = true)
                } else {
                    LexiconJsonCodec.parseWordsFromCsv(text.byteInputStream())
                }
                if (parsedWords.isNotEmpty()) {
                    database.withTransaction {
                        parsedWords.chunked(500).forEach { chunk ->
                            dao.insertWords(chunk)
                        }
                    }
                    importedCount = parsedWords.size
                    if (importedCount <= 300) {
                        smallBatchIds.addAll(parsedWords.map { it.id })
                    }
                }
            }
        }

        if (importedCount == 0) {
            return@withContext ImportResult(importedCount = 0, skippedCount = 0)
        }

        val listTitle = if (smallBatchIds.isNotEmpty()) {
            val title = "Импорт: ${displayName?.substringBeforeLast('.') ?: "Новый словарь"}"
            val listId = dao.insertWordList(
                WordListEntity(
                    categoryId = null,
                    title = title,
                    description = "Импортировано слов: $importedCount"
                )
            )
            dao.addWordsToList(
                smallBatchIds.map { ListWordCrossRef(listId = listId, wordId = it) }
            )
            title
        } else {
            null
        }

        ImportResult(
            importedCount = importedCount,
            skippedCount = 0,
            createdListTitle = listTitle
        )
    }

    suspend fun exportUserListsAsJson(): String = withContext(Dispatchers.IO) {
        val categories = dao.observeCategories().first()
        val lists = dao.observeWordListSummaries().first()
        val root = JSONObject()
        root.put("app", "Li Bai")
        root.put("exportedAt", System.currentTimeMillis())

        val catArray = JSONArray()
        for (cat in categories) {
            catArray.put(
                JSONObject().apply {
                    put("id", cat.id)
                    put("name", cat.name)
                    put("description", cat.description)
                }
            )
        }
        root.put("categories", catArray)

        val listsArray = JSONArray()
        val dueCutoff = SpacedRepetitionScheduler.endOfTodayMillis()
        for (list in lists) {
            val words = dao.getWordsInListSnapshot(list.id, dueCutoff)
            val wordsArr = JSONArray()
            for (item in words) {
                wordsArr.put(
                    JSONObject().apply {
                        put("id", item.word.id)
                        put("simplified", item.word.simplified)
                        put("traditional", item.word.traditional)
                        put("pinyin", item.word.pinyin)
                        put("hskLevel", item.word.hskLevel.code)
                        put("russianTranslation", item.word.russianTranslation)
                        put("masteryLevel", item.masteryLevel)
                    }
                )
            }
            listsArray.put(
                JSONObject().apply {
                    put("title", list.title)
                    put("categoryName", list.categoryName ?: "")
                    put("description", list.description)
                    put("words", wordsArr)
                }
            )
        }
        root.put("lists", listsArray)
        root.toString(2)
    }

    suspend fun loadWordOfTheDay(): WordEntity? = withContext(Dispatchers.IO) {
        val cal = Calendar.getInstance()
        val daySeed = cal.get(Calendar.YEAR) * 366 + cal.get(Calendar.DAY_OF_YEAR)
        val poeticCount = dao.getPoeticPoolCount()
        if (poeticCount > 0) {
            return@withContext dao.getPoeticWordAtOffset(daySeed % poeticCount)
        }
        val total = dao.getWordCount()
        if (total > 0) dao.getWordAtOffset(daySeed % total) else null
    }
}
