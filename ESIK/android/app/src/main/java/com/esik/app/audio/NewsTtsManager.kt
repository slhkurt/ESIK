package com.esik.app.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale

data class TtsNewsItem(val id: String, val title: String, val aiSummary: String)

class NewsTtsManager(context: Context) : TextToSpeech.OnInitListener {
    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private var engine: TextToSpeech? = null
    private var initialized = false
    private var focusRequest: AudioFocusRequest? = null
    private var queue: List<TtsNewsItem> = emptyList()
    private var index = 0
    private var speed = 1.0f
    private var bulletinMode = false
    private var completion: ((String) -> Unit)? = null

    init { engine = TextToSpeech(appContext, this) }

    @Deprecated("Required by the TextToSpeech.OnInitListener callback contract")
    override fun onInit(status: Int) {
        initialized = status == TextToSpeech.SUCCESS
        if (initialized) {
            engine?.language = Locale("tr", "TR")
            engine?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String) = Unit
                override fun onDone(utteranceId: String) {
                    when {
                        utteranceId.startsWith("bulletin:") -> {
                            val completedId = utteranceId.removePrefix("bulletin:")
                            completion?.invoke(completedId)
                            synchronized(this@NewsTtsManager) {
                                index += 1
                                speakNext()
                            }
                        }
                        utteranceId.startsWith("single:") -> releaseAudioFocus()
                    }
                }
                @Suppress("OVERRIDE_DEPRECATION")
                override fun onError(utteranceId: String) { releaseAudioFocus() }
            })
        }
    }

    @Synchronized
    fun speakArticle(item: TtsNewsItem, onCompleted: ((String) -> Unit)? = null) {
        if (!initialized || !requestAudioFocus()) return
        queue = listOf(item)
        index = 0
        bulletinMode = false
        completion = onCompleted
        engine?.setSpeechRate(speed)
        engine?.speak("${item.title}. ${item.aiSummary}", TextToSpeech.QUEUE_FLUSH, null, "single:${item.id}")
    }

    @Synchronized
    fun startAiBulletin(items: List<TtsNewsItem>, onArticleCompleted: ((String) -> Unit)? = null) {
        if (!initialized || items.isEmpty() || !requestAudioFocus()) return
        queue = items.take(7)
        index = 0
        bulletinMode = true
        completion = onArticleCompleted
        speakNext()
    }

    @Synchronized
    fun pause() {
        engine?.stop()
        releaseAudioFocus()
    }

    @Synchronized
    fun resume() {
        if (!initialized || queue.isEmpty() || !requestAudioFocus()) return
        if (index < queue.size) speakCurrent()
    }

    @Synchronized
    fun nextArticle() {
        if (queue.isEmpty()) return
        engine?.stop()
        if (bulletinMode) {
            index += 1
            speakNext()
        } else {
            index = 0
            speakCurrent()
        }
    }

    @Synchronized
    fun setSpeed(value: Float) {
        require(value in setOf(1.0f, 1.25f, 1.5f)) { "Desteklenen hızlar 1.0x, 1.25x ve 1.5x." }
        speed = value
        engine?.setSpeechRate(speed)
    }

    fun currentSpeed(): Float = speed

    private fun speakNext() {
        if (index >= queue.size) {
            releaseAudioFocus()
            return
        }
        speakCurrent()
    }

    private fun speakCurrent() {
        val item = queue[index]
        engine?.setSpeechRate(speed)
        val transition = if (bulletinMode && index > 0) "Sıradaki haber. " else ""
        val utterance = if (bulletinMode) "bulletin:${item.id}" else "single:${item.id}"
        engine?.speak("$transition${item.title}. ${item.aiSummary}", TextToSpeech.QUEUE_FLUSH, null, utterance)
    }

    private fun requestAudioFocus(): Boolean {
        val attributes = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build()
        val result = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE)
                .setAudioAttributes(attributes)
                .setOnAudioFocusChangeListener { change -> if (change <= AudioManager.AUDIOFOCUS_LOSS_TRANSIENT) engine?.stop() }
                .build()
            focusRequest = request
            audioManager.requestAudioFocus(request)
        } else {
            @Suppress("DEPRECATION")
            audioManager.requestAudioFocus(null, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
        }
        return result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
    }

    private fun releaseAudioFocus() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) focusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
        else {
            @Suppress("DEPRECATION")
            audioManager.abandonAudioFocus(null)
        }
        focusRequest = null
    }

    @Synchronized
    fun shutdown() {
        engine?.stop()
        engine?.shutdown()
        engine = null
        releaseAudioFocus()
        queue = emptyList()
    }
}