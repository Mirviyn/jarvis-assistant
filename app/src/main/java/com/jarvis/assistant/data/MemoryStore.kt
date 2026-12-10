package com.jarvis.assistant.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

data class MemoryEntry(val id: Long, val text: String, val date: String)

class MemoryStore(context: Context) : SQLiteOpenHelper(context, "jarvis_memory.db", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE memory (id INTEGER PRIMARY KEY AUTOINCREMENT, text TEXT NOT NULL, date TEXT NOT NULL)")
        db.execSQL("CREATE TABLE rituals (id INTEGER PRIMARY KEY AUTOINCREMENT, trigger TEXT NOT NULL, actions TEXT NOT NULL)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {}

    fun addFact(text: String): Boolean {
        if (findFact(text) != null) return false
        val values = ContentValues().apply {
            put("text", text)
            put("date", java.text.SimpleDateFormat("dd.MM.yyyy", java.util.Locale.getDefault()).format(java.util.Date()))
        }
        writableDatabase.insert("memory", null, values)
        return true
    }

    fun findFact(query: String): String? {
        readableDatabase.rawQuery(
            "SELECT text FROM memory WHERE text LIKE ? LIMIT 1",
            arrayOf("%$query%")
        ).use { cursor ->
            if (cursor.moveToFirst()) return cursor.getString(0)
        }
        return null
    }

    fun allFacts(): List<MemoryEntry> {
        val result = mutableListOf<MemoryEntry>()
        readableDatabase.rawQuery("SELECT id, text, date FROM memory ORDER BY id DESC", null).use { cursor ->
            while (cursor.moveToNext()) {
                result.add(MemoryEntry(cursor.getLong(0), cursor.getString(1), cursor.getString(2)))
            }
        }
        return result
    }

    fun deleteFact(id: Long) = writableDatabase.delete("memory", "id=?", arrayOf(id.toString()))

    fun wipe() = writableDatabase.delete("memory", null, null)

    // ---- Ритуалы ----
    fun addRitual(trigger: String, actions: String): Boolean {
        writableDatabase.rawQuery("SELECT id FROM rituals WHERE trigger = ?", arrayOf(trigger)).use {
            if (it.moveToFirst()) return false
        }
        val values = ContentValues().apply {
            put("trigger", trigger)
            put("actions", actions)
        }
        writableDatabase.insert("rituals", null, values)
        return true
    }

    fun findRitual(query: String): Pair<String, List<String>>? {
        readableDatabase.rawQuery("SELECT trigger, actions FROM rituals", null).use { cursor ->
            while (cursor.moveToNext()) {
                val trigger = cursor.getString(0)
                if (query.contains(trigger, ignoreCase = true)) {
                    return Pair(trigger, cursor.getString(1).split("\n"))
                }
            }
        }
        return null
    }

    fun allRituals(): List<Pair<Long, String>> {
        val result = mutableListOf<Pair<Long, String>>()
        readableDatabase.rawQuery("SELECT id, trigger || ' → ' || replace(actions, char(10), ', ') FROM rituals", null).use { cursor ->
            while (cursor.moveToNext()) result.add(Pair(cursor.getLong(0), cursor.getString(1)))
        }
        return result
    }

    fun deleteRitual(id: Long) = writableDatabase.delete("rituals", "id=?", arrayOf(id.toString()))
}
