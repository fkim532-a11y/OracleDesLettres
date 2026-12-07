package com.kim.oraclelettres.ui.journal

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.kim.oraclelettres.data.BirthEntry
import com.kim.oraclelettres.data.BirthRepository
import com.kim.oraclelettres.data.LetterRepository
import com.kim.oraclelettres.data.NameRepository
import com.kim.oraclelettres.data.RootRepository
import com.kim.oraclelettres.data.db.DrawEntity
import com.kim.oraclelettres.data.db.MeditationEntity
import com.kim.oraclelettres.data.db.OracleDatabase
import com.kim.oraclelettres.data.model.BirthData
import com.kim.oraclelettres.data.model.BirthPortrait
import com.kim.oraclelettres.data.model.DrawTheme
import com.kim.oraclelettres.data.model.DrawType
import com.kim.oraclelettres.data.model.Letter
import com.kim.oraclelettres.data.model.NameTranscription
import com.kim.oraclelettres.data.model.NameView
import com.kim.oraclelettres.data.model.Root
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

/** Une entrée du journal : un tirage ou une méditation. */
sealed interface JournalEntry {
    val timestamp: Long
    val key: String
}

/** Un portrait de naissance gardé : recalculé à partir de la date (le prochain anniversaire suit aujourd'hui). */
data class BirthView(val date: LocalDate, val afterSunset: Boolean, val portrait: BirthPortrait, val data: BirthData, val name: NameTranscription? = null)

/** Un tirage et ses lettres ; pour un prénom ou une naissance, aussi ce qu'il faut pour l'afficher. */
data class JournalItem(
    val draw: DrawEntity,
    val letters: List<Letter>,
    val name: NameView? = null,
    val birth: BirthView? = null
) : JournalEntry {
    override val timestamp get() = draw.timestamp
    override val key get() = "d${draw.id}"
}

/** Une méditation terminée et sa lettre. */
data class MeditationItem(val meditation: MeditationEntity, val letter: Letter) : JournalEntry {
    override val timestamp get() = meditation.timestamp
    override val key get() = "m${meditation.id}"
}

enum class JournalFilter { ALL, FAVORITES }

/** La sorte d'entrée, pour le second filtre du journal (24/11). */
enum class JournalKind { DAILY, ROOT, NAME, BIRTH, MEDITATION }

/** Seuls la lettre du jour et le pectoral ont un thème. */
val JournalKind.hasTheme get() = this == JournalKind.DAILY || this == JournalKind.ROOT

private fun Application.toItem(draw: DrawEntity): JournalItem {
    val all = LetterRepository.getLetters(this)
    // Pour un prénom, 0 sépare deux mots : il n'a pas de fiche et disparaît de la liste des lettres
    val name = if (draw.type == DrawType.NAME) NameRepository.restore(this, draw.inputText.orEmpty(), draw.letters) else null
    val birth = if (draw.type == DrawType.BIRTH) BirthEntry.parse(draw.inputText)?.let { (date, evening) ->
        // Une autre personne : son prénom, retranscrit en lettres hébraïques
        val person = BirthEntry.person(draw.inputText)?.trim()
        val personName = if (person.isNullOrBlank()) null else NameRepository.transcribe(this, person)
        BirthView(date, evening, BirthRepository.portrait(this, date, evening), BirthRepository.get(this), personName)
    } else null
    return JournalItem(draw, draw.letters.mapNotNull { id -> all.firstOrNull { it.id == id } }, name, birth)
}

private fun Application.toItem(meditation: MeditationEntity): MeditationItem? =
    LetterRepository.getLetters(this).firstOrNull { it.id == meditation.letterId }?.let { MeditationItem(meditation, it) }

/**
 * La liste du journal, du plus récent au plus ancien, avec le filtre Tous / Favoris.
 * Les méditations n'ont pas de favori : elles n'apparaissent que dans « Tous ».
 */
class JournalViewModel(application: Application) : AndroidViewModel(application) {

    private val dao = OracleDatabase.get(application).drawDao()
    private val meditationDao = OracleDatabase.get(application).meditationDao()

    private val _filter = MutableStateFlow(JournalFilter.ALL)
    val filter: StateFlow<JournalFilter> = _filter.asStateFlow()

    private val _kind = MutableStateFlow<JournalKind?>(null)
    val kind: StateFlow<JournalKind?> = _kind.asStateFlow()
    private val _theme = MutableStateFlow<DrawTheme?>(null)
    val theme: StateFlow<DrawTheme?> = _theme.asStateFlow()

