package com.jarvis.assistant.ui

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.jarvis.assistant.R
import com.jarvis.assistant.data.MemoryStore

class RitualsActivity : AppCompatActivity() {

    private lateinit var store: MemoryStore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_rituals)
        store = MemoryStore(this)

        findViewById<Button>(R.id.btnNewRitual).setOnClickListener {
            startActivity(Intent(this, RitualEditorActivity::class.java))
        }
        refresh()
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    private fun refresh() {
        val recycler = findViewById<RecyclerView>(R.id.ritualsList)
        val rituals = store.allRituals()
        findViewById<TextView>(R.id.ritualsEmpty).visibility =
            if (rituals.isEmpty()) android.view.View.VISIBLE else android.view.View.GONE
        recycler.layoutManager = LinearLayoutManager(this)
        recycler.adapter = RitualsAdapter(rituals) { id ->
            store.deleteRitual(id)
            refresh()
        }
    }
}
