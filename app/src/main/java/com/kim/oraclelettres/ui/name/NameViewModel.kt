package com.kim.oraclelettres.ui.name

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.kim.oraclelettres.data.LetterRepository
import com.kim.oraclelettres.data.NameRepository
import com.kim.oraclelettres.data.db.DrawEntity
import com.kim.oraclelettres.data.db.OracleDatabase
import com.kim.oraclelettres.data.model.DrawType
import com.kim.oraclelettres.data.model.Letter
import com.kim.oraclelettres.data.model.NamePart
import com.kim.oraclelettres.data.model.NameTranscriber
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

/** L'écran « Mon prénom ». */
data class NameState(
    val input: String = "",              // ce qui est tapé dans le champ
    val name: String = "",               // le prénom transcrit (celui du résultat affiché)
    val proposal: List<String> = emptyList(),   // les unités proposées (pour « Rétablir »)
    val units: List<String> = emptyList(),      // les unités affichées, corrigées ou non
    val biblical: List<NamePart> = emptyList(), // les parties qui viennent de l'hébreu
    val editing: Boolean = false,        // le clavier de correction est ouvert
    val selected: Int? = null,           // l'unité choisie au clavier
    val drawId: Long = 0L,               // gardé dans le journal (0 = pas encore)
    val note: String? = null
) {
    val hasResult get() = units.any { it != NameTranscriber.SPACE }
}

class NameViewModel(application: Application) : AndroidViewModel(application) {

    private val _letters = MutableStateFlow<List<Letter>>(emptyList())
    val letters: StateFlow<List<Letter>> = _letters.asStateFlow()

    private val _state = MutableStateFlow(NameState())
    val state: StateFlow<NameState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            _letters.value = withContext(Dispatchers.IO) { LetterRepository.getLetters(getApplication()) }
        }
    }

    fun setInput(text: String) = _state.update { it.copy(input = text) }

    /** « Écrire en hébreu » : la proposition du dictionnaire ou des règles. */
    fun transcribe() {
        val input = _state.value.input.trim()
        if (input.isEmpty()) return
        viewModelScope.launch {
            val t = withContext(Dispatchers.IO) { NameRepository.transcribe(getApplication(), input) }
            _state.value = NameState(
                input = _state.value.input,
                name = input,
                proposal = t.units,
                units = t.units,
                biblical = t.parts.filter { it.entry?.biblical == true }
            )
        }
    }

    // ── Le clavier de correction ──

    fun toggleEditing() = _state.update { it.copy(editing = !it.editing, selected = null) }

    /** Toucher une lettre du prénom : la choisir, ou la relâcher. */
    fun select(index: Int) = _state.update {
        if (it.units.getOrNull(index) == NameTranscriber.SPACE) it
        else it.copy(selected = if (it.selected == index) null else index)
    }

    /** Une touche du clavier : remplace la lettre choisie, sinon s'ajoute à la fin du prénom. */
    fun key(letterId: Int) = edit { s ->
        val u = NameTranscriber.unitOf(letterId)
        val sel = s.selected
        if (sel != null) s.units.toMutableList().also { it[sel] = u } to sel
        else (s.units + u) to null
    }

    /** « Retirer » : la lettre choisie, sinon la dernière. */
    fun remove() = edit { s ->
        val i = s.selected ?: s.units.lastIndex
        if (i < 0) s.units to null else s.units.toMutableList().also { it.removeAt(i) } to null
    }

    /** Déplacer la lettre choisie d'une place ([step] = +1 : vers la fin du prénom, à gauche). */
    fun move(step: Int) = edit { s ->
        val i = s.selected ?: return@edit s.units to null
        val j = i + step
        if (j !in s.units.indices) return@edit s.units to i
        val list = s.units.toMutableList()
        list[i] = list[j].also { list[j] = list[i] }
        list to j
    }

    /** « Rétablir » : revenir à la proposition. */
    fun restore() = edit { s -> s.proposal to null }

    /** Toute correction rend le prénom « nouveau » : il pourra être gardé à nouveau dans le journal. */
    private fun edit(change: (NameState) -> Pair<List<String>, Int?>) = _state.update { s ->
        val (units, sel) = change(s)
        val cleaned = NameTranscriber.clean(units)
        val newSel = sel?.takeIf { cleaned == units && it in cleaned.indices }
        if (cleaned == s.units) s.copy(selected = newSel)
        else s.copy(units = cleaned, selected = newSel, drawId = 0L, note = null)
    }

    // ── Le journal ──

    fun save() {
        val s = _state.value
        if (!s.hasResult || s.drawId != 0L) return
        viewModelScope.launch {
            val id = OracleDatabase.get(getApplication()).drawDao().insert(
                DrawEntity(
                    day = LocalDate.now().toString(),
                    timestamp = System.currentTimeMillis(),
                    type = DrawType.NAME,
                    letters = NameTranscriber.idsOf(s.units),
                    inputText = s.name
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
