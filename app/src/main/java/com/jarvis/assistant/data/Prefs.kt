package com.jarvis.assistant.data

import android.content.Context
import android.content.SharedPreferences

object Prefs {
    private const val NAME = "jarvis_prefs"
    private lateinit var prefs: SharedPreferences

    fun init(context: Context) {
        prefs = context.getSharedPreferences(NAME, Context.MODE_PRIVATE)
    }

    var apiKey: String
        get() = prefs.getString("api_key", "") ?: ""
        set(value) = prefs.edit().putString("api_key", value).apply()

    var active: Boolean
        get() = prefs.getBoolean("active", true)
        set(value) = prefs.edit().putBoolean("active", value).apply()

    var chatName: String
        get() = prefs.getString("chat_name", "музыка") ?: "музыка"
        set(value) = prefs.edit().putString("chat_name", value).apply()

    // Координаты Кирово-Чепецка по умолчанию
    var lat: Double
        get() = java.lang.Double.longBitsToDouble(prefs.getLong("lat", 58.5533.toRawBits()))
        set(value) = prefs.edit().putLong("lat", value.toRawBits()).apply()

    var lon: Double
        get() = java.lang.Double.longBitsToDouble(prefs.getLong("lon", 50.0264.toRawBits()))
        set(value) = prefs.edit().putLong("lon", value.toRawBits()).apply()

    var importantContacts: MutableSet<String>
        get() = prefs.getStringSet("important_contacts", mutableSetOf()) ?: mutableSetOf()
        set(value) = prefs.edit().putStringSet("important_contacts", value).apply()

    private fun Double.toRawBits(): Long = java.lang.Double.doubleToRawLongBits(this)
}
