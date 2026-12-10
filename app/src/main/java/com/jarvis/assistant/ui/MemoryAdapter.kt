package com.jarvis.assistant.ui

import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.jarvis.assistant.R
import com.jarvis.assistant.data.MemoryEntry

class MemoryAdapter(
    private val items: List<MemoryEntry>,
    private val onDelete: (Long) -> Unit
) : RecyclerView.Adapter<MemoryAdapter.VH>() {

    class VH(view: android.view.View) : RecyclerView.ViewHolder(view) {
        val text: TextView = view.findViewById(R.id.memoryText)
        val date: TextView = view.findViewById(R.id.memoryDate)
        val btnDelete: android.widget.ImageButton = view.findViewById(R.id.btnDeleteMemory)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_memory, parent, false)
        return VH(view)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = items[position]
        holder.text.text = item.text
        holder.date.text = item.date
        holder.btnDelete.setOnClickListener { onDelete(item.id) }
    }

    override fun getItemCount() = items.size
}
