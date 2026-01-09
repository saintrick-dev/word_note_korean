package com.englishwordbook.app.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.englishwordbook.app.R
import com.englishwordbook.app.database.MemorizedWordEntity
import com.google.gson.Gson
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class MemorizedWordAdapter(
    private val words: List<MemorizedWordEntity>
) : RecyclerView.Adapter<MemorizedWordAdapter.MemorizedWordViewHolder>() {

    class MemorizedWordViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val wordText: TextView = itemView.findViewById(R.id.text_word)
        val pronunciationText: TextView = itemView.findViewById(R.id.text_pronunciation)
        val meaningText: TextView = itemView.findViewById(R.id.text_meaning)
        val examplesText: TextView = itemView.findViewById(R.id.text_examples)
        val dateText: TextView = itemView.findViewById(R.id.text_date)
    }

    private val dateFormat = SimpleDateFormat("yyyy.MM.dd", Locale.KOREA)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MemorizedWordViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_memorized_word, parent, false)
        return MemorizedWordViewHolder(view)
    }

    override fun onBindViewHolder(holder: MemorizedWordViewHolder, position: Int) {
        val entity = words[position]
        holder.wordText.text = entity.word
        // 발음 기호 표시
        if (entity.pronunciation.isNotEmpty()) {
            holder.pronunciationText.text = entity.pronunciation
            holder.pronunciationText.visibility = View.VISIBLE
        } else {
            holder.pronunciationText.visibility = View.GONE
        }
        holder.meaningText.text = entity.meaning
        
        val examples = try {
            Gson().fromJson(entity.examples, Array<String>::class.java).toList()
        } catch (e: Exception) {
            emptyList<String>()
        }
        holder.examplesText.text = examples.joinToString("\n") { it }
        
        // 날짜 + 요일 표시 (예: 2025.01.01 (수요일))
        val calendar = Calendar.getInstance().apply {
            timeInMillis = entity.memorizedDate
        }
        val dateString = dateFormat.format(Date(entity.memorizedDate))
        val dayOfWeek = when (calendar.get(Calendar.DAY_OF_WEEK)) {
            Calendar.SUNDAY -> "일요일"
            Calendar.MONDAY -> "월요일"
            Calendar.TUESDAY -> "화요일"
            Calendar.WEDNESDAY -> "수요일"
            Calendar.THURSDAY -> "목요일"
            Calendar.FRIDAY -> "금요일"
            Calendar.SATURDAY -> "토요일"
            else -> "알 수 없음"
        }
        holder.dateText.text = "$dateString ($dayOfWeek)"
    }

    override fun getItemCount() = words.size
}

