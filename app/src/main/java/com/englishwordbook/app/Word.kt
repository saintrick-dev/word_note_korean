package com.englishwordbook.app

import java.util.Calendar

data class Word(
    val word: String,
    val pronunciation: String = "", // 발음 기호 (예: /əˈbændən/)
    val meaning: String,
    val examples: List<String>
)

data class MemorizedWord(
    val word: String,
    val meaning: String,
    val examples: List<String>,
    val memorizedDate: Long = System.currentTimeMillis()
) {
    fun getDayOfWeek(): String {
        val calendar = Calendar.getInstance().apply {
            timeInMillis = memorizedDate
        }
        return when (calendar.get(Calendar.DAY_OF_WEEK)) {
            Calendar.SUNDAY -> "일요일"
            Calendar.MONDAY -> "월요일"
            Calendar.TUESDAY -> "화요일"
            Calendar.WEDNESDAY -> "수요일"
            Calendar.THURSDAY -> "목요일"
            Calendar.FRIDAY -> "금요일"
            Calendar.SATURDAY -> "토요일"
            else -> "알 수 없음"
        }
    }
}

