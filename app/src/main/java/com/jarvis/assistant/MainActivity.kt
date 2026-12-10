package com.jarvis.assistant

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.materialswitch.MaterialSwitch
import com.jarvis.assistant.data.Prefs
import com.jarvis.assistant.service.AlarmHelper
import com.jarvis.assistant.service.VoiceService
import com.jarvis.assistant.ui.MemoryActivity
import com.jarvis.assistant.ui.PermissionsActivity
import com.jarvis.assistant.ui.RitualsActivity
import com.jarvis.assistant.ui.SettingsActivity

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Prefs.init(this)
        setContentView(R.layout.activity_main)

        val switchActive = findViewById<MaterialSwitch>(R.id.switchActive)
        val cardPermissions = findViewById<LinearLayout>(R.id.cardPermissions)
        val cardMemory = findViewById<LinearLayout>(R.id.cardMemory)
        val cardRituals = findViewById<LinearLayout>(R.id.cardRituals)
        val cardSettings = findViewById<LinearLayout>(R.id.cardSettings)
        val permStatus = findViewById<TextView>(R.id.permStatus)

        switchActive.isChecked = Prefs.active
        switchActive.setOnCheckedChangeListener { _, isChecked ->
            Prefs.active = isChecked
            if (isChecked) {
                startForegroundService(Intent(this, VoiceService::class.java))
            } else {
                stopService(Intent(this, VoiceService::class.java))
                AlarmHelper.cancelMorning(this)
            }
        }

        cardPermissions.setOnClickListener { startActivity(Intent(this, PermissionsActivity::class.java)) }
        findViewById<Button>(R.id.btnPermissions).setOnClickListener { startActivity(Intent(this, PermissionsActivity::class.java)) }
        cardMemory.setOnClickListener { startActivity(Intent(this, MemoryActivity::class.java)) }
        findViewById<Button>(R.id.btnMemory).setOnClickListener { startActivity(Intent(this, MemoryActivity::class.java)) }
        cardRituals.setOnClickListener { startActivity(Intent(this, RitualsActivity::class.java)) }
        findViewById<Button>(R.id.btnRituals).setOnClickListener { startActivity(Intent(this, RitualsActivity::class.java)) }
        cardSettings.setOnClickListener { startActivity(Intent(this, SettingsActivity::class.java)) }
        findViewById<Button>(R.id.btnSettings).setOnClickListener { startActivity(Intent(this, SettingsActivity::class.java)) }
    }

    override fun onResume() {
        super.onResume()
        val permStatus = findViewById<TextView>(R.id.permStatus)
        val ok = com.jarvis.assistant.data.PermissionsHelper.hasCorePermissions(this)
        permStatus.text = if (ok) "Все ключевые разрешения выданы" else "Некоторые разрешения ещё не выданы"
    }

    companion object {
        // Проверка для сторожа: открыт ли чат с этим контактом сейчас
        @Volatile var lastVisibleChat: String? = null
        fun isUserReadingChat(contact: String): Boolean =
            lastVisibleChat?.contains(contact, ignoreCase = true) == true
    }
}
