package com.englishwordbook.app.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.englishwordbook.app.Word
import com.englishwordbook.app.database.MemorizedWordEntity
import com.englishwordbook.app.repository.WordRepository
import com.google.gson.Gson
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

class WordViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: WordRepository
    
    private val _recommendedWords = MutableLiveData<List<Word>>()
    val recommendedWords: LiveData<List<Word>> = _recommendedWords
    
    private val _isLoading = MutableLiveData<Boolean>()
    val isLoading: LiveData<Boolean> = _isLoading
    
    private val _error = MutableLiveData<String?>()
    val error: LiveData<String?> = _error
    
    val memorizedWordsAlphabetically: Flow<List<MemorizedWordEntity>>
    val memorizedWordsByDate: Flow<List<MemorizedWordEntity>>
    
    init {
        repository = WordRepository(application)
        memorizedWordsAlphabetically = repository.getAllMemorizedWordsAlphabetically()
        memorizedWordsByDate = repository.getAllMemorizedWordsByDate()
    }
    
    fun loadRecommendedWords() {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            try {
                val words = repository.getRecommendedWords()
                _recommendedWords.value = words
            } catch (e: Exception) {
                _error.value = e.message ?: "단어를 불러오는 중 오류가 발생했습니다."
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun loadRecommendedWordsExcludingMemorized() {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            try {
                val words = repository.getRecommendedWordsExcludingMemorized()
                _recommendedWords.value = words
            } catch (e: Exception) {
                _error.value = e.message ?: "단어를 불러오는 중 오류가 발생했습니다."
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    fun saveMemorizedWord(word: Word) {
        viewModelScope.launch {
            try {
                repository.saveMemorizedWord(word)
            } catch (e: Exception) {
                _error.value = e.message ?: "단어를 저장하는 중 오류가 발생했습니다."
            }
        }
    }
    
    fun deleteAllMemorizedWords() {
        viewModelScope.launch {
            try {
                repository.deleteAllMemorizedWords()
            } catch (e: Exception) {
                _error.value = e.message ?: "단어를 삭제하는 중 오류가 발생했습니다."
            }
        }
    }
    
    fun convertEntityToWord(entity: MemorizedWordEntity): Word {
        val examples = try {
            Gson().fromJson(entity.examples, Array<String>::class.java).toList()
        } catch (e: Exception) {
            emptyList()
        }
        return Word(entity.word, entity.pronunciation, entity.meaning, examples)
    }
}

