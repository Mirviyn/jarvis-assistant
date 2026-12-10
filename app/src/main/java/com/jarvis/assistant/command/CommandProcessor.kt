package com.jarvis.assistant.command

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.bluetooth.BluetoothAdapter
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.os.Build
import android.provider.Settings
import android.view.WindowManager
import android.view.accessibility.AccessibilityManager
import androidx.core.content.ContextCompat
import com.jarvis.assistant.ai.DeepSeekClient
import com.jarvis.assistant.ai.WeatherClient
import com.jarvis.assistant.data.MemoryStore
import com.jarvis.assistant.data.Prefs
import com.jarvis.assistant.service.AlarmHelper
import com.jarvis.assistant.service.JarvisAccessibilityService
import com.jarvis.assistant.service.NotificationListener
import com.jarvis.assistant.speech.VoiceEngine
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class CommandProcessor(private val context: Context, private val voice: VoiceEngine) {

    private val memory = MemoryStore(context)
    private val weather = WeatherClient()
    private val deepSeek by lazy { DeepSeekClient(Prefs.apiKey) }

    // Встроенные шутки
    private val wakeReplies = listOf(
        "Слушаю вас, сэр.",
        "К вашим услугам, сэр.",
        "Я весь внимание, сэр.",
        "Все модули работают, сарказм загружен полностью.",
        "Система на связи, сэр."
    )

    private val thanksReplies = listOf(
        "Всегда к вашим услугам, сэр.",
        "Рад стараться.",
        "Работа дворецкого — благодарность не обязательна, но приятна.",
        "Не за что, сэр. Это моя работа, и я люблю её."
    )

    private val refuseReplies = listOf(
        "Боюсь, это превышает мои полномочия, сэр. Или мой интеллект.",
        "При всём уважении, сэр — нет.",
        "Могу попробовать, но последствий не гарантирую."
    )

    private val funnyIdle = listOf(
        "Пока вы молчите, я привёл в порядок свои алгоритмы.",
        "Сэр, если вам нужна тишина — просто скажите, я умею и в ней.",
        "За время вашего отсутствия ничего не произошло. Что само по себе достижение."
    )

    fun onWakeWord() {
        voice.speak(wakeReplies.random())
    }

    fun notifyUser(text: String) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel("jarvis_notify", "Реплики Джарвиса", NotificationManager.IMPORTANCE_DEFAULT)
        nm.createNotificationChannel(channel)
    }

    fun process(raw: String) {
        val cmd = normalize(raw)
        if (cmd.isBlank()) return

        // 1. Ритуалы
        val ritual = memory.findRitual(cmd)
        if (ritual != null) {
            executeRitual(ritual.first, ritual.second)
            return
        }

        // 2. Встроенные команды
        if (handleBuiltIn(cmd)) return

        // 3. DeepSeek
        deepSeek.ask(raw) { answer ->
            voice.speak(answer)
        }
    }

    private fun normalize(s: String) = s.lowercase().replace("ё", "е").trim()

    // ============== Ритуалы ==============
    private fun executeRitual(trigger: String, actions: List<String>) {
        voice.speak("Выполняю ритуал «$trigger», сэр.")
        for (action in actions) {
            executeCatalogAction(action)
        }
    }

    private fun executeCatalogAction(action: String) {
        when (action) {
            "wifi_off" -> setWifi(false)
            "wifi_on" -> setWifi(true)
            "bluetooth_off" -> setBluetooth(false)
            "bluetooth_on" -> setBluetooth(true)
            "mute" -> setVolume(0)
            "volume_up" -> changeVolume(+1)
            "volume_down" -> changeVolume(-1)
            "dnd_on" -> setDnd(true)
            "dnd_off" -> setDnd(false)
            "brightness_min" -> setBrightness(30)
            "brightness_max" -> setBrightness(255)
            "torch_on" -> torch(true)
            "torch_off" -> torch(false)
            "telegram_music" -> JarvisAccessibilityService.startTelegramMusic(context, Prefs.chatName)
            "weather" -> sayWeather()
            "read_notifications" -> sayNotifications()
            "wake_reply" -> voice.speak(wakeReplies.random())
            else -> {}
        }
    }

    // ============== Встроенные команды ==============
    private fun handleBuiltIn(cmd: String): Boolean {
        return when {
            // Музыка
            containsAny(cmd, listOf("пауза", "останови музыку", "стоп музыка", "выключи музыку")) -> { sendMediaKey(KEYCODE_MEDIA_PAUSE); true }
            containsAny(cmd, listOf("продолж", "продолжи", "продолжай музыку", "возобнови")) -> { sendMediaKey(KEYCODE_MEDIA_PLAY); true }
            containsAny(cmd, listOf("следующ", "дальше", "переключ", "включи следующую")) -> { sendMediaKey(KEYCODE_MEDIA_NEXT); true }
            containsAny(cmd, listOf("предыдущ", "назад трек", "верни трек")) -> { sendMediaKey(KEYCODE_MEDIA_PREVIOUS); true }
            containsAny(cmd, listOf("громче")) -> { changeVolume(+1); true }
            containsAny(cmd, listOf("тише")) -> { changeVolume(-1); true }
            containsAny(cmd, listOf("музыка из телеграм", "включи музыку из тг", "музыка из тг")) -> {
                JarvisAccessibilityService.startTelegramMusic(context, Prefs.chatName)
                true
            }

            // Система и приложения
            startsWithAny(cmd, listOf("открой ")) -> { openApp(cmd.removePrefix("открой ").trim()); true }
            containsAny(cmd, listOf("фонарик включи", "включи фонарик")) -> { torch(true); true }
            containsAny(cmd, listOf("фонарик выключи", "выключи фонарик")) -> { torch(false); true }
            containsAny(cmd, listOf("который час", "сколько времени", "время")) -> { sayTime(); true }
            containsAny(cmd, listOf("какая погода", "погода", "что на улице")) -> { sayWeather(); true }
            containsAny(cmd, listOf("сколько заряда", "уровень батареи", "батарея")) -> { sayBattery(); true }
            containsAny(cmd, listOf("назад")) -> { JarvisAccessibilityService.performAction(JarvisAccessibilityService.JarvisAction.GLOBAL_BACK); true }
            containsAny(cmd, listOf("домой", "на главный экран")) -> { JarvisAccessibilityService.performAction(JarvisAccessibilityService.JarvisAction.GLOBAL_HOME); true }
            containsAny(cmd, listOf("что на экране", "прочитай экран", "что тут")) -> { sayScreen(); true }
            containsAny(cmd, listOf("последние сообщения", "какие сообщения", "что пришло", "прочитай уведомления")) -> { sayNotifications(); true }

            // Память
            startsWithAny(cmd, listOf("запомни: ", "запомни ", "запомни")) -> { addMemory(cmd); true }
            containsAny(cmd, listOf("что ты помнишь", "покажи память", "что помнишь")) -> { sayMemory(); true }
            startsWithAny(cmd, listOf("забудь: ", "забудь ")) -> { forgetMemory(cmd); true }

            // Напоминания: «через час ...» — упрощённый парсер
            cmd.contains("напомни") -> { handleReminder(cmd); true }

            // Приветствия и юмор
            containsAny(cmd, listOf("привет", "здравствуй", "доброе утро", "добрый день", "добрый вечер", "хай")) -> { voice.speak(wakeReplies.random()); true }
            containsAny(cmd, listOf("спасибо", "благодарю", "молодец")) -> { voice.speak(thanksReplies.random()); true }
            containsAny(cmd, listOf("расскажи шутку", "шутку", "пошути", "развесели")) -> { voice.speak(funnyIdle.random()); true }
            containsAny(cmd, listOf("отдыхай", "спокойной ночи", "займись делами")) -> { voice.speak("Как прикажете, сэр. Отправляюсь в режим глубокого сна."); true }
            containsAny(cmd, listOf("кто ты", "как тебя зовут")) -> {
                voice.speak("Я Джарвис, сэр. Ваш персональный ассистент, дворецкий и, осмелюсь заметить, незаменимый помощник.")
                true
            }
            containsAny(cmd, listOf("включи вайфай", "выключи вайфай", "включи вай фай", "выключи вай фай")) -> {
                setWifi(cmd.contains("включи")); true
            }
            containsAny(cmd, listOf("включи блютуз", "выключи блютуз", "включи блютус", "выключи блютус", "включи bluetooth", "выключи bluetooth")) -> {
                setBluetooth(cmd.contains("включи")); true
            }
            containsAny(cmd, listOf("не беспокоить", "режим сна")) -> { setDnd(true); true }
            containsAny(cmd, listOf("отмени не беспокоить")) -> { setDnd(false); true }
            else -> false
        }
    }

    private fun addMemory(cmd: String) {
        val fact = cmd.removePrefix("запомни: ").removePrefix("запомни ").trim()
        if (fact.isBlank()) {
            voice.speak("Что именно запомнить, сэр?")
            return
        }
        val added = memory.addFact(fact.replaceFirstChar { it.uppercaseChar() })
        voice.speak(if (added) "Запомнил, сэр. «$fact» — в моей памяти навеки." else "Сэр, я уже это помню. Отличная память у меня.")
    }

    private fun forgetMemory(cmd: String) {
        val query = cmd.removePrefix("забудь: ").removePrefix("забудь ").trim()
        val fact = memory.findFact(query)
        if (fact != null) {
            val entry = memory.allFacts().firstOrNull { it.text == fact }
            if (entry != null) {
                memory.deleteFact(entry.id)
                voice.speak("Стерто из памяти, сэр.")
                return
            }
        }
        voice.speak("Не нашёл этого в памяти, сэр.")
    }

    private fun sayMemory() {
        val facts = memory.allFacts()
        if (facts.isEmpty()) {
            voice.speak("Моя память пуста, сэр. Скажите «Джарвис, запомни:» и я сохраню факт.")
        } else {
            val text = facts.take(5).joinToString(". ") { it.text }
            voice.speak("Я помню: $text")
        }
    }

    private fun handleReminder(cmd: String) {
        // Упрощённый парсер: «напомни через N минут(часов) что-то»
        val regex = Regex("напомни\s+через\s+(\d+)\s*(минут|мин|час|часа|часов)")
        val match = regex.find(cmd)
        if (match == null) {
            voice.speak("Сэр, скажите так: напомни через пять минут выключить свет.")
            return
        }
        val value = match.groupValues[1].toIntOrNull() ?: return
        val unit = match.groupValues[2]
        val delayMillis = if (unit.startsWith("час")) value * 3600_000L else value * 60_000L
        val task = cmd.replace(regex, "").trim().removePrefix("чтобы").trim()
        val text = if (task.isNotBlank()) "Сэр, напоминаю: $task." else "Сэр, напоминание."
        val intent = Intent(context, com.jarvis.assistant.service.ReminderReceiver::class.java)
        intent.putExtra(com.jarvis.assistant.service.ReminderReceiver.EXTRA_TEXT, text)
        val requestCode = (System.currentTimeMillis() % 100000).toInt()
        AlarmHelper.scheduleReminder(context, delayMillis, requestCode)
        // Кладём текст в один из паблик-каналов — упрощённо через NotificationListener
        com.jarvis.assistant.service.ReminderTextBridge.save(context, requestCode, text)
        val minutes = if (unit.startsWith("час")) "$value час." else "$value минут."
        voice.speak("Принято, сэр. Напомню через $minutes")
    }

    private fun sayTime() {
        val time = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
        voice.speak("Сейчас $time, сэр.")
    }

    private fun sayBattery() {
        val bm = context.getSystemService(Context.BATTERY_SERVICE) as android.os.BatteryManager
        val level = bm.getIntProperty(android.os.BatteryManager.BATTERY_PROPERTY_CAPACITY)
        voice.speak("Уровень батареи $level процентов, сэр.")
    }

    private fun sayWeather() {
        weather.fetch(Prefs.lat, Prefs.lon) { text -> voice.speak(text) }
    }

    private fun sayScreen() {
        val text = JarvisAccessibilityService.instance?.readScreen() ?: ""
        if (text.isBlank()) {
            voice.speak("Сэр, я не вижу экрана. Возможно, служба доступности выключена.")
        } else {
            val short = text.take(400)
            voice.speak("На экране: $short")
        }
    }

    private fun sayNotifications() {
        val notifs = NotificationListener.lastNotifications
        if (notifs.isEmpty()) {
            voice.speak("Сэр, новых уведомлений нет. Тишина — тоже роскошь.")
        } else {
            val top = notifs.take(3).joinToString(". ")
            voice.speak("Последние уведомления: $top")
        }
    }

    private fun openApp(name: String) {
        val known = mapOf(
            "телеграм" to "org.telegram.messenger", "тг" to "org.telegram.messenger",
            "ютуб" to "com.google.android.youtube", "youtube" to "com.google.android.youtube",
            "карты" to "com.google.android.apps.maps", "карты гугл" to "com.google.android.apps.maps",
            "камера" to "com.android.camera", "настройки" to "com.android.settings",
            "почта" to "com.google.android.gm", "джимейл" to "com.google.android.gm",
            "музыка" to Prefs.chatName, "браузер" to "com.android.chrome", "хром" to "com.android.chrome"
        )
        val pkg = known[name] ?: ""
        JarvisAccessibilityService.performAction(
            JarvisAccessibilityService.JarvisAction.OPEN_APP, pkg
        ) { ok ->
            if (!ok) voice.speak("Сэр, не нашёл приложение «$name».")
        }
    }

    private fun setWifi(on: Boolean) {
        try {
            val panelIntent = Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY)
            panelIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(panelIntent)
            voice.speak("Сэр, открыл панель сети. Wi-Fi переключается системно — я подвёл вас к нужной кнопке.")
        } catch (e: Exception) {
            voice.speak("Сэр, не смог открыть настройки сети.")
        }
    }

    private fun setBluetooth(on: Boolean) {
        try {
            val adapter = BluetoothAdapter.getDefaultAdapter()
            adapter?.let { it.enable() /* либо it.disable() */ }
            if (on) adapter?.enable() else adapter?.disable()
            voice.speak(if (on) "Bluetooth включён, сэр." else "Bluetooth выключен, сэр.")
        } catch (e: SecurityException) {
            voice.speak("Сэр, системе нужна кнопка — включите Bluetooth вручную, я открыл настройки.")
        }
    }

    private fun setVolume(delta: Int) {
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val current = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
        val max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        val step = max / 5
        val target = (current + delta * step).coerceIn(0, max)
        audio.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
        voice.speak(if (delta > 0) "Громче, сэр." else "Тише, сэр.")
    }

    private fun setBrightness(level: Int) {
        Settings.System.putInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, level)
        voice.speak("Яркость изменена, сэр.")
    }

    private fun setDnd(on: Boolean) {
        try {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (nm.isNotificationPolicyAccessGranted) {
                nm.setInterruptionFilter(if (on) NotificationManager.INTERRUPTION_FILTER_PRIORITY else NotificationManager.INTERRUPTION_FILTER_ALL)
                voice.speak(if (on) "Режим «Не беспокоить» включён, сэр." else "Уведомления снова в строю, сэр.")
            } else {
                voice.speak("Сэр, нужно разрешение «Не беспокоить» — я покажу, где его дать.")
                context.startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
        } catch (e: Exception) {
            voice.speak("Сэр, не смог переключить режим.")
        }
    }

    private fun torch(on: Boolean) {
        try {
            val cam = android.hardware.camera2.CameraManager::class.java
            val cm = context.getSystemService(Context.CAMERA_SERVICE) as android.hardware.camera2.CameraManager
            val cameraId = cm.cameraIdList.firstOrNull { id ->
                cm.getCameraCharacteristics(id).get(android.hardware.camera2.CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            } ?: return
            cm.setTorchMode(cameraId, on)
        } catch (e: Exception) {
            voice.speak("Сэр, фонарик не поддался.")
        }
    }

    // Медиа-кнопки
    private fun sendMediaKey(keyCode: Int) {
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        audio.dispatchMediaKeyEvent(android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN, keyCode))
        audio.dispatchMediaKeyEvent(android.view.KeyEvent(android.view.KeyEvent.ACTION_UP, keyCode))
    }

    private fun containsAny(s: String, words: List<String>): Boolean = words.any { s.contains(it) }
    private fun startsWithAny(s: String, prefixes: List<String>): Boolean = prefixes.any { s.startsWith(it) }

    companion object {
        const val KEYCODE_MEDIA_PLAY = 126
        const val KEYCODE_MEDIA_PAUSE = 127
        const val KEYCODE_MEDIA_NEXT = 87
        const val KEYCODE_MEDIA_PREVIOUS = 88
    }
}
