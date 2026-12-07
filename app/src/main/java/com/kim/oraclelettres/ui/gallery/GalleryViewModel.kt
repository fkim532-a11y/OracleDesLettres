package com.kim.oraclelettres.ui.gallery

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.kim.oraclelettres.data.LetterRepository
import com.kim.oraclelettres.data.model.Letter
import com.kim.oraclelettres.data.model.LetterGroup
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class GalleryViewModel(application: Application) : AndroidViewModel(application) {

    private val allLetters = MutableStateFlow<List<Letter>>(emptyList())

    // null = toutes les lettres
    private val _filter = MutableStateFlow<LetterGroup?>(null)
    val filter: StateFlow<LetterGroup?> = _filter.asStateFlow()

    val letters: StateFlow<List<Letter>> =
        combine(allLetters, _filter) { letters, group ->
            if (group == null) letters else letters.filter { it.group == group }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        viewModelScope.launch {
            allLetters.value = withContext(Dispatchers.IO) {
                LetterRepository.getLetters(getApplication())
            }
        }
    }

    fun setFilter(group: LetterGroup?) {
        _filter.value = group
    }
}
