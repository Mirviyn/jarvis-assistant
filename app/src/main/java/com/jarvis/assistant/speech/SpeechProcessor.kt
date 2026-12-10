package com.jarvis.assistant.speech

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import org.vosk.Model
import org.vosk.Recognizer
import org.vosk.android.StorageService
import java.io.File

class SpeechProcessor(private val context: Context, private val onWake: () -> Unit, private val onCommand: (String) -> Unit) {

    private var model: Model? = null
    private var recognizer: Recognizer? = null

    fun startListening(sampleRate: Int, audioData: ByteArray, isFinal: Boolean) {
        val rec = recognizer ?: return
        if (rec.acceptWaveForm(audioData, audioData.size)) {
            val result = JSONObject(rec.result).optString("text", "").trim()
            if (result.isNotEmpty()) processText(result)
        }
    }

    fun processText(text: String) {
        val normalized = text.lowercase().replace("ё", "е")
        val wakeWords = listOf("джарвис", "джервис", "жарвис", "джарвись", "джарвис а", "джервис а")
        if (wakeWords.any { normalized.contains(it) }) {
            val after = extractAfterWake(normalized)
            if (after.isNotEmpty()) {
                onCommand(after)
            } else {
                onWake()
            }
        }
    }

    private fun extractAfterWake(text: String): String {
        val wakeWords = listOf("джарвис", "джервис", "жарвис", "джарвись")
        for (w in wakeWords) {
            val idx = text.indexOf(w)
            if (idx >= 0) {
                return text.substring(idx + w.length).trim().removePrefix(",").trim()
            }
        }
        return ""
    }

    fun loadModel(onReady: () -> Unit, onError: (String) -> Unit) {
        val modelDir = File(context.filesDir, "vosk-model-small-ru-0.22")
        if (modelDir.exists() && modelDir.list()?.isNotEmpty() == true) {
            StorageService.unpack(context, "vosk-model-small-ru-0.22", "model",
                { m -> model = m; recognizer = Recognizer(m, 16000.0f); onReady() },
                { e -> onError(e.message ?: "Ошибка модели") })
        } else {
            onError("Модель не загружена")
        }
    }

    fun isModelReady(): Boolean = model != null && recognizer != null

    fun release() {
        recognizer?.close()
        recognizer = null
        model?.close()
        model = null
    }
}
