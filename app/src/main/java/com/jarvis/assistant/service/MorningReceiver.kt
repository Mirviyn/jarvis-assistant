package com.jarvis.assistant.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.jarvis.assistant.ai.WeatherClient
import com.jarvis.assistant.data.Prefs
import com.jarvis.assistant.speech.VoiceEngine

class MorningReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        Prefs.init(context)
        if (!Prefs.active) return

        val voice = VoiceEngine(context)
        voice.init {
            voice.speak(getGreeting()) {
                fetchWeather(voice)
            }
        }
        // Запланировать следующий день
        AlarmHelper.scheduleMorning(context)
    }

    private fun getGreeting(): String {
        val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
        return when {
            hour < 12 -> "Доброе утро, сэр. Все системы работают в штатном режиме."
            hour < 18 -> "Добрый день, сэр."
            else -> "Добрый вечер, сэр."
        }
    }

    private fun fetchWeather(voice: VoiceEngine) {
        val weather = WeatherClient()
        weather.fetch(Prefs.lat, Prefs.lon) { weatherText ->
            voice.speak(weatherText) {
                voice.speak("Включаю музыку из Телеграма, сэр.") {
                    JarvisAccessibilityService.startTelegramMusic(context, Prefs.chatName)
                    voice.release()
                }
            }
        }
    }
}
