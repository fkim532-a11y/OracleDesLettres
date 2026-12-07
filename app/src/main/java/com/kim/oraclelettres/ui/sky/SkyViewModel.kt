package com.kim.oraclelettres.ui.sky

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.kim.oraclelettres.data.BirthRepository
import com.kim.oraclelettres.data.LetterRepository
import com.kim.oraclelettres.data.SettingsRepository
import com.kim.oraclelettres.data.TreeRepository
import com.kim.oraclelettres.data.db.OracleDatabase
import com.kim.oraclelettres.data.model.Letter
import com.kim.oraclelettres.data.model.TreeData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Éclat d'un chemin selon le nombre de méditations terminées de sa lettre (CLAUDE.md, Mon ciel) :
 * 0 → éteint (pâle) ; 1-2 → allumé, faible ; 3-6 → doré ; 7 et plus → or vif, avec des étoiles.
 */
fun pathGlowFor(count: Int): Float = when {
    count <= 0 -> 0f
    count < 3 -> 0.25f
    count < 7 -> 0.85f
    else -> 1.25f
}

/** Lumière à l'intérieur du tube : 1-2 méditations → un peu, 3-6 → plus, 7 et plus → plein. */
fun pathFillFor(count: Int): Float = when {
    count <= 0 -> 0f
    count < 3 -> 0.3f
    count < 7 -> 0.6f
    else -> 1f
}

const val SPARKLE_FROM = 7   // nombre de méditations à partir duquel le chemin scintille

/** Essai (version debug) : appui long pour voir tous les chemins à 0, 1, 3 puis 7 méditations. */
private val TEST_LEVELS = listOf(0, 1, 3, 7)

/** Un chemin ou une sphère touchés dans Mon ciel. */
sealed interface SkySelection {
    data class PathOf(val letterId: Int) : SkySelection
    data class Sphere(val sefiraId: Int) : SkySelection
}

class SkyViewModel(
    application: Application,
    savedStateHandle: SavedStateHandle
) : AndroidViewModel(application) {

    /** Lettre dont le chemin vient d'être allumé (en sortant d'une méditation) ; 0 = aucune. */
    val light: Int = savedStateHandle["light"] ?: 0

    /** Le message des 22 chemins : déjà montré ? (en essai, seulement le temps de l'écran) */
    private val _completeSeen = MutableStateFlow(true)
    val completeSeen: StateFlow<Boolean> = _completeSeen.asStateFlow()
    private var completeSeenForReal = true

    fun closeComplete() {
        _completeSeen.value = true
        if (_testLevel.value == null) {
            completeSeenForReal = true
            viewModelScope.launch { SettingsRepository.setSkyCompleteSeen(getApplication()) }
        }
    }

    private val _tree = MutableStateFlow<TreeData?>(null)
    val tree: StateFlow<TreeData?> = _tree.asStateFlow()

    private val _letters = MutableStateFlow<List<Letter>>(emptyList())
    val letters: StateFlow<List<Letter>> = _letters.asStateFlow()

    /** Ce que l'on a touché : un chemin (sa lettre) ou une sphère ; null = rien. */
    private val _selected = MutableStateFlow<SkySelection?>(null)
    val selected: StateFlow<SkySelection?> = _selected.asStateFlow()

    fun select(selection: SkySelection?) {
        _selected.value = selection
    }

    /** null = les vraies méditations ; sinon le nombre d'essai donné à toutes les lettres. */
    private val _testLevel = MutableStateFlow<Int?>(null)
    val testLevel: StateFlow<Int?> = _testLevel.asStateFlow()

    /** Nombre de méditations terminées, par lettre. */
    val counts: StateFlow<Map<Int, Int>> = combine(
        OracleDatabase.get(application).meditationDao().observeCompletedCounts(),
        _testLevel
    ) { real, test ->
        if (test != null) (1..22).associateWith { test } else real.associate { it.letterId to it.count }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    /** La lettre de naissance (lettre du mois), si la date est donnée : son chemin porte une petite étoile. */
    val birthLetter: StateFlow<Int?> = SettingsRepository.birth(application)
        .map { b -> b?.let { (date, evening) -> BirthRepository.portrait(getApplication(), date, evening).month.letter } }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** L'introduction s'affiche à la première ouverture (puis par « ? »). */
    private val _showIntro = MutableStateFlow(false)
    val showIntro: StateFlow<Boolean> = _showIntro.asStateFlow()

    init {
        viewModelScope.launch {
            val app = getApplication<Application>()
            _tree.value = withContext(Dispatchers.IO) { TreeRepository.getTree(app) }
            _letters.value = withContext(Dispatchers.IO) { LetterRepository.getLetters(app) }
            if (!SettingsRepository.skyIntroSeen(app)) _showIntro.value = true
            completeSeenForReal = SettingsRepository.skyCompleteSeen(app)
            _completeSeen.value = completeSeenForReal
        }
    }

    fun openIntro() {
        _showIntro.value = true
    }

    fun closeIntro() {
        _showIntro.value = false
        viewModelScope.launch { SettingsRepository.setSkyIntroSeen(getApplication()) }
    }

    fun nextTestLevel() {
        val i = TEST_LEVELS.indexOf(_testLevel.value)
        _testLevel.value = if (i == TEST_LEVELS.lastIndex) null else TEST_LEVELS[i + 1]
        // En essai, le message des 22 chemins peut se revoir ; en revenant au vrai ciel, l'état réel
        _completeSeen.value = if (_testLevel.value == null) completeSeenForReal else false
    }
}
