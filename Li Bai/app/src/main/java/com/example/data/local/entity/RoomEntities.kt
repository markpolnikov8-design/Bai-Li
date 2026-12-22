package com.example.data.local.entity

import androidx.annotation.Keep
import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.data.model.ExampleJsonCodec
import com.example.data.model.ExampleSentence
import com.example.data.model.HskLevel
import com.example.data.model.MasteryStatus

@Keep
@Entity(
    tableName = "words",
    indices = [
        Index(value = ["simplified"]),
        Index(value = ["pinyinSearch"]),
        Index(value = ["russianSearch"]),
        Index(value = ["hskLevel"])
    ]
)
data class WordEntity(
    @PrimaryKey val id: String,
    val simplified: String,
    val traditional: String,
    val pinyin: String,
    val pinyinSearch: String,
    val pinyinNumeric: String,
    val hskLevel: HskLevel,
    val partOfSpeech: String,
    val measureWord: String? = null,
    val russianTranslation: String,
    val russianSearch: String,
    val detailedMeaning: String,
    val examplesJson: String,
    val isCustomOrImported: Boolean = false
) {
    val examples: List<ExampleSentence>
        get() = ExampleJsonCodec.decode(examplesJson)
}

/**
 * Lightweight projection for high-speed search results and HSK Archive scrolling
 * without allocating heavy [detailedMeaning] or [examplesJson] blobs.
 */
@Keep
data class WordSummary(
    val id: String,
    val simplified: String,
    val traditional: String,
    val pinyin: String,
    val hskLevel: HskLevel,
    val partOfSpeech: String,
    val russianTranslation: String
)

@Keep
@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String = "",
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

@Keep
@Entity(
    tableName = "word_lists",
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index(value = ["categoryId"])]
)
data class WordListEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val categoryId: Long? = null,
    val title: String,
    val description: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Keep
@Entity(
    tableName = "list_word_cross_ref",
    primaryKeys = ["listId", "wordId"],
    foreignKeys = [
        ForeignKey(
            entity = WordListEntity::class,
            parentColumns = ["id"],
            childColumns = ["listId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = WordEntity::class,
            parentColumns = ["id"],
            childColumns = ["wordId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["listId"]),
        Index(value = ["wordId"])
    ]
)
data class ListWordCrossRef(
    val listId: Long,
    val wordId: String,
    val addedAt: Long = System.currentTimeMillis(),
    val masteryLevel: Int = 0,
    val correctCount: Int = 0,
    val attemptCount: Int = 0,
    val lastReviewedAt: Long? = null,
    val nextReviewAt: Long = 0L,
    val intervalDays: Float = 0f,
    val easeFactor: Float = 2.5f
)

@Keep
data class WordWithMastery(
    @Embedded val word: WordEntity,
    @ColumnInfo(name = "listId") val listId: Long,
    @ColumnInfo(name = "addedAt") val addedAt: Long,
    @ColumnInfo(name = "masteryLevel") val masteryLevel: Int,
    @ColumnInfo(name = "correctCount") val correctCount: Int,
    @ColumnInfo(name = "attemptCount") val attemptCount: Int,
    @ColumnInfo(name = "lastReviewedAt") val lastReviewedAt: Long?,
    @ColumnInfo(name = "nextReviewAt") val nextReviewAt: Long = 0L,
    @ColumnInfo(name = "intervalDays") val intervalDays: Float = 0f,
    @ColumnInfo(name = "easeFactor") val easeFactor: Float = 2.5f
) {
    val masteryStatus: MasteryStatus
        get() = MasteryStatus.fromLevel(masteryLevel)
}

@Keep
data class WordListSummary(
    val id: Long,
    val categoryId: Long?,
    val categoryName: String?,
    val title: String,
    val description: String,
    val createdAt: Long,
    val totalWords: Int,
    val masteredWords: Int,
    val learningWords: Int
)
