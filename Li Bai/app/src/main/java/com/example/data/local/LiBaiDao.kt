package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.TypeConverter
import androidx.room.Update
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.ListWordCrossRef
import com.example.data.local.entity.WordEntity
import com.example.data.local.entity.WordListEntity
import com.example.data.local.entity.WordListSummary
import com.example.data.local.entity.WordSummary
import com.example.data.local.entity.WordWithMastery
import com.example.data.model.HskLevel
import kotlinx.coroutines.flow.Flow

class LiBaiTypeConverters {
    @TypeConverter
    fun fromHskLevel(level: HskLevel): String = level.code

    @TypeConverter
    fun toHskLevel(code: String): HskLevel = HskLevel.fromString(code)
}

@Dao
interface LiBaiDao {

    // ---- Words ----
    @Query("SELECT COUNT(*) FROM words")
    fun observeWordCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM words WHERE hskLevel = :level")
    fun observeWordCountByHsk(level: HskLevel): Flow<Int>

    @Query("SELECT COUNT(*) FROM words")
    suspend fun getWordCount(): Int

    @Query(
        """
        SELECT id, simplified, traditional, pinyin, hskLevel, partOfSpeech, russianTranslation
        FROM words
        ORDER BY hskLevel ASC, simplified ASC
        LIMIT :limit
        """
    )
    fun observeWordSummaries(limit: Int = 200): Flow<List<WordSummary>>

    @Query(
        """
        SELECT id, simplified, traditional, pinyin, hskLevel, partOfSpeech, russianTranslation
        FROM words
        WHERE hskLevel = :level
        ORDER BY simplified ASC
        LIMIT :limit
        """
    )
    fun observeWordSummariesByHsk(level: HskLevel, limit: Int = 200): Flow<List<WordSummary>>

    @Query(
        """
        SELECT id, simplified, traditional, pinyin, hskLevel, partOfSpeech, russianTranslation
        FROM words
        WHERE simplified LIKE '%' || :rawQuery || '%'
           OR traditional LIKE '%' || :rawQuery || '%'
           OR pinyin LIKE '%' || :rawQuery || '%'
           OR pinyinNumeric LIKE '%' || :rawQuery || '%'
           OR (:normalizedPinyin != '' AND pinyinSearch LIKE '%' || :normalizedPinyin || '%')
           OR (:normalizedPinyinU != '' AND pinyinSearch LIKE '%' || :normalizedPinyinU || '%')
           OR (:normalizedRu != '' AND russianSearch LIKE '%' || :normalizedRu || '%')
        ORDER BY
            CASE
                WHEN simplified = :rawQuery OR traditional = :rawQuery THEN 0
                WHEN pinyinSearch = :normalizedPinyin THEN 1
                WHEN russianSearch LIKE :normalizedRu || '%' THEN 2
                ELSE 3
            END,
            hskLevel ASC,
            simplified ASC
        LIMIT :limit
        """
    )
    fun searchWordSummaries(
        rawQuery: String,
        normalizedPinyin: String,
        normalizedPinyinU: String,
        normalizedRu: String,
        limit: Int = 80
    ): Flow<List<WordSummary>>

    @Query(
        """
        SELECT id, simplified, traditional, pinyin, hskLevel, partOfSpeech, russianTranslation
        FROM words
        WHERE hskLevel = :level
          AND (
               simplified LIKE '%' || :rawQuery || '%'
            OR traditional LIKE '%' || :rawQuery || '%'
            OR pinyin LIKE '%' || :rawQuery || '%'
            OR pinyinNumeric LIKE '%' || :rawQuery || '%'
            OR (:normalizedPinyin != '' AND pinyinSearch LIKE '%' || :normalizedPinyin || '%')
            OR (:normalizedPinyinU != '' AND pinyinSearch LIKE '%' || :normalizedPinyinU || '%')
            OR (:normalizedRu != '' AND russianSearch LIKE '%' || :normalizedRu || '%')
          )
        ORDER BY
            CASE
                WHEN simplified = :rawQuery OR traditional = :rawQuery THEN 0
                WHEN pinyinSearch = :normalizedPinyin THEN 1
                WHEN russianSearch LIKE :normalizedRu || '%' THEN 2
                ELSE 3
            END,
            simplified ASC
        LIMIT :limit
        """
    )
    fun searchWordSummariesByHsk(
        rawQuery: String,
        normalizedPinyin: String,
        normalizedPinyinU: String,
        normalizedRu: String,
        level: HskLevel,
        limit: Int = 80
    ): Flow<List<WordSummary>>

    @Query("SELECT * FROM words WHERE id = :wordId LIMIT 1")
    suspend fun getWordById(wordId: String): WordEntity?

    @Query("SELECT * FROM words WHERE id = :wordId LIMIT 1")
    fun observeWordById(wordId: String): Flow<WordEntity?>

    @Query("SELECT COUNT(*) FROM words WHERE hskLevel IN ('HSK_4', 'HSK_5', 'HSK_6', 'HSK_7_9')")
    suspend fun getPoeticPoolCount(): Int

