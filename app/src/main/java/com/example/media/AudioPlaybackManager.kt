package com.example.media

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.ToneGenerator
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Base64
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.util.Locale
import java.util.UUID

class AudioPlaybackManager(private val context: Context) {

    private var mediaPlayer: MediaPlayer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var pendingFallbackText: String? = null

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    init {
        try {
            tts = TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    tts?.language = Locale.US
                    ttsReady = true
                    tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            _isPlaying.value = true
                        }

                        override fun onDone(utteranceId: String?) {
                            _isPlaying.value = false
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            _isPlaying.value = false
                        }
                    })
                    pendingFallbackText?.let { pending ->
                        pendingFallbackText = null
                        speakWithSystemTts(pending)
                    }
                }
            }
        } catch (_: Throwable) {
        }
    }

    fun playBase64AudioOrTts(dataUriOrBase64: String?, fallbackText: String) {
        stop()
        if (!dataUriOrBase64.isNullOrBlank()) {
            val played = tryPlayBase64Audio(dataUriOrBase64, fallbackText)
            if (played) return
        }
        speakWithSystemTts(fallbackText)
    }

    fun speakWithSystemTts(text: String) {
        if (text.isBlank()) return
        if (!ttsReady) {
            pendingFallbackText = text
            return
        }
        _isPlaying.value = true
        try {
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, UUID.randomUUID().toString())
        } catch (_: Throwable) {
            _isPlaying.value = false
        }
    }

    private fun tryPlayBase64Audio(raw: String, fallbackText: String): Boolean {
        return try {
            val base64Part = raw.substringAfter("base64,", raw).trim()
            if (base64Part.isBlank()) return false
            val bytes = Base64.decode(base64Part, Base64.DEFAULT)
            if (bytes.isEmpty()) return false

            val tempFile = File(context.cacheDir, "eldorax_tts_play.mp3")
            tempFile.writeBytes(bytes)

            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )
                setDataSource(tempFile.absolutePath)
                setOnCompletionListener {
                    _isPlaying.value = false
                    it.release()
                    if (mediaPlayer === it) mediaPlayer = null
                }
                setOnErrorListener { mp, _, _ ->
                    _isPlaying.value = false
                    mp.release()
                    if (mediaPlayer === mp) mediaPlayer = null
                    speakWithSystemTts(fallbackText)
                    true
                }
                prepare()
                start()
            }
            mediaPlayer = player
            _isPlaying.value = true
            true
        } catch (_: Throwable) {
            false
        }
    }

    fun playQuizCorrectTone() {
        playTone(ToneGenerator.TONE_PROP_ACK, 160)
    }

    fun playQuizWrongTone() {
        playTone(ToneGenerator.TONE_PROP_NACK, 200)
    }

    private fun playTone(toneType: Int, durationMs: Int) {
        try {
            val gen = ToneGenerator(AudioManager.STREAM_MUSIC, 65)
            gen.startTone(toneType, durationMs)
            android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                runCatching { gen.release() }
            }, durationMs + 100L)
        } catch (_: Throwable) {
        }
    }

    fun stop() {
        _isPlaying.value = false
        try {
            mediaPlayer?.stop()
        } catch (_: Throwable) {
        }
        try {
            mediaPlayer?.release()
        } catch (_: Throwable) {
        }
        mediaPlayer = null
        try {
            tts?.stop()
        } catch (_: Throwable) {
        }
    }
}
