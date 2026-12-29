package com.kim.oraclelettres.ui.breastplate

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.kim.oraclelettres.data.BreastplateRepository
import com.kim.oraclelettres.data.LetterRepository
import com.kim.oraclelettres.data.RootRepository
import com.kim.oraclelettres.data.SettingsRepository
import com.kim.oraclelettres.data.db.DrawEntity
import com.kim.oraclelettres.data.db.OracleDatabase
import com.kim.oraclelettres.data.model.BreastplateData
import com.kim.oraclelettres.data.model.DrawTheme
import com.kim.oraclelettres.data.model.DrawType
import com.kim.oraclelettres.data.model.Letter
import com.kim.oraclelettres.data.model.Root
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import kotlin.random.Random

/** Les temps du tirage (CLAUDE.md, « Le tirage » du pectoral). */
enum class DrawStage { IDLE, SHIMMER, LIGHTING, RISE, DONE }

const val SHIMMER_MS = 2500L      // toutes les pierres scintillent
const val LETTER_MS = 1500L       // une lettre s'allume toutes les 1,5 s
const val RISE_MS = 1800L         // les 3 lettres montent former la racine

data class BreastplateDraw(
    val stage: DrawStage = DrawStage.IDLE,
    val letters: List<Int> = emptyList(),   // les 3 lettres tirées, dans l'ordre
    val lit: Int = 0,                       // combien sont déjà allumées
    val theme: DrawTheme = DrawTheme.GENERAL,
    val question: String = "",
    val drawId: Long = 0L,                  // le tirage gardé dans le journal
    val note: String? = null
)

class BreastplateViewModel(application: Application) : AndroidViewModel(application) {

    /** La page a déjà fait son fondu d'ouverture (pas de nouveau fondu au retour d'une méditation, 08/12). */
    var appeared = false

    private val _data = MutableStateFlow<BreastplateData?>(null)
    val data: StateFlow<BreastplateData?> = _data.asStateFlow()

    private val _letters = MutableStateFlow<List<Letter>>(emptyList())
    val letters: StateFlow<List<Letter>> = _letters.asStateFlow()

    /** La pierre touchée (sa fiche est ouverte) ; null = aucune. */
    private val _selected = MutableStateFlow<Int?>(null)
    val selected: StateFlow<Int?> = _selected.asStateFlow()

    /** L'introduction est ouverte avant le premier tirage, repliée ensuite. */
    private val _introOpen = MutableStateFlow(false)
    val introOpen: StateFlow<Boolean> = _introOpen.asStateFlow()

    private val _roots = MutableStateFlow<List<Root>>(emptyList())
    val roots: StateFlow<List<Root>> = _roots.asStateFlow()

    private val _draw = MutableStateFlow(BreastplateDraw())
    val draw: StateFlow<BreastplateDraw> = _draw.asStateFlow()

    init {
        viewModelScope.launch {
            val app = getApplication<Application>()
            _letters.value = withContext(Dispatchers.IO) { LetterRepository.getLetters(app) }
            _data.value = withContext(Dispatchers.IO) { BreastplateRepository.get(app) }
            _roots.value = withContext(Dispatchers.IO) { RootRepository.get(app) }
            _introOpen.value = !SettingsRepository.breastplateDrawnOnce(app)
        }
    }

    fun select(stoneId: Int?) {
        // Seulement après le tirage : avant, la fiche gênait (17/11)
        if (_draw.value.stage == DrawStage.DONE) _selected.value = stoneId
    }

    fun toggleIntro() {
        _introOpen.value = !_introOpen.value
    }

    fun setTheme(theme: DrawTheme) = _draw.update { it.copy(theme = theme) }

    fun setQuestion(text: String) = _draw.update { it.copy(question = text) }

    /** « Interroger le pectoral » : 3 lettres au hasard, avec remise (une lettre peut sortir deux fois). */
    fun interrogate() {
        if (_draw.value.stage != DrawStage.IDLE) return
        val drawn = List(3) { Random.nextInt(1, 23) }
        _selected.value = null
        _introOpen.value = false
        _draw.update { it.copy(stage = DrawStage.SHIMMER, letters = drawn, lit = 0, drawId = 0L) }
        viewModelScope.launch {
            val app = getApplication<Application>()
            SettingsRepository.setBreastplateDrawnOnce(app)
            delay(SHIMMER_MS)
            for (k in 1..3) {
                _draw.update { it.copy(stage = DrawStage.LIGHTING, lit = k) }
                delay(LETTER_MS)
            }
            // Le tirage est gardé dans le journal dès que les 3 lettres sont allumées
            val d = _draw.value
            val id = OracleDatabase.get(app).drawDao().insert(
                DrawEntity(
                    day = LocalDate.now().toString(),
                    timestamp = System.currentTimeMillis(),
                    type = DrawType.ROOT,
                    theme = d.theme,
                    letters = d.letters,
                    inputText = d.question.trim().ifEmpty { null }
                )
            )
            _draw.update { it.copy(stage = DrawStage.RISE, drawId = id) }
            delay(RISE_MS)
            _draw.update { it.copy(stage = DrawStage.DONE) }
        }
    }

    fun saveNote(text: String) {
        val d = _draw.value
        if (d.drawId == 0L) return
        val note = text.trim().ifEmpty { null }
        _draw.update { it.copy(note = note) }
        viewModelScope.launch { OracleDatabase.get(getApplication()).drawDao().updateNote(d.drawId, note) }
    }

    /** « Interroger à nouveau » : le pectoral revient à son état de départ (le thème reste). */
    fun again() {
        if (_draw.value.stage != DrawStage.DONE) return
        _draw.update { BreastplateDraw(theme = it.theme) }
    }
}
