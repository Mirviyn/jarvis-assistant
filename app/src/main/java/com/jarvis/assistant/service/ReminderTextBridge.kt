package com.jarvis.assistant.service

import android.content.Context

// Простой мост: CommandProcessor кладёт текст напоминания, ReminderReceiver достаёт
object ReminderTextBridge {
    private val texts = mutableMapOf<Int, String>()

    fun save(context: Context, requestCode: Int, text: String) {
        synchronized(texts) { texts[requestCode] = text }
    }

    fun take(context: Context, requestCode: Int): String? {
        synchronized(texts) { return texts.remove(requestCode) }
    }
}
