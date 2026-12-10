package com.jarvis.assistant.ui

import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.textfield.TextInputEditText
import com.jarvis.assistant.R
import com.jarvis.assistant.data.MemoryStore

class RitualEditorActivity : AppCompatActivity() {

    private val store = lazy { MemoryStore(this) }
    private val selectedActions = mutableListOf<String>()

    private val catalog = mapOf(
        "wifi_off" to "Выключить Wi-Fi",
        "wifi_on" to "Включить Wi-Fi",
        "bluetooth_off" to "Выключить Bluetooth",
        "bluetooth_on" to "Включить Bluetooth",
        "mute" to "Беззвучный режим",
        "volume_up" to "Громкость +",
        "volume_down" to "Громкость −",
        "dnd_on" to "Режим «Не беспокоить»",
        "dnd_off" to "Отменить «Не беспокоить»",
        "brightness_min" to "Яркость минимум",
        "brightness_max" to "Яркость максимум",
        "torch_on" to "Включить фонарик",
        "torch_off" to "Выключить фонарик",
        "telegram_music" to "Музыка из Телеграма",
        "weather" to "Доклад погоды",
        "read_notifications" to "Прочитать уведомления",
        "wake_reply" to "Фраза Джарвиса"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_ritual_editor)

        val list = findViewById<LinearLayout>(R.id.actionsList)
        renderCatalog(list)

        findViewById<Button>(R.id.btnAddAction).setOnClickListener { renderCatalog(list) }
        findViewById<Button>(R.id.btnSaveRitual).setOnClickListener { saveRitual() }
    }

    private fun renderCatalog(list: LinearLayout) {
        list.removeAllViews()
        for ((code, title) in catalog) {
            val chip = TextView(this)
            chip.text = if (code in selectedActions) "✓ $title" else "+ $title"
            chip.setTextColor(getColor(R.color.text_primary))
            chip.setPadding(16, 32, 16, 32)
            chip.setBackgroundResource(R.drawable.bg_card)
            chip.setOnClickListener {
                if (code in selectedActions) selectedActions.remove(code) else selectedActions.add(code)
                renderCatalog(list)
            }
            list.addView(chip)
        }
    }

    private fun saveRitual() {
        val trigger = findViewById<TextInputEditText>(R.id.etTrigger).text.toString().trim().lowercase()
        if (trigger.isBlank() || selectedActions.isEmpty()) {
            Toast.makeText(this, "Нужны триггер и хотя бы одно действие", Toast.LENGTH_SHORT).show()
            return
        }
        val saved = store.value.addRitual(trigger, selectedActions.joinToString("\n"))
        if (saved) {
            Toast.makeText(this, "Ритуал сохранён, сэр", Toast.LENGTH_SHORT).show()
            finish()
        } else {
            Toast.makeText(this, "Такой триггер уже есть", Toast.LENGTH_SHORT).show()
        }
    }
}
