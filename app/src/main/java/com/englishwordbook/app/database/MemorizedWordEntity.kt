package com.englishwordbook.app.database

/**
 * Room 없이 SharedPreferences에 저장하기 위한 단순 데이터 클래스
 */
data class MemorizedWordEntity(
    val id: Long = System.currentTimeMillis(),
    val word: String,
    val pronunciation: String = "", // 발음 기호
    val meaning: String,
    val examples: String, // JSON string으로 저장
    val memorizedDate: Long = System.currentTimeMillis()
)

