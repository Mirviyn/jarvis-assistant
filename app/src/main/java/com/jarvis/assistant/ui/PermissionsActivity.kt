package com.jarvis.assistant.ui

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.jarvis.assistant.R
import com.jarvis.assistant.service.JarvisAccessibilityService

data class PermissionItem(
    val title: String,
    val description: String,
    val isGranted: (Context) -> Boolean,
    val request: (Activity) -> Unit
)

class PermissionsActivity : AppCompatActivity() {

    private val permissions = listOf(
        PermissionItem(
            "Микрофон",
            "Джарвис слушает ключевое слово. Без микрофона он нем.",
            { it.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED },
            { it.requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 1) }
        ),
        PermissionItem(
            "Уведомления",
            "Чтобы показывать статус работы и читать последние сообщения.",
            { it.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED },
            { it.requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 2) }
        ),
        PermissionItem(
            "Служба доступности",
            "Нужна, чтобы открывать Телеграм, нажимать Play и читать экран.",
            { JarvisAccessibilityService.instance != null },
            { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        ),
        PermissionItem(
            "Слушатель уведомлений",
            "Джарвис читает приходящие сообщения для утреннего брифинга и сторожа.",
            { isNotificationListenerEnabled() },
            { startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
        ),
        PermissionItem(
            "Точный будильник",
            "Утренний брифинг в 7:00 приходит ровно вовремя.",
            {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
                    (getSystemService(PowerManager::class.java) != null) && (android.provider.Settings.canDrawOverlays(this) || true) &&
                    (getSystemService(android.app.AlarmManager::class.java).canScheduleExactAlarms())
                else true
            },
            { startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:$packageName"))) }
        ),
        PermissionItem(
            "Отключение оптимизации батареи",
            "Чтобы Android не убивал Джарвиса в фоне.",
            {
                val pm = getSystemService(PowerManager::class.java)
                pm.isIgnoringBatteryOptimizations(packageName)
            },
            { startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) }
        ),
        PermissionItem(
            "Режим «Не беспокоить»",
            "Для управления тишиной по команде.",
            { (getSystemService(android.app.NotificationManager::class.java).isNotificationPolicyAccessGranted) },
            { startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)) }
        )
    )

    private fun isNotificationListenerEnabled(): Boolean {
        val listeners = Settings.Secure.getString(contentResolver, "enabled_notification_listeners") ?: return false
        return listeners.contains(packageName)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_permissions)
        renderPermissions()
    }

    private fun renderPermissions() {
        val list = findViewById<LinearLayout>(R.id.permList)
        list.removeAllViews()
        for (p in permissions) {
            val granted = p.isGranted(this)
            val view = layoutInflater.inflate(R.layout.item_permission, list, false)
            view.findViewById<TextView>(R.id.permTitle).text = p.title
            view.findViewById<TextView>(R.id.permDescription).text = p.description
            view.findViewById<TextView>(R.id.permStatus).text = if (granted) "✓ выдано" else "⚠ требуется"
            view.findViewById<TextView>(R.id.permStatus).setTextColor(
                if (granted) ContextCompat.getColor(this, R.color.success_green)
                else ContextCompat.getColor(this, R.color.error_red)
            )
            val btn = view.findViewById<Button>(R.id.btnGrant)
            btn.visibility = if (granted) android.view.View.GONE else android.view.View.VISIBLE
            btn.setOnClickListener { p.request(this) }
            list.addView(view)
        }
    }

    override fun onResume() {
        super.onResume()
        renderPermissions()
    }
}
