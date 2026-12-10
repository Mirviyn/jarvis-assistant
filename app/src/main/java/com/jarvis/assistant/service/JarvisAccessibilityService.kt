package com.jarvis.assistant.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class JarvisAccessibilityService : AccessibilityService() {

    companion object {
        @Volatile var instance: JarvisAccessibilityService? = null
        @Volatile var lastAppName: String? = null

        const val PKG_TELEGRAM = "org.telegram.messenger"
        const val PKG_TELEGRAM_LITE = "org.telegram.messenger.web"

        fun isTelegramRunning(): Boolean =
            instance != null && lastAppName in listOf(PKG_TELEGRAM, PKG_TELEGRAM_LITE)

        fun isUserReadingChat(contact: String): Boolean =
            instance?.currentText?.contains(contact, ignoreCase = true) == true

        // Публичный API для команд
        fun performAction(action: JarvisAction, param: String = "", onComplete: (Boolean) -> Unit = {}) {
            val svc = instance
            if (svc == null) { onComplete(false); return }
            when (action) {
                JarvisAction.OPEN_APP -> svc.openApp(param, onComplete)
                JarvisAction.GLOBAL_BACK -> svc.performGlobalAction(GLOBAL_ACTION_BACK).let { onComplete(true) }
                JarvisAction.GLOBAL_HOME -> svc.performGlobalAction(GLOBAL_ACTION_HOME).let { onComplete(true) }
                JarvisAction.READ_SCREEN -> onComplete(svc.readScreen().isNotEmpty())
                JarvisAction.TELEGRAM_MUSIC -> svc.telegramPlayMusic(param, onComplete)
            }
        }

        fun startTelegramMusic(context: Context, chatName: String) {
            performAction(JarvisAction.TELEGRAM_MUSIC, chatName)
        }
    }

    enum class JarvisAction { OPEN_APP, GLOBAL_BACK, GLOBAL_HOME, READ_SCREEN, TELEGRAM_MUSIC }

    private var currentText: String = ""

    fun getCurrentText(): String = currentText

    override fun onServiceConnected() {
        instance = this
        serviceInfo = AccessibilityServiceInfo().apply {
            eventTypes = AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED or AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED
            feedbackType = AccessibilityServiceInfo.FEEDBACK_GENERIC
            flags = AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS or
                    AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS
            notificationTimeout = 100
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        when (event?.eventType) {
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED -> {
                lastAppName = event.packageName?.toString()
                event.className?.toString()?.let { className ->
                    if (className.contains("Launcher") || className.contains("launcher")) {
                        lastAppName = null
                    }
                }
            }
            AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED -> {
                currentText = readScreen().take(500)
            }
        }
    }

    override fun onInterrupt() {}

    fun openApp(packageName: String, onComplete: (Boolean) -> Unit = {}) {
        val intent = packageManager.getLaunchIntentForPackage(packageName)
        if (intent != null) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(intent)
            onComplete(true)
        } else {
            // Попробовать по имени
            val pm = packageManager
            val packages = pm.getInstalledApplications(0)
            val match = packages.firstOrNull { app ->
                pm.getApplicationLabel(app).toString().contains(packageName, ignoreCase = true)
            }
            if (match != null) {
                val launchIntent = pm.getLaunchIntentForPackage(match.packageName)
                if (launchIntent != null) {
                    launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    startActivity(launchIntent)
                    onComplete(true)
                    return
                }
            }
            onComplete(false)
        }
    }

    fun readScreen(): String {
        val root = rootInActiveWindow ?: return ""
        val sb = StringBuilder()
        collectText(root, sb, 0)
        return sb.toString()
    }

    private fun collectText(node: AccessibilityNodeInfo?, sb: StringBuilder, depth: Int) {
        if (node == null || depth > 15 || sb.length > 3000) return
        node.text?.let { if (it.isNotBlank()) sb.appendLine(it.toString()) }
        node.contentDescription?.let { if (it.isNotBlank()) sb.appendLine(it.toString()) }
        for (i in 0 until node.childCount) collectText(node.getChild(i), sb, depth + 1)
    }

    // ========= Телеграм-музыка: открываем чат и жмём play =========
    private fun telegramPlayMusic(chatName: String, onComplete: (Boolean) -> Unit = {}) {
        val pkg = if (isTelegramInstalled(PKG_TELEGRAM)) PKG_TELEGRAM
                  else if (isTelegramInstalled(PKG_TELEGRAM_LITE)) PKG_TELEGRAM_LITE else null
        if (pkg == null) { onComplete(false); return }

        val intent = packageManager.getLaunchIntentForPackage(pkg)
        if (intent == null) { onComplete(false); return }
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        startActivity(intent)

        // Ждём загрузку Телеграма, затем ищем чат
        Handler(Looper.getMainLooper()).postDelayed({
            findAndOpenChat(chatName) { opened ->
                if (opened) {
                    Handler(Looper.getMainLooper()).postDelayed({
                        pressPlayInChat { played ->
                            onComplete(played)
                        }
                    }, 1500)
                } else {
                    // Чат не найден сразу — открываем поиск
                    openSearchAndFind(chatName) { opened2 ->
                        if (opened2) {
                            Handler(Looper.getMainLooper()).postDelayed({
                                pressPlayInChat { played -> onComplete(played) }
                            }, 1500)
                        } else onComplete(false)
                    }
                }
            }
        }, 2000)
    }

    private fun isTelegramInstalled(pkg: String): Boolean = try {
        packageManager.getPackageInfo(pkg, 0) != null
    } catch (e: Exception) { false }

    private fun findAndOpenChat(chatName: String, callback: (Boolean) -> Unit) {
        val root = rootInActiveWindow ?: return callback(false)
        val chatNode = findNodeWithText(root, chatName)
        if (chatNode != null) {
            chatNode.performAction(AccessibilityNodeInfo.ACTION_CLICK)
            callback(true)
        } else callback(false)
    }

    private fun openSearchAndFind(chatName: String, callback: (Boolean) -> Unit) {
        val root = rootInActiveWindow ?: return callback(false)
        // Ищем кнопку поиска (обычно content description "Search" или view id search)
        val searchBtn = findNodeByDescription(root, listOf("Search", "Поиск"))
            ?: findNodeById(root, "$packageName:id/menu_search")
        if (searchBtn == null) return callback(false)
        searchBtn.performAction(AccessibilityNodeInfo.ACTION_CLICK)

        Handler(Looper.getMainLooper()).postDelayed({
            val root2 = rootInActiveWindow ?: return@postDelayed callback(false)
            val searchField = findEditableNode(root2)
            if (searchField != null) {
                val args = android.os.Bundle()
                args.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, chatName)
                searchField.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
                Handler(Looper.getMainLooper()).postDelayed({
                    val root3 = rootInActiveWindow ?: return@postDelayed callback(false)
                    val chatNode = findNodeWithText(root3, chatName)
                    if (chatNode != null) {
                        chatNode.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                        callback(true)
                    } else callback(false)
                }, 1200)
            } else callback(false)
        }, 1000)
    }

    private fun pressPlayInChat(callback: (Boolean) -> Unit) {
        val root = rootInActiveWindow ?: return callback(false)
        // Ищем кнопку воспроизведения: по content description "Play"/"Воспроизвести"
        val playBtn = findNodeByDescription(root, listOf("Play", "Воспроизвести", "Воспроизведение", "Играть"))
        if (playBtn != null) {
            playBtn.performAction(AccessibilityNodeInfo.ACTION_CLICK)
            callback(true)
        } else callback(false)
    }

    // ========= Вспомогательные поиски =========
    private fun findNodeWithText(root: AccessibilityNodeInfo, text: String): AccessibilityNodeInfo? {
        if (root.text?.toString()?.contains(text, ignoreCase = true) == true) return root
        for (i in 0 until root.childCount) {
            root.getChild(i)?.let { child ->
                val found = findNodeWithText(child, text)
                if (found != null) return found
            }
        }
        return null
    }

    private fun findNodeByDescription(root: AccessibilityNodeInfo, variants: List<String>): AccessibilityNodeInfo? {
        val desc = root.contentDescription?.toString() ?: ""
        if (variants.any { desc.contains(it, ignoreCase = true) }) return root
        for (i in 0 until root.childCount) {
            root.getChild(i)?.let { child ->
                val found = findNodeByDescription(child, variants)
                if (found != null) return found
            }
        }
        return null
    }

    private fun findNodeById(root: AccessibilityNodeInfo, viewId: String): AccessibilityNodeInfo? {
        val found = root.findAccessibilityNodeInfosByViewId(viewId)
        return found.firstOrNull()
    }

    private fun findEditableNode(root: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        if (root.isEditable) return root
        for (i in 0 until root.childCount) {
            root.getChild(i)?.let { child ->
                val found = findEditableNode(child)
                if (found != null) return found
            }
        }
        return null
    }
}
