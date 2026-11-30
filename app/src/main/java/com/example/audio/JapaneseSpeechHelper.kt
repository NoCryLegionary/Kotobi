package com.example.audio

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

private const val TAG = "JapaneseSpeechHelper"
private const val SEQ_PREFIX = "seq_"

class JapaneseSpeechHelper(context: Context) {

    private val _isReady = MutableStateFlow(false)
    val isReady: StateFlow<Boolean> = _isReady.asStateFlow()

    private val _speakingText = MutableStateFlow<String?>(null)
    val speakingText: StateFlow<String?> = _speakingText.asStateFlow()

    private val _isPlayingSequence = MutableStateFlow(false)
    val isPlayingSequence: StateFlow<Boolean> = _isPlayingSequence.asStateFlow()

    private val _activeSequenceIndex = MutableStateFlow<Int?>(null)
    val activeSequenceIndex: StateFlow<Int?> = _activeSequenceIndex.asStateFlow()

    private var tts: TextToSpeech? = null
    private var currentSequenceId: String? = null
    private var currentSequenceSize: Int = 0

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val engine = tts
                val langResult = engine?.setLanguage(Locale.JAPAN)
                if (langResult == TextToSpeech.LANG_MISSING_DATA ||
                    langResult == TextToSpeech.LANG_NOT_SUPPORTED
                ) {
                    Log.w(TAG, "ja-JP language data not fully supported on device; falling back to default voice.")
                }
                engine?.setSpeechRate(0.9f)
                engine?.setPitch(1.0f)
                engine?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        if (utteranceId != null && utteranceId.startsWith(SEQ_PREFIX)) {
                            val parts = utteranceId.split("_")
                            val seqId = parts.getOrNull(1)
                            val idx = parts.getOrNull(2)?.toIntOrNull()
                            if (seqId == currentSequenceId && idx != null) {
                                _activeSequenceIndex.value = idx
                                _isPlayingSequence.value = true
                            }
                        }
                    }

                    override fun onDone(utteranceId: String?) {
                        if (utteranceId != null && utteranceId.startsWith(SEQ_PREFIX)) {
                            val parts = utteranceId.split("_")
                            val seqId = parts.getOrNull(1)
                            val idx = parts.getOrNull(2)?.toIntOrNull()
                            if (seqId == currentSequenceId && idx != null && idx >= currentSequenceSize - 1) {
                                _isPlayingSequence.value = false
                                _activeSequenceIndex.value = null
                                currentSequenceId = null
                            }
                        } else {
                            _speakingText.value = null
                        }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        resetPlaybackState()
                    }

                    override fun onError(utteranceId: String?, errorCode: Int) {
                        resetPlaybackState()
                    }
                })
                _isReady.value = true
            } else {
                Log.e(TAG, "TextToSpeech initialization failed with status: $status")
                _isReady.value = false
            }
        }
    }

    fun speakJapanese(text: String, speechRate: Float = 0.9f) {
        val cleaned = text.trim()
        if (cleaned.isEmpty()) return
        val engine = tts ?: return

        if (!_isReady.value) {
            Log.w(TAG, "TextToSpeech not ready yet.")
            return
        }

        currentSequenceId = null
        _isPlayingSequence.value = false
        _activeSequenceIndex.value = null
        _speakingText.value = cleaned

        engine.setSpeechRate(speechRate.coerceIn(0.5f, 1.5f))
        val utteranceId = UUID.randomUUID().toString()
        engine.speak(cleaned, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
    }

    fun speakSequence(sentences: List<String>, speechRate: Float = 1.0f) {
        val nonEmpty = sentences.map { it.trim() }.filter { it.isNotEmpty() }
        if (nonEmpty.isEmpty()) return
        val engine = tts ?: return

        if (!_isReady.value) {
            Log.w(TAG, "TextToSpeech not ready yet.")
            return
        }

        val seqId = UUID.randomUUID().toString().take(8)
        currentSequenceId = seqId
        currentSequenceSize = nonEmpty.size
        _speakingText.value = null
        _isPlayingSequence.value = true
        _activeSequenceIndex.value = 0

        engine.setSpeechRate(speechRate.coerceIn(0.5f, 1.5f))
        nonEmpty.forEachIndexed { index, sentence ->
            val mode = if (index == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
            engine.speak(sentence, mode, null, "${SEQ_PREFIX}${seqId}_$index")
        }
    }

    fun stop() {
        tts?.stop()
        resetPlaybackState()
    }

    private fun resetPlaybackState() {
        currentSequenceId = null
        currentSequenceSize = 0
        _speakingText.value = null
        _isPlayingSequence.value = false
        _activeSequenceIndex.value = null
    }

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
        _isReady.value = false
        resetPlaybackState()
    }
}
