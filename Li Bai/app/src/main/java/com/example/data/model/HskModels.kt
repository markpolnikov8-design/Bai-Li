package com.example.data.model

import androidx.annotation.Keep
import org.json.JSONArray
import org.json.JSONObject

@Keep
enum class HskLevel(
    val code: String,
    val label: String,
    val sortOrder: Int
) {
    HSK_1("HSK_1", "HSK 1", 1),
    HSK_2("HSK_2", "HSK 2", 2),
    HSK_3("HSK_3", "HSK 3", 3),
    HSK_4("HSK_4", "HSK 4", 4),
    HSK_5("HSK_5", "HSK 5", 5),
    HSK_6("HSK_6", "HSK 6", 6),
    HSK_7_9("HSK_7_9", "HSK 7–9", 7),
    EXTRA("EXTRA", "Доп.", 8);

    companion object {
        fun fromString(raw: String?): HskLevel {
            val cleaned = raw?.trim()?.uppercase()
                ?.replace(" ", "_")
                ?.replace("-", "_")
                ?.replace("–", "_")
                ?: return EXTRA
            return when (cleaned) {
                "1", "HSK1", "HSK_1" -> HSK_1
                "2", "HSK2", "HSK_2" -> HSK_2
                "3", "HSK3", "HSK_3" -> HSK_3
                "4", "HSK4", "HSK_4" -> HSK_4
                "5", "HSK5", "HSK_5" -> HSK_5
                "6", "HSK6", "HSK_6" -> HSK_6
                "7", "8", "9", "7_9", "HSK7_9", "HSK_7_9", "HSK7", "HSK8", "HSK9" -> HSK_7_9
                else -> entries.firstOrNull { it.code == cleaned } ?: EXTRA
            }
        }
    }
}

@Keep
enum class MasteryStatus(val level: Int, val label: String) {
    NEW(0, "Новое"),
    REPEAT(1, "Повторять"),
    LEARNING(2, "Изучается"),
    MASTERED(3, "Выучено");

    companion object {
        fun fromLevel(level: Int): MasteryStatus =
            entries.firstOrNull { it.level == level } ?: NEW
    }
}

@Keep
data class ExampleSentence(
    val zh: String,
    val pinyin: String,
    val ru: String,
    val contextTag: String
)

object ExampleJsonCodec {
    fun encode(examples: List<ExampleSentence>): String {
        val arr = JSONArray()
        for (ex in examples) {
            val obj = JSONObject().apply {
                put("zh", ex.zh)
                put("pinyin", ex.pinyin)
                put("ru", ex.ru)
                put("contextTag", ex.contextTag)
            }
            arr.put(obj)
        }
        return arr.toString()
    }

    fun decode(json: String): List<ExampleSentence> {
        if (json.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(json)
            List(arr.length()) { idx ->
                val obj = arr.getJSONObject(idx)
                ExampleSentence(
                    zh = obj.optString("zh", ""),
                    pinyin = obj.optString("pinyin", ""),
                    ru = obj.optString("ru", ""),
                    contextTag = obj.optString("contextTag", "Повседневный")
                )
            }.filter { it.zh.isNotBlank() }
        } catch (_: Exception) {
            emptyList()
        }
    }
}

object SearchNormalizer {
    private val toneReplacementMap = mapOf(
        'ā' to 'a', 'á' to 'a', 'ǎ' to 'a', 'à' to 'a',
        'ē' to 'e', 'é' to 'e', 'ě' to 'e', 'è' to 'e',
        'ī' to 'i', 'í' to 'i', 'ǐ' to 'i', 'ì' to 'i',
        'ō' to 'o', 'ó' to 'o', 'ǒ' to 'o', 'ò' to 'o',
        'ū' to 'u', 'ú' to 'u', 'ǔ' to 'u', 'ù' to 'u',
        'ǖ' to 'v', 'ǘ' to 'v', 'ǚ' to 'v', 'ǜ' to 'v', 'ü' to 'v'
    )

    fun normalizePinyin(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input.lowercase()) {
            val mapped = toneReplacementMap[ch]
            when {
                mapped != null -> sb.append(mapped)
                ch in 'a'..'z' -> sb.append(ch)
                // skip tone digits, spaces, apostrophes, punctuation
            }
        }
        return sb.toString()
    }

    fun normalizeRussian(input: String): String {
        return input.lowercase()
            .replace('ё', 'е')
            .trim()
    }

    fun normalizePinyinWithUFallback(input: String): String {
        return normalizePinyin(input).replace('ü', 'u').replace('v', 'u')
    }
}