    @Query("SELECT * FROM words WHERE hskLevel IN ('HSK_4', 'HSK_5', 'HSK_6', 'HSK_7_9') ORDER BY id ASC LIMIT 1 OFFSET :offset")
    suspend fun getPoeticWordAtOffset(offset: Int): WordEntity?

    @Query("SELECT * FROM words ORDER BY id ASC LIMIT 1 OFFSET :offset")
    suspend fun getWordAtOffset(offset: Int): WordEntity?

    @Query(
        """
        SELECT * FROM words
        WHERE hskLevel = :hskLevel
          AND simplified != :targetSimplified
          AND id NOT IN (:excludedIds)
        LIMIT :limit
        """
    )
    suspend fun getDistractorCandidatesByHsk(
        hskLevel: HskLevel,
        targetSimplified: String,
        excludedIds: List<String>,
        limit: Int = 40
    ): List<WordEntity>

    @Query(
        """
        SELECT * FROM words
        WHERE simplified != :targetSimplified
          AND id NOT IN (:excludedIds)
        LIMIT :limit
        """
    )
    suspend fun getDistractorCandidatesFallback(
        targetSimplified: String,
        excludedIds: List<String>,
        limit: Int = 40
    ): List<WordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWords(words: List<WordEntity>)

    // ---- Categories ----
    @Query("SELECT * FROM categories ORDER BY sortOrder ASC, createdAt ASC")
    fun observeCategories(): Flow<List<CategoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategory(category: CategoryEntity): Long

    @Update
    suspend fun updateCategory(category: CategoryEntity)

    @Query("DELETE FROM categories WHERE id = :categoryId")
    suspend fun deleteCategoryById(categoryId: Long)

    // ---- Word Lists ----
    @Query(
        """
        SELECT wl.id AS id,
               wl.categoryId AS categoryId,
               c.name AS categoryName,
               wl.title AS title,
               wl.description AS description,
               wl.createdAt AS createdAt,
               COUNT(lwc.wordId) AS totalWords,
               SUM(CASE WHEN lwc.masteryLevel >= 3 THEN 1 ELSE 0 END) AS masteredWords,
               SUM(CASE WHEN lwc.masteryLevel IN (1, 2) THEN 1 ELSE 0 END) AS learningWords
        FROM word_lists wl
        LEFT JOIN categories c ON wl.categoryId = c.id
        LEFT JOIN list_word_cross_ref lwc ON wl.id = lwc.listId
        GROUP BY wl.id
        ORDER BY wl.createdAt ASC
        """
    )
    fun observeWordListSummaries(): Flow<List<WordListSummary>>

    @Query("SELECT * FROM word_lists WHERE id = :listId LIMIT 1")
    fun observeWordList(listId: Long): Flow<WordListEntity?>

    @Query("SELECT * FROM word_lists WHERE categoryId = :categoryId")
    suspend fun getWordListsByCategory(categoryId: Long): List<WordListEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWordList(wordList: WordListEntity): Long

    @Update
    suspend fun updateWordList(wordList: WordListEntity)

    @Query("DELETE FROM word_lists WHERE id = :listId")
    suspend fun deleteWordListById(listId: Long)

    // ---- List <-> Word CrossRefs ----
    @Query(
        """
        SELECT w.*, lwc.listId AS listId, lwc.addedAt AS addedAt,
               lwc.masteryLevel AS masteryLevel, lwc.correctCount AS correctCount,
               lwc.attemptCount AS attemptCount, lwc.lastReviewedAt AS lastReviewedAt,
               lwc.nextReviewAt AS nextReviewAt, lwc.intervalDays AS intervalDays,
               lwc.easeFactor AS easeFactor
        FROM words w
        INNER JOIN list_word_cross_ref lwc ON w.id = lwc.wordId
        WHERE lwc.listId = :listId
        ORDER BY lwc.addedAt DESC
        """
    )
    fun observeWordsInList(listId: Long): Flow<List<WordWithMastery>>

    @Query(
        """
        SELECT w.*, lwc.listId AS listId, lwc.addedAt AS addedAt,
               lwc.masteryLevel AS masteryLevel, lwc.correctCount AS correctCount,
               lwc.attemptCount AS attemptCount, lwc.lastReviewedAt AS lastReviewedAt,
               lwc.nextReviewAt AS nextReviewAt, lwc.intervalDays AS intervalDays,
               lwc.easeFactor AS easeFactor
        FROM words w
        INNER JOIN list_word_cross_ref lwc ON w.id = lwc.wordId
        WHERE lwc.listId = :listId
        ORDER BY CASE WHEN lwc.nextReviewAt <= :dueCutoffMillis THEN 0 ELSE 1 END,
                 lwc.nextReviewAt ASC,
                 lwc.masteryLevel ASC,
                 lwc.addedAt ASC
        """
    )
    suspend fun getWordsInListSnapshot(listId: Long, dueCutoffMillis: Long): List<WordWithMastery>

