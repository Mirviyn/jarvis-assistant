package com.jarvis.assistant.ui

import android.os.Bundle
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.textfield.TextInputEditText
import com.jarvis.assistant.R
import com.jarvis.assistant.data.Prefs

class SettingsActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)

        val etApiKey = findViewById<TextInputEditText>(R.id.etApiKey)
        val etCity = findViewById<TextInputEditText>(R.id.etCity)
        val etChatName = findViewById<TextInputEditText>(R.id.etChatName)

        etApiKey.setText(Prefs.apiKey)
        etCity.setText(cityName())
        etChatName.setText(Prefs.chatName)

        findViewById<Button>(R.id.btnSave).setOnClickListener {
            Prefs.apiKey = etApiKey.text.toString().trim()
            Prefs.chatName = etChatName.text.toString().trim().ifBlank { "музыка" }
            // Город: определяем координаты по названию через Nominatim (упрощённо — только для основных городов)
            applyCity(etCity.text.toString().trim())
            finish()
        }
    }

    private fun cityName(): String {
        // Обратное соответствие координат -> название города
        return when {
            Math.abs(Prefs.lat - 55.75) < 0.5 && Math.abs(Prefs.lon - 37.62) < 0.5 -> "Москва"
            Math.abs(Prefs.lat - 59.94) < 0.5 && Math.abs(Prefs.lon - 30.31) < 0.5 -> "Санкт-Петербург"
            Math.abs(Prefs.lat - 58.55) < 0.5 && Math.abs(Prefs.lon - 50.03) < 0.5 -> "Кирово-Чепецк"
            Math.abs(Prefs.lat - 56.84) < 0.5 && Math.abs(Prefs.lon - 60.65) < 0.5 -> "Екатеринбург"
            Math.abs(Prefs.lat - 55.03) < 0.5 && Math.abs(Prefs.lon - 82.92) < 0.5 -> "Новосибирск"
            else -> ""
        }
    }

    private fun applyCity(city: String) {
        val coords = mapOf(
            "кирово-чепецк" to Pair(58.5533, 50.0264),
            "киров" to Pair(58.6035, 49.6679),
            "москва" to Pair(55.7558, 37.6173),
            "санкт-петербург" to Pair(59.9375, 30.3086),
            "питер" to Pair(59.9375, 30.3086),
            "екатеринбург" to Pair(56.8389, 60.6057),
            "новосибирск" to Pair(55.0302, 82.9204),
            "казань" to Pair(55.7963, 49.1088),
            "самара" to Pair(53.1959, 50.1002),
            "уфа" to Pair(54.7388, 55.9721),
            "краснодар" to Pair(45.0355, 38.9753),
            "ростов-на-дону" to Pair(47.2357, 39.7015),
            "воронеж" to Pair(51.6720, 39.1843),
            "пермь" to Pair(58.0105, 56.2502),
            "челябинск" to Pair(55.1644, 61.4368),
            "омск" to Pair(54.9885, 73.3249),
            "красноярск" to Pair(56.0153, 92.8932),
            "сочи" to Pair(43.5855, 39.7231)
        )
        val found = coords[city.lowercase()]
        if (found != null) {
            Prefs.lat = found.first
            Prefs.lon = found.second
        }
        // Если города нет в списке — оставляем прежние координаты
    }
}
