package com.example.audio

import android.content.Context
import android.speech.tts.TextToSpeech
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import java.util.Locale

class ChineseSpeechManager(context: Context) {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    @Volatile
    private var tts: TextToSpeech? = null

    @Volatile
    private var isReady: Boolean = false

    @Volatile
    private var isChineseAvailable: Boolean = false

    init {
        try {
            tts = TextToSpeech(appContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    val engine = tts
                    val zhLocale = Locale.SIMPLIFIED_CHINESE
                    val res = engine?.setLanguage(zhLocale)
                    isReady = true
                    isChineseAvailable = res != TextToSpeech.LANG_MISSING_DATA &&
                        res != TextToSpeech.LANG_NOT_SUPPORTED
                } else {
                    isReady = false
                    isChineseAvailable = false
                }
            }
        } catch (_: Exception) {
            isReady = false
            isChineseAvailable = false
        }
    }

    fun speak(text: String, rate: Float = 1.0f) {
        val clean = text.trim()
        if (clean.isEmpty()) return

        val engine = tts
        if (engine == null || !isReady || !isChineseAvailable) {
            emitMissingVoiceMessage()
            return
        }

        try {
            engine.setSpeechRate(rate.coerceIn(0.5f, 1.5f))
            val result = engine.speak(
                clean,
                TextToSpeech.QUEUE_FLUSH,
                null,
                "libai_${System.currentTimeMillis()}"
            )
            if (result == TextToSpeech.ERROR) {
                emitMissingVoiceMessage()
            }
        } catch (_: Exception) {
            emitMissingVoiceMessage()
        }
    }

    private fun emitMissingVoiceMessage() {
        scope.launch {
            _messages.emit(
                "Для озвучки на устройстве требуется голосовой пакет китайского языка (zh-CN)"
            )
        }
    }

    fun shutdown() {
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Exception) {
        } finally {
            tts = null
            isReady = false
        }
    }
}