    @Query(
        """
        SELECT w.*, lwc.listId AS listId, lwc.addedAt AS addedAt,
               lwc.masteryLevel AS masteryLevel, lwc.correctCount AS correctCount,
               lwc.attemptCount AS attemptCount, lwc.lastReviewedAt AS lastReviewedAt,
               lwc.nextReviewAt AS nextReviewAt, lwc.intervalDays AS intervalDays,
               lwc.easeFactor AS easeFactor
        FROM words w
        INNER JOIN list_word_cross_ref lwc ON w.id = lwc.wordId
        INNER JOIN word_lists wl ON lwc.listId = wl.id
        WHERE wl.categoryId = :categoryId
        GROUP BY w.id
        ORDER BY CASE WHEN MIN(lwc.nextReviewAt) <= :dueCutoffMillis THEN 0 ELSE 1 END,
                 MIN(lwc.nextReviewAt) ASC,
                 MIN(lwc.masteryLevel) ASC,
                 w.hskLevel ASC
        """
    )
    suspend fun getWordsInCategorySnapshot(categoryId: Long, dueCutoffMillis: Long): List<WordWithMastery>

    @Query(
        """
        SELECT COUNT(DISTINCT wordId) FROM list_word_cross_ref
        WHERE nextReviewAt <= :dueCutoffMillis
        """
    )
    fun observeDueWordsCount(dueCutoffMillis: Long): Flow<Int>

    @Query(
        """
        SELECT w.*, lwc.listId AS listId, lwc.addedAt AS addedAt,
               lwc.masteryLevel AS masteryLevel, lwc.correctCount AS correctCount,
               lwc.attemptCount AS attemptCount, lwc.lastReviewedAt AS lastReviewedAt,
               lwc.nextReviewAt AS nextReviewAt, lwc.intervalDays AS intervalDays,
               lwc.easeFactor AS easeFactor
        FROM words w
        INNER JOIN list_word_cross_ref lwc ON w.id = lwc.wordId
        WHERE lwc.nextReviewAt <= :dueCutoffMillis
        GROUP BY w.id
        ORDER BY MIN(lwc.nextReviewAt) ASC, MIN(lwc.masteryLevel) ASC, lwc.addedAt ASC
        """
    )
    suspend fun getDueWordsSnapshot(dueCutoffMillis: Long): List<WordWithMastery>

    @Query("SELECT listId FROM list_word_cross_ref WHERE wordId = :wordId")
    fun observeListIdsForWord(wordId: String): Flow<List<Long>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addWordToList(crossRef: ListWordCrossRef)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addWordsToList(crossRefs: List<ListWordCrossRef>)

    @Query("DELETE FROM list_word_cross_ref WHERE listId = :listId AND wordId = :wordId")
    suspend fun removeWordFromList(listId: Long, wordId: String)

    @Query(
        """
        UPDATE list_word_cross_ref
        SET masteryLevel = :masteryLevel,
            correctCount = correctCount + :correctDelta,
            attemptCount = attemptCount + 1,
            lastReviewedAt = :reviewedAt,
            nextReviewAt = :nextReviewAt,
            intervalDays = :intervalDays,
            easeFactor = :easeFactor
        WHERE listId = :listId AND wordId = :wordId
        """
    )
    suspend fun updateSpacedReview(
        listId: Long,
        wordId: String,
        masteryLevel: Int,
        correctDelta: Int,
        reviewedAt: Long,
        nextReviewAt: Long,
        intervalDays: Float,
        easeFactor: Float
    )

    @Query(
        """
        UPDATE list_word_cross_ref
        SET masteryLevel = :masteryLevel,
            correctCount = correctCount + :correctDelta,
            attemptCount = attemptCount + 1,
            lastReviewedAt = :reviewedAt,
            nextReviewAt = :nextReviewAt,
            intervalDays = :intervalDays,
            easeFactor = :easeFactor
        WHERE wordId = :wordId
        """
    )
    suspend fun updateSpacedReviewAcrossLists(
        wordId: String,
        masteryLevel: Int,
        correctDelta: Int,
        reviewedAt: Long,
        nextReviewAt: Long,
        intervalDays: Float,
        easeFactor: Float
    )

    @Transaction
    suspend fun seedInitialData(
        words: List<WordEntity>,
        categories: List<CategoryEntity>,
        listsWithWordIds: List<Triple<WordListEntity, Int, List<String>>>
    ) {
        if (getWordCount() > 0) return
        insertWords(words)
        val catIdMap = mutableMapOf<Int, Long>()
        categories.forEachIndexed { index, cat ->
            val id = insertCategory(cat)
            catIdMap[index] = id
        }
        for ((listEntity, catIndex, wordIds) in listsWithWordIds) {
            val resolvedCatId = if (catIndex >= 0) catIdMap[catIndex] else null
            val listId = insertWordList(listEntity.copy(categoryId = resolvedCatId))
            val refs = wordIds.mapIndexed { idx, wId ->
                ListWordCrossRef(
                    listId = listId,
                    wordId = wId,
                    addedAt = System.currentTimeMillis() - (wordIds.size - idx) * 1000L,
                    masteryLevel = 0
                )
            }
            addWordsToList(refs)
        }
    }
}
