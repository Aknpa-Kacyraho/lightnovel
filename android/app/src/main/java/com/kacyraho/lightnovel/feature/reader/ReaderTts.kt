package com.kacyraho.lightnovel.feature.reader

import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.Locale

private const val TTS_CHUNK_CHARS = 3_000

/**
 * Splits chapter text into chunks that stay below the platform TTS input
 * limit, preferring sentence/newline boundaries and hard-splitting only when
 * a single sentence is still too long.
 */
internal fun speechChunks(text: String, maxChars: Int = TTS_CHUNK_CHARS): List<String> {
    val limit = maxChars.coerceAtLeast(1)
    val normalized = text.replace("\r\n", "\n").replace('\r', '\n').trim()
    if (normalized.isEmpty()) return emptyList()
    val pieces = normalized.split(Regex("(?<=[。！？!?…\\n])"))
    val out = mutableListOf<String>()
    val current = StringBuilder()
    fun flush() {
        val value = current.toString().trim()
        if (value.isNotEmpty()) out += value
        current.setLength(0)
    }
    for (raw in pieces) {
        val piece = raw.trim()
        if (piece.isEmpty()) continue
        if (piece.length > limit) {
            flush()
            var start = 0
            while (start < piece.length) {
                val end = minOf(start + limit, piece.length)
                piece.substring(start, end).trim().takeIf(String::isNotEmpty)?.let(out::add)
                start = end
            }
            continue
        }
        if (current.length + piece.length > limit) flush()
        current.append(piece)
    }
    flush()
    return out
}

class ReaderTtsController(private val context: Context) {
    private val main = Handler(Looper.getMainLooper())
    private var session = 0
    private var activeSession = ""
    private var pendingChunks = 0
    private var fallbackTried = false

    var ready by mutableStateOf(false)
        private set
    var speaking by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set

    private var engine: TextToSpeech? = null

    private val listener = TextToSpeech.OnInitListener { status ->
        main.post {
            if (status == TextToSpeech.SUCCESS) {
                ready = true
                error = null
            } else if (!fallbackTried) {
                fallbackTried = true
                val fallback = context.packageManager
                    .queryIntentServices(
                        Intent("android.intent.action.TTS_SERVICE"),
                        0,
                    )
                    .firstOrNull()
                    ?.serviceInfo
                    ?.packageName
                if (fallback != null) {
                    initEngine(fallback)
                } else {
                    error = "系统没有可用的 TTS 语音引擎"
                }
            } else {
                error = "系统 TTS 引擎不可用"
            }
        }
    }

    init {
        initEngine(null)
    }

    private fun initEngine(engineName: String?) {
        engine?.shutdown()
        engine = if (engineName == null) {
            TextToSpeech(context.applicationContext, listener)
        } else {
            TextToSpeech(context.applicationContext, listener, engineName)
        }
        engine?.setOnUtteranceProgressListener(
            object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    main.post {
                        if (utteranceId?.startsWith(activeSession) == true) {
                            speaking = true
                        }
                    }
                }

                override fun onDone(utteranceId: String?) {
                    main.post { finishChunk(utteranceId) }
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    main.post {
                        if (utteranceId?.startsWith(activeSession) == true) {
                            finishChunk(utteranceId)
                            error = "朗读失败"
                        }
                    }
                }

                override fun onError(utteranceId: String?, errorCode: Int) {
                    main.post {
                        if (utteranceId?.startsWith(activeSession) == true) {
                            finishChunk(utteranceId)
                            error = "朗读失败"
                        }
                    }
                }
            },
        )
    }

    private fun finishChunk(utteranceId: String?) {
        if (utteranceId?.startsWith(activeSession) != true) return
        pendingChunks = (pendingChunks - 1).coerceAtLeast(0)
        if (pendingChunks == 0) speaking = false
    }

    fun speak(text: String, japanese: Boolean): Boolean {
        val tts = engine
        if (!ready || tts == null) return false
        val chunks = speechChunks(text)
        if (chunks.isEmpty()) return false
        val language = if (japanese) Locale.JAPANESE else Locale.SIMPLIFIED_CHINESE
        val result = tts.setLanguage(language)
        if (result == TextToSpeech.LANG_MISSING_DATA ||
            result == TextToSpeech.LANG_NOT_SUPPORTED
        ) {
            error = if (japanese) "TTS 引擎缺少日文语音" else "TTS 引擎缺少中文语音"
            return false
        }
        tts.setSpeechRate(1.0f)
        error = null
        session++
        val currentSession = "ln-$session-"
        activeSession = currentSession
        pendingChunks = chunks.size
        speaking = true
        var queued = TextToSpeech.SUCCESS
        chunks.forEachIndexed { index, chunk ->
            val mode = if (index == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
            if (queued == TextToSpeech.SUCCESS) {
                queued = tts.speak(chunk, mode, null, "$currentSession$index")
            }
        }
        if (queued != TextToSpeech.SUCCESS) {
            tts.stop()
            speaking = false
            pendingChunks = 0
            error = "朗读启动失败"
            return false
        }
        return true
    }

    fun stop() {
        activeSession = ""
        pendingChunks = 0
        speaking = false
        engine?.stop()
    }

    fun shutdown() {
        activeSession = ""
        pendingChunks = 0
        speaking = false
        engine?.stop()
        engine?.shutdown()
        engine = null
    }
}
