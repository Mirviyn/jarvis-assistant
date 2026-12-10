package com.jarvis.assistant.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.jarvis.assistant.MainActivity
import com.jarvis.assistant.ai.DeepSeekClient
import com.jarvis.assistant.ai.WeatherClient
import com.jarvis.assistant.command.CommandProcessor
import com.jarvis.assistant.data.Prefs
import com.jarvis.assistant.speech.SpeechProcessor
import com.jarvis.assistant.speech.VoiceEngine
import org.vosk.android.SpeechService

class VoiceService : Service() {

    companion object {
        const val CHANNEL_ID = "jarvis_service"
        const val NOTIFICATION_ID = 42
        const val ACTION_START = "com.jarvis.assistant.START"
        const val ACTION_STOP = "com.jarvis.assistant.STOP"

        @Volatile var isRunning = false
    }

    private lateinit var speechProcessor: SpeechProcessor
    private lateinit var voiceEngine: VoiceEngine
    private lateinit var commandProcessor: CommandProcessor
    private var speechService: SpeechService? = null

    override fun onCreate() {
        super.onCreate()
        Prefs.init(this)
        voiceEngine = VoiceEngine(this)
        voiceEngine.init {
            commandProcessor = CommandProcessor(this, voiceEngine)
            speechProcessor = SpeechProcessor(
                this,
                onWake = { commandProcessor.onWakeWord() },
                onCommand = { cmd -> commandProcessor.process(cmd) }
            )
            speechProcessor.loadModel(
                onReady = { startListening() },
                onError = { err ->
                    speak("Сэр, мне нужна офлайн-модель распознавания. Откройте приложение, я скачаю её.")
                    downloadModel()
                }
            )
        }
    }

    private fun downloadModel() {
        val downloader = com.jarvis.assistant.data.ModelDownloader(this) { success ->
            if (success) {
                speechProcessor.loadModel(
                    onReady = { startListening() },
                    onError = { speak("Сэр, модель не установилась. Проверьте интернет.") }
                )
            } else {
                speak("Сэр, не удалось скачать модель распознавания.")
            }
        }
        downloader.download()
    }

    private fun speak(text: String) {
        voiceEngine.speak(text)
        commandProcessor.notifyUser(text)
    }

    private fun startListening() {
        if (speechService != null) return
        try {
            speechService = SpeechService(
                speechProcessor.getRecognizer(),
                16000.0f
            )
            speechService?.startListening { event ->
                val result = org.json.JSONObject(event)
                when (result.optString("type")) {
                    "partial" -> {
                        val text = result.optString("text", "")
                        if (text.isNotEmpty()) speechProcessor.processText(text)
                    }
                    "final" -> speechProcessor.processText(result.optString("text", ""))
                }
            }
        } catch (e: Exception) {
            speak("Сэр, микрофон недоступен. Проверьте разрешения.")
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopSelf()
                return START_NOT_STICKY
            }
            else -> {
                if (!Prefs.active) {
                    stopSelf()
                    return START_NOT_STICKY
                }
                startForegroundCompat()
                isRunning = true
                scheduleMorning()
            }
        }
        return START_STICKY
    }

    private fun startForegroundCompat() {
        val channel = NotificationChannel(CHANNEL_ID, "Джарвис работает", NotificationManager.IMPORTANCE_LOW)
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        val intent = Intent(this, MainActivity::class.java)
        val pending = PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE)
        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Джарвис на связи")
            .setContentText("Слушаю, сэр. Скажите «Джарвис» — я рядом.")
            .setSmallIcon(com.jarvis.assistant.R.drawable.ic_arc_reactor)
            .setContentIntent(pending)
            .setOngoing(true)
            .build()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun scheduleMorning() {
        com.jarvis.assistant.service.AlarmHelper.scheduleMorning(this)
    }

    override fun onDestroy() {
        speechService?.stop()
        speechService = null
        speechProcessor.release()
        voiceEngine.release()
        isRunning = false
        // Автоперезапуск, если пользователь не выключил Джарвиса вручную
        if (Prefs.active) {
            val restart = Intent(this, VoiceService::class.java)
            startService(restart)
        }
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
