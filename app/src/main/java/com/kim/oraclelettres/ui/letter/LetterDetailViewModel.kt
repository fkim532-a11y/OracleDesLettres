package com.kim.oraclelettres.ui.letter

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.kim.oraclelettres.data.LetterRepository
import com.kim.oraclelettres.data.model.Letter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class LetterDetailViewModel(
    application: Application,
    savedStateHandle: SavedStateHandle
) : AndroidViewModel(application) {

    private val letterId: Int = checkNotNull(savedStateHandle["letterId"])

    private val _letter = MutableStateFlow<Letter?>(null)
    val letter: StateFlow<Letter?> = _letter.asStateFlow()

    init {
        viewModelScope.launch {
            _letter.value = withContext(Dispatchers.IO) {
                LetterRepository.getLetter(getApplication(), letterId)
            }
        }
    }
}
