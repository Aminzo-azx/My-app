package com.example.audio

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale

data class NarratorState(
    val isReady: Boolean = false,
    val isPlaying: Boolean = false,
    val isUnavailable: Boolean = false,
    val currentSentenceIndex: Int = 0,
    val speed: Float = 1.0f,
    val sleepMinutesRemaining: Int? = null
)

/**
 * 100% offline Android TextToSpeech narrator wired to a caller-owned parent CoroutineScope
 * for strict structured concurrency (no leaked internal SupervisorJob scope).
 */
class OfflineNarratorEngine(
    context: Context,
    private val parentScope: CoroutineScope,
    private val onSentenceChanged: (Int) -> Unit,
    private val onChapterFinished: () -> Unit
) {
    private var tts: TextToSpeech? = null
    private var sentences: List<String> = emptyList()
    private var activeLanguageCode: String = Locale.getDefault().language
    private var playbackToken: Long = 0L
    private var sleepTimerJob: Job? = null

    private val _state = MutableStateFlow(NarratorState())
    val state: StateFlow<NarratorState> = _state.asStateFlow()

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                configureLanguage(activeLanguageCode)
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        val (token, idx) = parseUtteranceId(utteranceId) ?: return
                        if (token != playbackToken) return
                        parentScope.launch {
                            _state.update { it.copy(currentSentenceIndex = idx, isPlaying = true) }
                            onSentenceChanged(idx)
                        }
                    }

                    override fun onDone(utteranceId: String?) {
                        val (token, idx) = parseUtteranceId(utteranceId) ?: return
                        if (token != playbackToken) return
                        parentScope.launch {
                            if (idx >= sentences.lastIndex) {
                                _state.update { it.copy(isPlaying = false) }
                                onChapterFinished()
                            }
                        }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        parentScope.launch {
                            _state.update { it.copy(isPlaying = false) }
                        }
                    }
                })
                _state.update { it.copy(isReady = true, isUnavailable = false) }
            } else {
                _state.update { it.copy(isReady = false, isUnavailable = true) }
            }
        }
    }

    private fun configureLanguage(languageCode: String) {
        val engine = tts ?: return
        val locale = if (languageCode.startsWith("ar")) Locale.forLanguageTag("ar") else Locale.US
        val result = engine.setLanguage(locale)
        if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
            engine.setLanguage(Locale.getDefault())
        }
        engine.setSpeechRate(_state.value.speed)
    }

    fun loadChapter(
        newSentences: List<String>,
        startIndex: Int,
        languageCode: String,
        autoPlay: Boolean = false
    ) {
        val shouldPlay = autoPlay || _state.value.isPlaying
        stopInternal()
        sentences = newSentences
        activeLanguageCode = languageCode
        if (_state.value.isReady) {
            configureLanguage(languageCode)
        }
        val clamped = startIndex.coerceIn(0, (sentences.size - 1).coerceAtLeast(0))
        _state.update { it.copy(currentSentenceIndex = clamped) }
        if (shouldPlay && sentences.isNotEmpty()) {
            playFrom(clamped)
        }
    }

    fun setSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.75f, 2.0f)
        if (kotlin.math.abs(_state.value.speed - clamped) < 0.01f) return
        _state.update { it.copy(speed = clamped) }
        tts?.setSpeechRate(clamped)
        if (_state.value.isPlaying) {
            playFrom(_state.value.currentSentenceIndex)
        }
    }

    fun togglePlayPause() {
        if (sentences.isEmpty()) return
        if (_state.value.isPlaying) pause() else playFrom(_state.value.currentSentenceIndex)
    }

    fun playFrom(index: Int) {
        if (sentences.isEmpty()) return
        val engine = tts
        if (engine == null || !_state.value.isReady) {
            _state.update { it.copy(isUnavailable = true, isPlaying = false) }
            return
        }
        val start = index.coerceIn(0, sentences.lastIndex)
        val token = ++playbackToken
        engine.stop()
        engine.setSpeechRate(_state.value.speed)
        _state.update { it.copy(isPlaying = true, currentSentenceIndex = start) }
        onSentenceChanged(start)

        for (i in start until sentences.size) {
            val mode = if (i == start) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
            engine.speak(sentences[i], mode, null, "${token}_$i")
        }
    }

    fun pause() {
        stopInternal()
        _state.update { it.copy(isPlaying = false) }
    }

    fun skipSentences(delta: Int) {
        if (sentences.isEmpty()) return
        val target = (_state.value.currentSentenceIndex + delta).coerceIn(0, sentences.lastIndex)
        if (_state.value.isPlaying) {
            playFrom(target)
        } else {
            _state.update { it.copy(currentSentenceIndex = target) }
            onSentenceChanged(target)
        }
    }

    fun cycleSleepTimer() {
        val next = when (val current = _state.value.sleepMinutesRemaining) {
            null -> 15
            in 1..15 -> 30
            in 16..30 -> 45
            else -> null
        }
        sleepTimerJob?.cancel()
        _state.update { it.copy(sleepMinutesRemaining = next) }
        if (next != null) {
            sleepTimerJob = parentScope.launch {
                var remaining = next
                while (remaining > 0) {
                    delay(60_000L)
                    remaining--
                    _state.update { it.copy(sleepMinutesRemaining = remaining.takeIf { m -> m > 0 }) }
                }
                pause()
            }
        }
    }

    private fun stopInternal() {
        playbackToken++
        tts?.stop()
    }

    private fun parseUtteranceId(id: String?): Pair<Long, Int>? {
        val parts = id?.split("_") ?: return null
        if (parts.size != 2) return null
        val token = parts[0].toLongOrNull() ?: return null
        val idx = parts[1].toIntOrNull() ?: return null
        return token to idx
    }

    fun release() {
        sleepTimerJob?.cancel()
        stopInternal()
        tts?.shutdown()
        tts = null
    }
}
