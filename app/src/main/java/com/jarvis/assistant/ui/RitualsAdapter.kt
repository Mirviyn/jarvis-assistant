package com.jarvis.assistant.ui

import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.jarvis.assistant.R

class RitualsAdapter(
    private val items: List<Pair<Long, String>>,
    private val onDelete: (Long) -> Unit
) : RecyclerView.Adapter<RitualsAdapter.VH>() {

    class VH(view: android.view.View) : RecyclerView.ViewHolder(view) {
        val trigger: TextView = view.findViewById(R.id.ritualTrigger)
        val actions: TextView = view.findViewById(R.id.ritualActions)
        val btnDelete: ImageButton = view.findViewById(R.id.btnDeleteRitual)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_ritual, parent, false)
        return VH(view)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val (id, display) = items[position]
        val parts = display.split(" → ")
        holder.trigger.text = parts.getOrElse(0) { display }
        holder.actions.text = parts.getOrElse(1) { "" }
        holder.btnDelete.setOnClickListener { onDelete(id) }
    }

    override fun getItemCount() = items.size
}
