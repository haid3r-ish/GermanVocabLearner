package com.example.germantts

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class WordListAdapter(
    private val words: List<VocabItem>,
    private val onWordClicked: (Int) -> Unit
) : RecyclerView.Adapter<WordListAdapter.WordViewHolder>() {

    class WordViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvGerman: TextView = view.findViewById(R.id.tvItemGerman)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): WordViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.list_item_word, parent, false)
        return WordViewHolder(view)
    }

    override fun onBindViewHolder(holder: WordViewHolder, position: Int) {
        val item = words[position]
        holder.tvGerman.text = item.german
        
        holder.itemView.setOnClickListener {
            onWordClicked(position)
        }
    }

    override fun getItemCount() = words.size
}
