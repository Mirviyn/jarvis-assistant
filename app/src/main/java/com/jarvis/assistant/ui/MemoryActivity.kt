package com.jarvis.assistant.ui

import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.jarvis.assistant.R
import com.jarvis.assistant.data.MemoryStore

class MemoryActivity : AppCompatActivity() {

    private lateinit var store: MemoryStore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_memory)
        store = MemoryStore(this)

        val recycler = findViewById<RecyclerView>(R.id.memoryList)
        recycler.layoutManager = LinearLayoutManager(this)
        refresh()

        findViewById<Button>(R.id.btnWipe).setOnClickListener {
            store.wipe()
            refresh()
        }
    }

    fun refresh() {
        val recycler = findViewById<RecyclerView>(R.id.memoryList)
        val facts = store.allFacts()
        findViewById<TextView>(R.id.memoryEmpty).visibility =
            if (facts.isEmpty()) android.view.View.VISIBLE else android.view.View.GONE
        recycler.adapter = MemoryAdapter(facts) { id ->
            store.deleteFact(id)
            refresh()
        }
    }
}
