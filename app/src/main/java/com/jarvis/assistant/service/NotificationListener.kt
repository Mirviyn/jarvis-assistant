package com.jarvis.assistant.service

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.jarvis.assistant.data.Prefs

class NotificationListener : NotificationListenerService() {

    companion object {
        @Volatile
        var lastNotifications: MutableList<String> = mutableListOf()
            private set
        @Volatile
        var lastUnread: MutableMap<String, Long> = mutableMapOf()  // пакет -> время последнего уведомления
            private set
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val extras = sbn.notification.extras
        val title = extras.getCharSequence("android.title")?.toString() ?: ""
        val text = extras.getCharSequence("android.text")?.toString() ?: ""
        if (text.isBlank()) return

        val line = if (title.isNotBlank()) "$title: $text" else text
        synchronized(lastNotifications) {
            lastNotifications.add(0, line)
            while (lastNotifications.size > 10) lastNotifications.removeAt(lastNotifications.size - 1)
        }

        // Сторож: важные контакты
        val contacts = Prefs.importantContacts
        if (contacts.isNotEmpty()) {
            val matched = contacts.firstOrNull { title.contains(it, ignoreCase = true) }
            if (matched != null) {
                synchronized(lastUnread) {
                    lastUnread[matched] = System.currentTimeMillis()
                }
                NotificationWatchdog.notifyUnread(applicationContext, matched, text)
            }
        }
    }

    fun getRecentNotifications(): List<String> = synchronized(lastNotifications) { lastNotifications.toList() }
}

object NotificationWatchdog {
    private const val WAIT_MS = 20 * 60 * 1000L  // 20 минут тишины
    private val lastSpoken = mutableMapOf<String, Long>()

    fun notifyUnread(context: android.content.Context, contact: String, message: String) {
        val now = System.currentTimeMillis()
        val last = lastSpoken[contact] ?: 0
        if (now - last < WAIT_MS) return  // уже напоминали недавно
        lastSpoken[contact] = now

        val voice = com.jarvis.assistant.speech.VoiceEngine(context)
        voice.init {
            android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                if (!com.jarvis.assistant.MainActivity.isUserReadingChat(contact)) {
                    voice.speak("Сэр, у вас непрочитанное от $contact.") { voice.release() }
                } else {
                    voice.release()
                }
            }, WAIT_MS)
        }
    }
}
