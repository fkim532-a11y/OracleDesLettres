package com.kim.oraclelettres.ui.birth

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.kim.oraclelettres.data.BirthEntry
import com.kim.oraclelettres.data.BirthRepository
import com.kim.oraclelettres.data.LetterRepository
import com.kim.oraclelettres.data.NameRepository
import com.kim.oraclelettres.data.SettingsRepository
import com.kim.oraclelettres.notifications.Reminders
import com.kim.oraclelettres.data.db.DrawEntity
import com.kim.oraclelettres.data.db.OracleDatabase
import com.kim.oraclelettres.data.model.BirthData
import com.kim.oraclelettres.data.model.BirthPortrait
import com.kim.oraclelettres.data.model.DrawType
import com.kim.oraclelettres.data.model.Letter
import com.kim.oraclelettres.data.model.NameTranscription
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

/** Les temps de l'écran : la saisie, la révélation de la lettre du mois, le portrait. */
enum class BirthPhase { LOADING, FORM, REVEAL, PORTRAIT }

data class BirthState(
    val phase: BirthPhase = BirthPhase.LOADING,
    val date: LocalDate? = null,            // la date choisie (dans la saisie) ou enregistrée
    val afterSunset: Boolean = false,
    val portrait: BirthPortrait? = null,
    val drawId: Long = 0L,                  // gardé dans le journal (0 = pas encore)
    val note: String? = null,
    val person: String = "",                // naissance d'un proche : son prénom (facultatif)
    val name: NameTranscription? = null     // ce prénom en lettres hébraïques (21/11)
)

class BirthViewModel(
    application: Application,
    savedStateHandle: SavedStateHandle
) : AndroidViewModel(application) {

    /** Ouvert depuis les réglages par « Modifier » : directement la saisie, déjà remplie. */
    private val editFromSettings: Boolean = savedStateHandle["edit"] ?: false

    /** La naissance d'un proche (20/11) : sa date n'est jamais enregistrée dans les réglages. */
    val other: Boolean = savedStateHandle["other"] ?: false

    private val _letters = MutableStateFlow<List<Letter>>(emptyList())
    val letters: StateFlow<List<Letter>> = _letters.asStateFlow()

    private val _data = MutableStateFlow<BirthData?>(null)
    val data: StateFlow<BirthData?> = _data.asStateFlow()

    private val _state = MutableStateFlow(BirthState())
    val state: StateFlow<BirthState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val app = getApplication<Application>()
            _letters.value = withContext(Dispatchers.IO) { LetterRepository.getLetters(app) }
            _data.value = withContext(Dispatchers.IO) { BirthRepository.get(app) }
            // Date déjà donnée : directement la révélation ; sinon, la saisie
            val saved = if (other) null else SettingsRepository.birth(app).first()
            if (saved != null && editFromSettings)
                _state.value = BirthState(phase = BirthPhase.FORM, date = saved.first, afterSunset = saved.second)
            else if (saved != null) show(saved.first, saved.second)
            else _state.value = BirthState(phase = BirthPhase.FORM)
        }
    }

    fun setDate(date: LocalDate) = _state.update { it.copy(date = date) }

    fun setAfterSunset(on: Boolean) = _state.update { it.copy(afterSunset = on) }

    fun setPerson(name: String) = _state.update { it.copy(person = name) }

    /**
     * « Découvrir mes lettres » : la date est gardée sur le téléphone, puis la révélation.
     * Pour un proche, rien n'est gardé (ni rappel d'anniversaire ni étoile dans Mon ciel).
     */
    fun confirm() {
        val s = _state.value
        val date = s.date ?: return
        viewModelScope.launch {
            if (!other) {
                SettingsRepository.setBirth(getApplication(), date, s.afterSunset)
                Reminders.syncBirthday(getApplication())   // le rappel d'anniversaire suit la nouvelle date
            }
            show(date, s.afterSunset, s.person.trim())
        }
    }

    private suspend fun show(date: LocalDate, afterSunset: Boolean, person: String = "") {
        val portrait = withContext(Dispatchers.Default) { BirthRepository.portrait(getApplication(), date, afterSunset) }
        val name = if (person.isBlank()) null else withContext(Dispatchers.IO) { NameRepository.transcribe(getApplication(), person) }
        _state.value = BirthState(phase = BirthPhase.REVEAL, date = date, afterSunset = afterSunset, portrait = portrait, person = person, name = name)
    }

    fun openPortrait() = _state.update { it.copy(phase = BirthPhase.PORTRAIT) }

    /** « Modifier ma date de naissance » : retour à la saisie, avec la date actuelle. */
    fun edit() = _state.update { it.copy(phase = BirthPhase.FORM) }

    /** Retour depuis la saisie, quand une date est déjà là : on revient au portrait. */
    fun cancelEdit() = _state.update { if (it.portrait != null) it.copy(phase = BirthPhase.PORTRAIT) else it }

    fun save() {
        val s = _state.value
        val p = s.portrait ?: return
        val date = s.date ?: return
        if (s.drawId != 0L) return
        viewModelScope.launch {
            val id = OracleDatabase.get(getApplication()).drawDao().insert(
                DrawEntity(
                    day = LocalDate.now().toString(),
                    timestamp = System.currentTimeMillis(),
                    type = DrawType.BIRTH,
                    letters = listOf(p.month.letter, p.day.letter),
                    inputText = BirthEntry.format(date, s.afterSunset, if (other) s.person else null)
                )
            )
            _state.update { it.copy(drawId = id) }
        }
    }

    fun saveNote(text: String) {
        val s = _state.value
        if (s.drawId == 0L) return
        val note = text.trim().ifEmpty { null }
        _state.update { it.copy(note = note) }
        viewModelScope.launch { OracleDatabase.get(getApplication()).drawDao().updateNote(s.drawId, note) }
    }
}
