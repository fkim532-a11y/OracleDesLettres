package com.kim.oraclelettres.ui.meditation

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.kim.oraclelettres.data.LetterRepository
import com.kim.oraclelettres.data.SettingsRepository
import com.kim.oraclelettres.data.db.OracleDatabase
import com.kim.oraclelettres.data.model.DrawType
import com.kim.oraclelettres.data.model.Letter
import com.kim.oraclelettres.data.model.MeditationAmbiance
import com.kim.oraclelettres.data.model.MeditationRhythm
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

data class MeditationPrepState(
    val letters: List<Letter> = emptyList(),
    val letter: Letter? = null,
    val minutes: Int = 3,
    val rhythm: MeditationRhythm = MeditationRhythm.GENTLE   // « Doux » par défaut
)

class MeditationPrepViewModel(
    application: Application,
    savedStateHandle: SavedStateHandle
) : AndroidViewModel(application) {

    /** Lettre d'origine (tirage, galerie) ; 0 = aucune. */
    private val fromLetterId: Int = savedStateHandle["letterId"] ?: 0

    /** Ouverte par un rappel de cohérence cardiaque : ce rythme et 5 minutes déjà choisis. */
    private val coherence: Boolean = savedStateHandle["coherence"] ?: false

    private val _state = MutableStateFlow(
        if (coherence) MeditationPrepState(minutes = 5, rhythm = MeditationRhythm.COHERENCE) else MeditationPrepState()
    )
    val state: StateFlow<MeditationPrepState> = _state.asStateFlow()

    val sound = SettingsRepository.meditationSound(application)
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)
    val vibration = SettingsRepository.meditationVibration(application)
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)
    val showTime = SettingsRepository.meditationShowTime(application)
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    val ambiance = SettingsRepository.meditationAmbiance(application)
        .stateIn(viewModelScope, SharingStarted.Eagerly, MeditationAmbiance.SILENCE)

    init {
        viewModelScope.launch {
            val app = getApplication<Application>()
            val letters = withContext(Dispatchers.IO) { LetterRepository.getLetters(app) }
            // Lettre par défaut : celle d'où l'on vient, sinon la première lettre tirée aujourd'hui, sinon Aleph
            val todayId = OracleDatabase.get(app).drawDao().getByDay(LocalDate.now().toString())
                .firstOrNull { it.type == DrawType.DAILY }?.letters?.firstOrNull()
            val id = fromLetterId.takeIf { it > 0 } ?: todayId ?: 1
            _state.update { it.copy(letters = letters, letter = letters.firstOrNull { l -> l.id == id }) }
        }
    }

    fun selectLetter(letter: Letter) = _state.update { it.copy(letter = letter) }

    fun selectMinutes(minutes: Int) = _state.update { it.copy(minutes = minutes) }

    /** La cohérence cardiaque se pratique 5 minutes : choisir ce rythme met la durée à 5. */
    fun selectRhythm(rhythm: MeditationRhythm) = _state.update {
        it.copy(rhythm = rhythm, minutes = if (rhythm == MeditationRhythm.COHERENCE) 5 else it.minutes)
    }

    fun setSound(on: Boolean) = viewModelScope.launch { SettingsRepository.setMeditationSound(getApplication(), on) }
    fun setAmbiance(a: MeditationAmbiance) = viewModelScope.launch { SettingsRepository.setMeditationAmbiance(getApplication(), a) }
    fun setVibration(on: Boolean) = viewModelScope.launch { SettingsRepository.setMeditationVibration(getApplication(), on) }
    fun setShowTime(on: Boolean) = viewModelScope.launch { SettingsRepository.setMeditationShowTime(getApplication(), on) }
}
