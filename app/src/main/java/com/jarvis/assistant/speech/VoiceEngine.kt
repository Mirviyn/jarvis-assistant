package com.jarvis.assistant.speech

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale

class VoiceEngine(private val context: Context) {

    private var tts: TextToSpeech? = null
    private var ready = false
    private var queue: (() -> Unit)? = null

    fun init(onReady: () -> Unit) {
        tts = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                // Приоритет: русский голос Google, затем русский, затем английский GB
                val preferred = listOf("ru-ru-x-rub-local", "ru-ru-x-ruc-net")
                var found = false
                val voices = tts?.voices ?: emptyList()
                for (name in preferred) {
                    voices.firstOrNull { it.name == name }?.let { voice ->
                        tts?.voice = voice
                        found = true
                    }
                }
                if (!found) {
                    tts?.language = Locale("ru")
                    tts?.setPitch(0.9f)
                    tts?.setSpeechRate(1.0f)
                }
                ready = true
                onReady()
            }
        }
    }

    fun isReady(): Boolean = ready

    fun speak(text: String, onDone: (() -> Unit)? = null) {
        if (!ready) { queue = { speak(text, onDone) }; return }
        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {}
            override fun onError(utteranceId: String?) { onDone?.invoke() }
            override fun onDone(utteranceId: String?) { onDone?.invoke() }
        })
        tts?.speak(text, TextToSpeech.QUEUE_ADD, null, "jarvis_${System.currentTimeMillis()}")
    }

    fun stop() = tts?.stop()

    fun release() {
        tts?.stop()
        tts?.shutdown()
        tts = null
    }
}
