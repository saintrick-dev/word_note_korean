package com.englishwordbook.app.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.englishwordbook.app.R
import com.englishwordbook.app.Word
import com.google.android.material.checkbox.MaterialCheckBox

class WordAdapter(
    private val words: List<Word>,
    private val onMemorizedClick: (Word) -> Unit
) : RecyclerView.Adapter<WordAdapter.WordViewHolder>() {

    class WordViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val wordText: TextView = itemView.findViewById(R.id.text_word)
        val pronunciationText: TextView = itemView.findViewById(R.id.text_pronunciation)
        val meaningText: TextView = itemView.findViewById(R.id.text_meaning)
        val examplesText: TextView = itemView.findViewById(R.id.text_examples)
        val checkBox: MaterialCheckBox = itemView.findViewById(R.id.checkbox_memorized)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): WordViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_word, parent, false)
        return WordViewHolder(view)
    }

    override fun onBindViewHolder(holder: WordViewHolder, position: Int) {
        val word = words[position]
        holder.wordText.text = word.word
        if (word.pronunciation.isNotEmpty()) {
            holder.pronunciationText.text = word.pronunciation
            holder.pronunciationText.visibility = View.VISIBLE
        } else {
            holder.pronunciationText.visibility = View.GONE
        }
        holder.meaningText.text = word.meaning
        holder.examplesText.text = word.examples.joinToString("\n") { it }
        holder.checkBox.isChecked = false
        holder.checkBox.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) {
                onMemorizedClick(word)
            }
        }
    }

    override fun getItemCount() = words.size
}

