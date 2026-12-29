package com.kim.oraclelettres.ui.draw

import android.app.Application
import androidx.compose.ui.geometry.Offset
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.kim.oraclelettres.data.LetterRepository
import com.kim.oraclelettres.data.TreeRepository
import com.kim.oraclelettres.data.model.TreeData
import com.kim.oraclelettres.data.db.DrawEntity
import com.kim.oraclelettres.data.db.OracleDatabase
import com.kim.oraclelettres.data.model.DrawType
import com.kim.oraclelettres.data.model.DrawTheme
import com.kim.oraclelettres.data.model.Letter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import kotlin.random.Random

/** Les moments de la grille d'Ahitophel. */
enum class GridPhase {
    THEMES,    // la liste des thèmes : on choisit, ou on revoit une lettre déjà tirée
    VISIBLE,   // les lettres dérivent dans le ciel
    DIMMING,   // « Je suis prêt » : elles s'éteignent (2 s)
    WAITING,   // dans le noir, elles ont changé de place : on attend le doigt
    CHOSEN,    // la lettre la plus proche du doigt se rallume
    REVEAL,    // la révélation de la lettre
    READING    // la lecture : symbolisme, message ou thème, question
}

/** Une lettre dans le ciel : position de base (0..1) et petite dérive propre. */
data class GridStar(
    val letter: Letter,
    val position: Offset,
    val driftPhase: Float,
    val driftSpeed: Float
)

data class DrawUiState(
    val stars: List<GridStar> = emptyList(),
    val phase: GridPhase = GridPhase.THEMES,
    val chosenId: Int? = null,
    val theme: DrawTheme = DrawTheme.GENERAL,
    val drawnToday: Map<DrawTheme, DrawEntity> = emptyMap(),   // un tirage par thème et par jour
    val current: DrawEntity? = null,                           // le tirage affiché (note, suppression)
    val tree: TreeData? = null                                 // l'arbre en filigrane sous la liste des thèmes
) {
    /** Reste-t-il un thème à tirer aujourd'hui ? */
    val canDrawAnother: Boolean get() = DrawTheme.entries.any { it !in drawnToday }
}

class DrawViewModel(application: Application) : AndroidViewModel(application) {

    private val _state = MutableStateFlow(DrawUiState())
    val state: StateFlow<DrawUiState> = _state.asStateFlow()

    private val dao = OracleDatabase.get(application).drawDao()

    private fun today() = LocalDate.now().toString()

    /** Le jour des tirages chargés ; null tant que rien n'est lu. */
    private var loadedDay: String? = null

    init {
        viewModelScope.launch {
            val letters = withContext(Dispatchers.IO) { LetterRepository.getLetters(getApplication()) }
            // L'écran s'ouvre sur la liste des thèmes (déjà tirés : leur lettre et l'heure)
            val tree = withContext(Dispatchers.IO) { TreeRepository.getTree(getApplication()) }
            _state.value = DrawUiState(stars = scatter(letters), drawnToday = loadToday(), tree = tree)
        }
    }

    /** Les lettres du jour déjà tirées, une par thème. */
    private suspend fun loadToday(): Map<DrawTheme, DrawEntity> {
        val day = today()
        loadedDay = day
        return dao.getByDay(day).filter { it.type == DrawType.DAILY }.associateBy { it.theme }
    }

    /**
     * L'appli est restée ouverte et le jour a changé : les thèmes sont de nouveau libres.
     * Une révélation de la veille laisse la place à la liste ; une lecture reste ouverte
     * (une note est peut-être en cours).
     */
    fun refreshDay() {
        if (loadedDay == null || loadedDay == today()) return
        viewModelScope.launch {
            val drawn = loadToday()
            _state.update {
                if (it.phase == GridPhase.REVEAL) {
                    it.copy(drawnToday = drawn, phase = GridPhase.THEMES, chosenId = null, current = null)
                } else it.copy(drawnToday = drawn)
            }
        }
    }

    private fun DrawUiState.showing(draw: DrawEntity) = copy(
        theme = draw.theme,
        chosenId = draw.letters.first(),
        phase = GridPhase.REVEAL,
        current = draw
    )

    /**
     * Choix dans la liste des thèmes.
     * Thème déjà tiré aujourd'hui : sa lettre se révèle ; sinon, les lettres apparaissent pour le tirage.
     */
    fun onThemeSelected(theme: DrawTheme) {
        _state.update { s ->
            if (s.phase != GridPhase.THEMES) return@update s
            s.drawnToday[theme]?.let { s.showing(it) } ?: s.copy(theme = theme, phase = GridPhase.VISIBLE)
        }
    }

    /** Retour du téléphone devant les lettres ou pendant la révélation : on revient à la liste des thèmes. */
    fun onBackToThemes() {
        _state.update {
            if (it.phase == GridPhase.VISIBLE || it.phase == GridPhase.REVEAL) {
                it.copy(phase = GridPhase.THEMES, chosenId = null, current = null)
            } else it
        }
    }