    /** Les entrées chargées de la base (Tous ou Favoris), avant le filtre par sorte et par thème. */
    @OptIn(ExperimentalCoroutinesApi::class)
    private val loaded: kotlinx.coroutines.flow.Flow<List<JournalEntry>> = _filter
        .flatMapLatest { f ->
            if (f == JournalFilter.ALL) {
                combine(dao.observeAll(), meditationDao.observeAll()) { draws, meditations ->
                    (draws.map { application.toItem(it) } + meditations.mapNotNull { application.toItem(it) })
                        .sortedByDescending { it.timestamp }
                }
            } else {
                dao.observeFavorites().map { draws -> draws.map { application.toItem(it) } }
            }
        }
        .flowOn(Dispatchers.IO)

    /** La liste filtrée par sorte et par thème ; null tant que la base n'a pas répondu. */
    val items: StateFlow<List<JournalEntry>?> = combine(loaded, _kind, _theme) { list, kind, theme ->
        list.filter { entry ->
            val entryKind = when (entry) {
                is MeditationItem -> JournalKind.MEDITATION
                is JournalItem -> when (entry.draw.type) {
                    DrawType.DAILY -> JournalKind.DAILY
                    DrawType.ROOT -> JournalKind.ROOT
                    DrawType.NAME -> JournalKind.NAME
                    DrawType.BIRTH -> JournalKind.BIRTH
                }
            }
            (kind == null || entryKind == kind) &&
                (theme == null || (entry is JournalItem && entry.draw.theme == theme))
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun setFilter(filter: JournalFilter) {
        _filter.value = filter
    }

    /** Toucher la pastille déjà choisie revient à tout ; le thème s'efface si la sorte n'en a pas. */
    fun toggleKind(kind: JournalKind) {
        _kind.value = if (_kind.value == kind) null else kind
        if (_kind.value?.hasTheme != true) _theme.value = null
    }

    fun toggleTheme(theme: DrawTheme) {
        _theme.value = if (_theme.value == theme) null else theme
    }

    fun toggleFavorite(draw: DrawEntity) {
        viewModelScope.launch { dao.updateFavorite(draw.id, !draw.favorite) }
    }
}

/** Le détail d'une entrée : lecture, note, favori, suppression. */
class JournalDetailViewModel(
    application: Application,
    savedStateHandle: SavedStateHandle
) : AndroidViewModel(application) {

    private val dao = OracleDatabase.get(application).drawDao()
    private val drawId: Long = checkNotNull(savedStateHandle["drawId"])

    /** Les racines (pour relire un tirage du pectoral). */
    private val _roots = MutableStateFlow<List<Root>>(emptyList())
    val roots: StateFlow<List<Root>> = _roots.asStateFlow()

    init {
        viewModelScope.launch { _roots.value = withContext(Dispatchers.IO) { RootRepository.get(getApplication()) } }
    }

    val item: StateFlow<JournalItem?> = dao.observeById(drawId)
        .map { draw -> draw?.let { application.toItem(it) } }
        .flowOn(Dispatchers.IO)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun saveNote(text: String) {
        viewModelScope.launch { dao.updateNote(drawId, text.trim().ifEmpty { null }) }
    }

    fun toggleFavorite() {
        val draw = item.value?.draw ?: return
        viewModelScope.launch { dao.updateFavorite(drawId, !draw.favorite) }
    }

    /** Suppression définitive (après confirmation), puis [onDone] (retour à la liste). */
    fun delete(onDone: () -> Unit) {
        viewModelScope.launch {
            dao.delete(drawId)
            onDone()
        }
    }
}

/** Le détail d'une méditation : lettre, durée, rythme, intention, note, suppression. */
class MeditationDetailViewModel(
    application: Application,
    savedStateHandle: SavedStateHandle
) : AndroidViewModel(application) {

    private val dao = OracleDatabase.get(application).meditationDao()
    private val meditationId: Long = checkNotNull(savedStateHandle["meditationId"])

    val item: StateFlow<MeditationItem?> = dao.observeById(meditationId)
        .map { m -> m?.let { application.toItem(it) } }
        .flowOn(Dispatchers.IO)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun saveNote(text: String) {
        viewModelScope.launch { dao.updateNote(meditationId, text.trim().ifEmpty { null }) }
    }

    /** Suppression définitive (après confirmation), puis [onDone] (retour à la liste). */
    fun delete(onDone: () -> Unit) {
        viewModelScope.launch {
            dao.delete(meditationId)
            onDone()
        }
    }
}
