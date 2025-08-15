package com.example.wumpusworld.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.wumpusworld.R
import com.example.wumpusworld.model.Orientation
import com.example.wumpusworld.model.Pos

class GridAdapter(
    private val n: Int,
    private val onClick: (Pos) -> Unit
) : ListAdapter<UiCell, GridAdapter.VH>(Diff) {

    object Diff : DiffUtil.ItemCallback<UiCell>() {
        override fun areItemsTheSame(oldItem: UiCell, newItem: UiCell) = oldItem.pos == newItem.pos
        override fun areContentsTheSame(oldItem: UiCell, newItem: UiCell) = oldItem == newItem
    }

    inner class VH(view: View) : RecyclerView.ViewHolder(view) {
        val t: TextView = view.findViewById(R.id.txtCell)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_cell, parent, false)
        v.layoutParams.width = parent.measuredWidth / n - 4
        v.layoutParams.height = parent.measuredWidth / n - 4
        return VH(v)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = getItem(position)
        val p = item.pos
        holder.t.setOnClickListener { onClick(p) }

        // Display icons/text for teaching clarity (use emojis; swap for drawables if you prefer)
        val pieces = mutableListOf<String>()
        if (item.agentHere) pieces += "🤖"
        if (item.visited) {
            val per = item.percept
            if (per != null) {
                if (per.breeze) pieces += "💨"
                if (per.stench) pieces += "💀"
                if (per.glitter) pieces += "✨"
            } else pieces += "·"
        } else {
            pieces += "?"
        }
        if (item.hasGold) pieces += "🟡"

        holder.t.text = pieces.joinToString("")
        holder.t.setBackgroundColor(if (item.visited) 0xFFD6FFD6.toInt() else 0xFFEEEEEE.toInt())
    }
}