    /** « Je suis prêt » : les lettres s'éteignent. */
    fun onReady() {
        _state.update { it.copy(phase = GridPhase.DIMMING) }
    }

    /** Fin de l'extinction : dans le noir, les lettres changent de place au hasard. */
    fun onDimmed() {
        _state.update { s ->
            s.copy(stars = scatter(s.stars.map { it.letter }), phase = GridPhase.WAITING)
        }
    }

    /**
     * Le doigt a touché le ciel : la lettre la plus proche est choisie,
     * et le tirage est gardé tout de suite (quitter pendant la révélation ne permet pas d'en refaire un).
     */
    fun onChosen(letterId: Int) {
        val theme = _state.value.theme
        _state.update { it.copy(phase = GridPhase.CHOSEN, chosenId = letterId) }
        viewModelScope.launch {
            dao.insert(
                DrawEntity(
                    day = today(),
                    timestamp = System.currentTimeMillis(),
                    type = DrawType.DAILY,
                    theme = theme,
                    letters = listOf(letterId)
                )
            )
            refresh(theme)
        }
    }

    /** Relit les tirages du jour, et le tirage affiché pour [theme]. */
    private suspend fun refresh(theme: DrawTheme) {
        val drawn = loadToday()
        _state.update { it.copy(drawnToday = drawn, current = drawn[theme]) }
    }

    /** Enregistre la note du tirage affiché (vide = pas de note). */
    fun onSaveNote(text: String) {
        val draw = _state.value.current ?: return
        viewModelScope.launch {
            val note = text.trim().ifEmpty { null }
            dao.updateNote(draw.id, note)
            // Le tirage affiché peut dater de la veille : on le garde, avec sa note
            val drawn = loadToday()
            _state.update { s ->
                s.copy(drawnToday = drawn, current = s.current?.let { if (it.id == draw.id) it.copy(note = note) else it })
            }
        }
    }

    /** Après le rallumage : place à la révélation. */
    fun onReveal() {
        _state.update { it.copy(phase = GridPhase.REVEAL) }
    }

    /** La flèche ou le glissement vers le haut : ouvrir la lecture. */
    fun onOpenReading() {
        _state.update { if (it.phase == GridPhase.REVEAL) it.copy(phase = GridPhase.READING) else it }
    }

    /** Retour du téléphone pendant la lecture : revenir à la révélation. */
    fun onCloseReading() {
        _state.update { if (it.phase == GridPhase.READING) it.copy(phase = GridPhase.REVEAL) else it }
    }

    /** « Tirer pour un autre thème » : retour à la liste des thèmes. */
    fun onAnotherTheme() {
        _state.update { s -> DrawUiState(stars = scatter(s.stars.map { it.letter }), drawnToday = s.drawnToday, tree = s.tree) }
    }

    /** Version de test : efface le tirage affiché et recommence sur le même thème. */
    fun restartForTest() {
        val s = _state.value
        val draw = s.current
        viewModelScope.launch {
            draw?.let { dao.delete(it.id) }
            val drawn = loadToday()
            _state.value = DrawUiState(
                stars = scatter(s.stars.map { it.letter }), theme = s.theme, drawnToday = drawn,
                phase = GridPhase.VISIBLE, tree = s.tree
            )
        }
    }

    /**
     * Disperse les lettres dans la zone libre du ciel, en gardant un écart minimal
     * pour qu'elles ne se chevauchent pas.
     */
    private fun scatter(letters: List<Letter>): List<GridStar> {
        val placed = mutableListOf<Offset>()
        return letters.shuffled().map { letter ->
            var candidate = randomPoint()
            var tries = 0
            while (tries < 200 && placed.any { gap(it, candidate) < MIN_GAP }) {
                candidate = randomPoint()
                tries++
            }
            placed += candidate
            GridStar(
                letter = letter,
                position = candidate,
                driftPhase = Random.nextFloat() * 6.28f,
                driftSpeed = Random.nextFloat() * 0.25f + 0.15f
            )
        }
    }

    private fun randomPoint() = Offset(
        x = 0.10f + Random.nextFloat() * 0.80f,
        y = 0.12f + Random.nextFloat() * 0.58f   // au-dessus de la consigne
    )

    // Écart entre deux lettres, en largeurs d'écran : l'écran est environ deux fois plus haut que large
    private fun gap(a: Offset, b: Offset): Float {
        val dx = a.x - b.x
        val dy = (a.y - b.y) * SCREEN_RATIO
        return kotlin.math.sqrt(dx * dx + dy * dy)
    }

    private companion object {
        const val MIN_GAP = 0.16f       // écart minimal entre deux lettres (en largeur d'écran)
        const val SCREEN_RATIO = 2.1f   // hauteur / largeur d'un téléphone courant
    }
}
