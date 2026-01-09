package com.englishwordbook.app.repository

import android.content.Context
import com.englishwordbook.app.BuildConfig
import com.englishwordbook.app.Word
import com.englishwordbook.app.api.GeminiApiService
import com.englishwordbook.app.api.GeminiContent
import com.englishwordbook.app.api.GeminiContentPart
import com.englishwordbook.app.api.GeminiRequest
import com.englishwordbook.app.database.MemorizedWordEntity
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

/**
 * - 추천 단어: Gemini API (gemini-1.5-flash)로 10개 생성, 실패 시 내부 기본 목록 사용
 * - 암기 단어: SharedPreferences 에 로컬 저장
 */
class WordRepository(private val context: Context) {

    private val prefs = context.getSharedPreferences("memorized_words_prefs", Context.MODE_PRIVATE)
    private val gson = Gson()

    // Gemini API 클라이언트
    private val geminiService: GeminiApiService by lazy {
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        }
        val client = OkHttpClient.Builder()
            .addInterceptor(logging)
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build()

        val retrofit = Retrofit.Builder()
            .baseUrl("https://generativelanguage.googleapis.com/")
            .client(client)
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()

        retrofit.create(GeminiApiService::class.java)
    }

    // 메모된 단어들을 메모리 + SharedPreferences 에 저장
    private val memorizedWordsFlow: MutableStateFlow<List<MemorizedWordEntity>> =
        MutableStateFlow(loadMemorizedWords())

    // 추천 단어: Gemini API 시도 후 실패 시 기본 목록 사용
    suspend fun getRecommendedWords(): List<Word> = withContext(Dispatchers.IO) {
        getRecommendedWordsInternal()
    }

    // 이미 암기한 단어를 제외한 추천 단어 가져오기
    suspend fun getRecommendedWordsExcludingMemorized(): List<Word> = withContext(Dispatchers.IO) {
        val memorizedWords = memorizedWordsFlow.value.map { it.word.lowercase() }.toSet()
        val allWords = getRecommendedWordsInternal()
        // 이미 암기한 단어 제외
        allWords.filterNot { it.word.lowercase() in memorizedWords }
    }

    private suspend fun getRecommendedWordsInternal(): List<Word> = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isNullOrBlank()) {
            return@withContext getDefaultWords().shuffled().take(10)
        }

        try {
            val prompt = """
                영어 학습자를 위해 10개의 영어 단어를 추천해주세요.
                중요한 요구사항:
                1. 단어들은 알파벳 a부터 z까지 골고루 분포되어야 합니다 (예: a로 시작하는 단어, b로 시작하는 단어, c로 시작하는 단어 등).
                2. 각 단어마다 발음 기호(IPA)를 포함해야 합니다.
                
                각 단어는 다음 JSON 형식으로 ONLY JSON 만 반환하세요.
                
                {
                  "words": [
                    {
                      "word": "영어단어",
                      "pronunciation": "[발음기호]",
                      "meaning": "한글 의미",
                      "examples": [
                        "영어 예문",
                        "한글 번역"
                      ]
                    }
                  ]
                }
                
                설명 문장 없이, 위 JSON 형식만 반환하세요.
            """.trimIndent()

            val request = GeminiRequest(
                contents = listOf(
                    GeminiContent(
                        parts = listOf(GeminiContentPart(text = prompt))
                    )
                )
            )

            val response = geminiService.generateContent(apiKey, request)
            if (response.isSuccessful) {
                val body = response.body()
                val text = body?.candidates
                    ?.firstOrNull()
                    ?.content
                    ?.parts
                    ?.firstOrNull()
                    ?.text

                if (!text.isNullOrBlank()) {
                    return@withContext parseWordsFromResponse(text)
                }
            }

            // 실패/응답 이상 시 기본 단어
            getDefaultWords().shuffled().take(10)
        } catch (e: Exception) {
            e.printStackTrace()
            getDefaultWords().shuffled().take(10)
        }
    }
    
    private fun getDefaultWords(): List<Word> {
        // a~z 골고루 분포되도록 다양한 알파벳으로 시작하는 단어들
        return listOf(
            Word("abandon", "[əˈbændən]", "포기하다", listOf(
                "He had to abandon his car in the snow.", 
                "그는 눈 속에 차를 버려야 했다."
            )),
            Word("beautiful", "[ˈbjuːtɪfəl]", "아름다운", listOf(
                "She has a beautiful smile.",
                "그녀는 아름다운 미소를 가지고 있다."
            )),
            Word("challenge", "[ˈtʃælɪndʒ]", "도전", listOf(
                "This is a great challenge for me.",
                "이것은 나에게 큰 도전이다."
            )),
            Word("develop", "[dɪˈveləp]", "발전시키다", listOf(
                "We need to develop new skills.",
                "우리는 새로운 기술을 발전시켜야 한다."
            )),
            Word("excellent", "[ˈeksələnt]", "훌륭한", listOf(
                "You did an excellent job.",
                "당신은 훌륭한 일을 했다."
            )),
            Word("fantastic", "[fænˈtæstɪk]", "환상적인", listOf(
                "That sounds fantastic!",
                "그것은 환상적으로 들린다!"
            )),
            Word("grateful", "[ˈɡreɪtfəl]", "감사한", listOf(
                "I am grateful for your help.",
                "나는 당신의 도움에 감사합니다."
            )),
            Word("honest", "[ˈɒnɪst]", "정직한", listOf(
                "Be honest with yourself.",
                "자신에게 정직하세요."
            )),
            Word("important", "[ɪmˈpɔːtənt]", "중요한", listOf(
                "This is very important.",
                "이것은 매우 중요합니다."
            )),
            Word("journey", "[ˈdʒɜːni]", "여행", listOf(
                "Life is a journey.",
                "인생은 여행이다."
            )),
            Word("knowledge", "[ˈnɒlɪdʒ]", "지식", listOf(
                "Knowledge is power.",
                "지식은 힘이다."
            )),
            Word("language", "[ˈlæŋɡwɪdʒ]", "언어", listOf(
                "English is a global language.",
                "영어는 세계적인 언어이다."
            )),
            Word("magnificent", "[mæɡˈnɪfɪsənt]", "웅장한", listOf(
                "The view is magnificent.",
                "경치가 웅장하다."
            )),
            Word("necessary", "[ˈnesəsəri]", "필요한", listOf(
                "It is necessary to study hard.",
                "열심히 공부하는 것이 필요하다."
            )),
            Word("opportunity", "[ˌɒpəˈtjuːnəti]", "기회", listOf(
                "This is a great opportunity.",
                "이것은 훌륭한 기회이다."
            )),
            Word("perfect", "[ˈpɜːfɪkt]", "완벽한", listOf(
                "Practice makes perfect.",
                "연습이 완벽을 만든다."
            )),
            Word("quality", "[ˈkwɒlɪti]", "품질", listOf(
                "Quality is more important than quantity.",
                "품질이 양보다 중요하다."
            )),
            Word("respect", "[rɪˈspekt]", "존경", listOf(
                "Show respect to others.",
                "다른 사람에게 존경을 보이세요."
            )),
            Word("success", "[səkˈses]", "성공", listOf(
                "Success requires hard work.",
                "성공은 노력이 필요하다."
            )),
            Word("tradition", "[trəˈdɪʃən]", "전통", listOf(
                "We should respect tradition.",
                "우리는 전통을 존중해야 한다."
            )),
            Word("understand", "[ˌʌndəˈstænd]", "이해하다", listOf(
                "I understand your point.",
                "나는 당신의 의견을 이해합니다."
            )),
            Word("valuable", "[ˈvæljuəbəl]", "가치 있는", listOf(
                "Time is valuable.",
                "시간은 가치 있다."
            )),
            Word("wonderful", "[ˈwʌndəfəl]", "훌륭한", listOf(
                "Have a wonderful day!",
                "훌륭한 하루 되세요!"
            )),
            Word("xenial", "[ˈziːniəl]", "손님을 환대하는", listOf(
                "They showed xenial hospitality.",
                "그들은 손님을 환대하는 환대를 보였다."
            )),
            Word("youthful", "[ˈjuːθfəl]", "젊은", listOf(
                "She has a youthful spirit.",
                "그녀는 젊은 정신을 가지고 있다."
            )),
            Word("zealous", "[ˈzeləs]", "열성적인", listOf(
                "He is zealous about learning.",
                "그는 학습에 열성적이다."
            ))
        )
    }

    // Gemini 응답(JSON 텍스트)을 Word 리스트로 변환
    private fun parseWordsFromResponse(content: String): List<Word> {
        return try {
            // JSON 부분만 추출
            val jsonStart = content.indexOf("{")
            val jsonEnd = content.lastIndexOf("}") + 1
            if (jsonStart == -1 || jsonEnd <= jsonStart) {
                return getDefaultWords().shuffled().take(10)
            }

            val json = content.substring(jsonStart, jsonEnd)
            val root = gson.fromJson(json, Map::class.java) as? Map<*, *> ?: return getDefaultWords().shuffled().take(10)
            val wordsList = root["words"] as? List<*> ?: return getDefaultWords().shuffled().take(10)

            val parsed = wordsList.mapNotNull { item ->
                val map = item as? Map<*, *> ?: return@mapNotNull null
                val w = map["word"] as? String ?: return@mapNotNull null
                val p = map["pronunciation"] as? String ?: ""
                val m = map["meaning"] as? String ?: return@mapNotNull null
                val ex = (map["examples"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
                Word(w, p, m, ex)
            }

            if (parsed.size >= 10) parsed.take(10)
            else parsed + getDefaultWords().shuffled().take(10 - parsed.size)
        } catch (e: Exception) {
            e.printStackTrace()
            getDefaultWords().shuffled().take(10)
        }
    }

    // -------- 메모된 단어 로컬 저장 (SharedPreferences) --------

    private fun loadMemorizedWords(): List<MemorizedWordEntity> {
        val json = prefs.getString("memorized_words", null) ?: return emptyList()
        return try {
            val type = object : TypeToken<List<MemorizedWordEntity>>() {}.type
            gson.fromJson<List<MemorizedWordEntity>>(json, type) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun persistMemorizedWords(list: List<MemorizedWordEntity>) {
        val json = gson.toJson(list)
        prefs.edit().putString("memorized_words", json).apply()
    }

    suspend fun saveMemorizedWord(word: Word) {
        withContext(Dispatchers.IO) {
            val current = memorizedWordsFlow.value.toMutableList()
            val entity = MemorizedWordEntity(
                word = word.word,
                pronunciation = word.pronunciation,
                meaning = word.meaning,
                examples = gson.toJson(word.examples),
                memorizedDate = System.currentTimeMillis()
            )
            // 같은 단어가 있으면 제거 후 다시 추가
            current.removeAll { it.word == word.word }
            current.add(entity)
            persistMemorizedWords(current)
            memorizedWordsFlow.value = current
        }
    }

    fun getAllMemorizedWordsAlphabetically(): Flow<List<MemorizedWordEntity>> =
        memorizedWordsFlow.map { list ->
            list.sortedBy { it.word.lowercase() }
        }

    fun getAllMemorizedWordsByDate(): Flow<List<MemorizedWordEntity>> =
        memorizedWordsFlow.map { list ->
            list.sortedByDescending { it.memorizedDate }
        }

    suspend fun deleteAllMemorizedWords() {
        withContext(Dispatchers.IO) {
            persistMemorizedWords(emptyList())
            memorizedWordsFlow.value = emptyList()
        }
    }
}

