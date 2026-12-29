package com.kim.oraclelettres.ui.home

import android.app.Application
import android.content.Context
import android.media.AudioManager
import android.media.MediaPlayer
import com.kim.oraclelettres.R
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.kim.oraclelettres.data.LetterRepository
import com.kim.oraclelettres.data.SettingsRepository
import com.kim.oraclelettres.data.db.OracleDatabase
import com.kim.oraclelettres.data.model.DrawType
import com.kim.oraclelettres.data.TreeRepository
import com.kim.oraclelettres.data.model.TreeData
import com.kim.oraclelettres.ui.components.BackgroundMusic
import com.kim.oraclelettres.ui.components.StartupTimeline
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

private const val THUNDER_VOLUME = 0.7f

class HomeViewModel(application: Application) : AndroidViewModel(application) {

    private val _tree = MutableStateFlow<TreeData?>(null)
    val tree: StateFlow<TreeData?> = _tree.asStateFlow()

    /** Moment (en s) où commence l'animation : 0 = en entier, FINAL = directement l'état final. */
    private val _startAt = MutableStateFlow<Float?>(null)
    val startAt: StateFlow<Float?> = _startAt.asStateFlow()

    /** Le menu est-il monté ? Gardé ici pour le retrouver en revenant d'une autre page. */
    private val _menuShown = MutableStateFlow(false)
    val menuShown: StateFlow<Boolean> = _menuShown.asStateFlow()

    /** Le jour affiché : relu à chaque retour sur l'accueil (l'appli peut rester ouverte la nuit). */
    private val day = MutableStateFlow(LocalDate.now().toString())

    fun refreshDay() {
        day.value = LocalDate.now().toString()
    }

    /** La première lettre tirée aujourd'hui (au centre de la fleur), ou null. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val dailyLetter: StateFlow<String?> =
        day.flatMapLatest { OracleDatabase.get(application).drawDao().observeByDay(it) }
            .map { draws ->
                draws.firstOrNull { it.type == DrawType.DAILY }?.let { draw ->
                    LetterRepository.getLetter(application, draw.letters.first())?.char
                }
            }
            .flowOn(Dispatchers.IO)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    init {
        viewModelScope.launch {
            val app = getApplication<Application>()
            _tree.value = withContext(Dispatchers.IO) { TreeRepository.getTree(app) }
            // Animation complète une fois par jour ; les autres ouvertures arrivent à l'état final
            val today = LocalDate.now().toString()
            val skip = SettingsRepository.skipStartup(app).first()
            if (skip || SettingsRepository.lastFullStartup(app) == today) {
                _startAt.value = StartupTimeline.FINAL
                BackgroundMusic.holdForStartup.value = false   // pas de tonnerre : la musique tout de suite
            } else {
                _startAt.value = 0f
                SettingsRepository.setLastFullStartup(app, today)
            }
        }
    }

    /** Le tonnerre du démarrage (13 s), pendant que l'éclair descend l'arbre. */
    private var thunder: MediaPlayer? = null

    /**
     * L'animation commence au début : le tonnerre gronde, sauf si le réglage l'a coupé ou si le
     * téléphone est en silencieux ou en vibreur.
     */
    fun playThunder() {
        stopThunder()
        BackgroundMusic.holdForStartup.value = true   // la musique attend la fin du tonnerre
        viewModelScope.launch {
            val app = getApplication<Application>()
            val audio = app.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            if (!SettingsRepository.startupThunder(app).first() ||
                audio.ringerMode != AudioManager.RINGER_MODE_NORMAL
            ) {
                BackgroundMusic.holdForStartup.value = false
                return@launch
            }
            thunder = MediaPlayer.create(app, R.raw.tonnerre)?.apply {
                setVolume(THUNDER_VOLUME, THUNDER_VOLUME)
                setOnCompletionListener { stopThunder() }
                start()
            }
        }
    }

    /** « PASSER », l'appli en arrière-plan, ou la fin du son. */
    fun stopThunder() {
        thunder?.release()
        thunder = null
        BackgroundMusic.holdForStartup.value = false
    }

    override fun onCleared() = stopThunder()

    /** L'animation a été vue : si l'on revient sur l'accueil, on arrive à l'état final. */
    fun onStartupSeen() {
        _startAt.value = StartupTimeline.FINAL
    }

    fun showMenu(shown: Boolean) {
        _menuShown.value = shown
    }
}
