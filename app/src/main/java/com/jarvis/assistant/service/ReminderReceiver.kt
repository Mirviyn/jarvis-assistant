package com.jarvis.assistant.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.jarvis.assistant.speech.VoiceEngine

class ReminderReceiver : BroadcastReceiver() {

    companion object {
        // Сюда ReminderCommandProcessor кладёт текст напоминания
        const val EXTRA_TEXT = "reminder_text"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val text = intent.getStringExtra(EXTRA_TEXT) ?: return
        val voice = VoiceEngine(context)
        voice.init {
            voice.speak(text) { voice.release() }
        }
    }
}
