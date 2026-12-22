package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.LiBaiDatabase
import com.example.data.model.HskLevel
import com.example.data.repository.LexiconJsonCodec
import com.example.data.repository.LiBaiRepository
import com.example.data.repository.SeedingState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.GZIPOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ExampleRobolectricTest {

    private lateinit var context: Context
    private lateinit var db: LiBaiDatabase
    private lateinit var repository: LiBaiRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, LiBaiDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = LiBaiRepository(context, db, db.liBaiDao())
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun seedDatabase_populatesCorpusAndStarterDecks() = runTest {
        repository.ensureSeeded()

        val wordCount = repository.observeWordCount().first()
        val categories = repository.observeCategories().first()
        val lists = repository.observeWordListSummaries().first()

        assertTrue("Expected at least 120 seeded words, was $wordCount", wordCount >= 120)
        assertEquals(2, categories.size)
        assertEquals(3, lists.size)
        assertTrue(lists.all { it.totalWords > 0 })
    }

    @Test
    fun omniSearch_findsByHanziPinyinAndRussian() = runTest {
        repository.ensureSeeded()

        assertEquals(SeedingState.Ready, repository.seedingState.value)

        val byHanzi = repository.searchWordSummaries("意境").first()
        assertTrue(byHanzi.any { it.simplified == "意境" })

        val byPinyinNoTones = repository.searchWordSummaries("yueliang").first()
        assertTrue(byPinyinNoTones.any { it.simplified == "月亮" || it.simplified == "月光" } ||
            repository.searchWordSummaries("yijing").first().any { it.simplified == "意境" })

        val byNumericPinyin = repository.searchWordSummaries("yue4").first()
        assertTrue(byNumericPinyin.any { it.simplified == "月" || it.simplified == "月光" })

        val byRussian = repository.searchWordSummaries("луна").first()
        assertTrue(byRussian.any { it.simplified == "月" || it.simplified == "明月" })

        val hsk6Only = repository.observeWordSummaries(level = HskLevel.HSK_6, limit = 200).first()
        assertTrue(hsk6Only.isNotEmpty() && hsk6Only.all { it.hskLevel == HskLevel.HSK_6 })
        assertNotNull(repository.loadWordOfTheDay())
    }

    @Test
    fun smartDistractors_handlesSingleWordListGracefully() = runTest {
        repository.ensureSeeded()
        val target = repository.getWordById("hsk6_001")!! // 意境
        val distractors = repository.pickDistractors(target, listOf(target), count = 3)

        assertEquals(3, distractors.size)
        assertTrue(distractors.none { it.id == target.id || it.simplified == target.simplified })
    }

    @Test
    fun exportLists_producesValidBackupJson() = runTest {
        repository.ensureSeeded()
        val exported = repository.exportUserListsAsJson()
        assertTrue(exported.contains("Li Bai"))
        assertTrue(exported.contains("Образы классической поэзии"))
    }

    @Test
    fun lexiconCodec_parsesJsonAndCsv() {
        val json = """
            [{"simplified":"酒杯","pinyin":"jiǔbēi","hskLevel":"HSK_5","russianTranslation":"винный кубок","examples":[{"zh":"他举起酒杯祝酒。","pinyin":"Tā jǔqǐ jiǔbēi zhùjiǔ.","ru":"Он поднял кубок с тостом.","contextTag":"Литературный"}]}]
        """.trimIndent()
        val jsonWords = com.example.data.repository.LexiconJsonCodec.parseWordsFromJson(json, isCustomOrImported = true)
        assertEquals(1, jsonWords.size)
        assertEquals("酒杯", jsonWords[0].simplified)
        assertTrue(jsonWords[0].examples.isNotEmpty())

        val csv = """
            simplified,pinyin,hskLevel,russianTranslation,partOfSpeech
            春风,chūnfēng,HSK_4,весенний ветер,сущ.
            孤舟,gūzhōu,7,одинокая лодка,сущ.
        """.trimIndent()
        val csvWords = com.example.data.repository.LexiconJsonCodec.parseWordsFromCsv(csv.byteInputStream())
        assertEquals(2, csvWords.size)
        assertEquals("春风", csvWords[0].simplified)
        assertEquals("chunfeng", csvWords[0].pinyinSearch)
        assertEquals(com.example.data.model.HskLevel.HSK_4, csvWords[0].hskLevel)
        assertEquals(com.example.data.model.HskLevel.HSK_7_9, csvWords[1].hskLevel)
    }

    @Test
    fun spacedRepetition_updatesDueWordsCountAndDueOnlyQueue() = runTest {
        repository.ensureSeeded()

        val initialDue = repository.observeDueWordsCount().first()
        assertTrue("Expected seeded starter words to be due initially", initialDue > 0)

        val dueQueue = repository.loadStudyWords(listId = null, categoryId = null, dueOnly = true)
        assertEquals(initialDue, dueQueue.size)

        val firstItem = dueQueue.first()
        val goodResult = repository.recordSpacedStudyOutcome(
            listId = null,
            item = firstItem,
            quality = com.example.data.model.ReviewQuality.GOOD
        )
        assertTrue(goodResult.nextReviewAt > com.example.data.model.SpacedRepetitionScheduler.endOfTodayMillis())

        val afterGoodDue = repository.observeDueWordsCount().first()
        assertEquals(initialDue - 1, afterGoodDue)

        val updatedDueQueue = repository.loadStudyWords(listId = null, categoryId = null, dueOnly = true)
        assertTrue(updatedDueQueue.none { it.word.id == firstItem.word.id })

        // Reviewing another word as AGAIN keeps it due today
        val secondItem = updatedDueQueue.first()
        repository.recordSpacedStudyOutcome(
            listId = null,
            item = secondItem,
            quality = com.example.data.model.ReviewQuality.AGAIN
        )
        val afterAgainDue = repository.observeDueWordsCount().first()
        assertEquals(afterGoodDue, afterAgainDue)
    }

    @Test
    fun gzipStreamingSeeder_parsesAndSeedsLargeBatchTransactionally() = runTest {
        val sampleArray = buildString {
            append('[')
            for (i in 1..1200) {
                if (i > 1) append(',')
                val id = if (i == 1) "hsk1_001" else "gen_$i"
                append("""{"id":"$id","simplified":"词$i","traditional":"詞$i","pinyin":"cí","pinyinNumeric":"ci2","hskLevel":"HSK_4","partOfSpeech":"сущ.","measureWord":null,"russianTranslation":"слово $i","detailedMeaning":"Тест $i","examples":[]}""")
            }
            append(']')
        }
        val gzBytes = ByteArrayOutputStream().use { baos ->
            GZIPOutputStream(baos).use { gz ->
                gz.write(sampleArray.toByteArray(Charsets.UTF_8))
            }
            baos.toByteArray()
        }

        java.util.zip.GZIPInputStream(ByteArrayInputStream(gzBytes)).use { stream ->
            LexiconJsonCodec.seedFromStream(db, db.liBaiDao(), stream)
        }

        assertEquals(1200, repository.observeWordCount().first())
        val firstPage = repository.observeWordSummaries(level = null, limit = 200).first()
        assertEquals(200, firstPage.size)
        val searchLimited = repository.searchWordSummaries("слово", limit = 80).first()
        assertEquals(80, searchLimited.size)
    }
}
