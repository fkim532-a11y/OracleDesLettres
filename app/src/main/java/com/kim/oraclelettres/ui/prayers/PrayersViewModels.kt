package com.kim.oraclelettres.ui.prayers

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.kim.oraclelettres.data.LetterRepository
import com.kim.oraclelettres.data.PrayerRepository
import com.kim.oraclelettres.data.db.OracleDatabase
import com.kim.oraclelettres.data.model.DrawType
import com.kim.oraclelettres.data.model.Letter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

/** La grille des prières : les 22 lettres, et la première lettre du jour si elle est tirée. */
class PrayersViewModel(application: Application) : AndroidViewModel(application) {

    data class State(val letters: List<Letter> = emptyList(), val daily: Letter? = null)

    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state.asStateFlow()

    /** À chaque retour sur la page : le jour a pu changer depuis. */
    fun refresh() {
        viewModelScope.launch {
            val letters = withContext(Dispatchers.IO) { LetterRepository.getLetters(getApplication()) }
            val dailyId = OracleDatabase.get(getApplication()).drawDao()
                .getByDay(LocalDate.now().toString())
                .filter { it.type == DrawType.DAILY }
                .minByOrNull { it.timestamp }
                ?.letters?.firstOrNull()
            _state.value = State(letters, letters.firstOrNull { it.id == dailyId })
        }
    }
}

/** La page d'une prière : la lettre et son texte. */
class PrayerViewModel(
    application: Application,
    savedStateHandle: SavedStateHandle
) : AndroidViewModel(application) {

    private val letterId: Int = checkNotNull(savedStateHandle["letterId"])

    private val _state = MutableStateFlow<Pair<Letter, String>?>(null)
    val state: StateFlow<Pair<Letter, String>?> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            _state.value = withContext(Dispatchers.IO) {
                val letter = LetterRepository.getLetter(getApplication(), letterId)
                val prayer = PrayerRepository.getPrayers(getApplication())[letterId]
                if (letter != null && prayer != null) letter to prayer else null
            }
        }
    }
}
