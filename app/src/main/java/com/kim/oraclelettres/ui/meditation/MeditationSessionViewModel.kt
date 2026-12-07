package com.kim.oraclelettres.ui.meditation

import android.app.Application
import android.media.MediaPlayer
import android.os.SystemClock
import android.os.VibrationEffect
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.kim.oraclelettres.R
import com.kim.oraclelettres.data.LetterRepository
import com.kim.oraclelettres.data.PrayerRepository
import com.kim.oraclelettres.data.SettingsRepository
import com.kim.oraclelettres.data.db.MeditationEntity
import com.kim.oraclelettres.data.db.OracleDatabase
import com.kim.oraclelettres.data.model.Letter
import com.kim.oraclelettres.data.model.MeditationAmbiance
import com.kim.oraclelettres.data.model.MeditationRhythm
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.kim.oraclelettres.ui.components.Vibration
import java.time.LocalDate

/** Le temps où la lettre apparaît et où la cloche sonne, avant la première inspiration. */
const val LEAD_IN_MS = 3000L

private const val AMBIANCE_VOLUME = 0.8f
private const val FADE_IN_MS = 4000L
private const val FADE_OUT_MS = 3000L
private const val FADE_STEP_MS = 50L

data class SessionState(
    val letter: Letter? = null,
    val rhythm: MeditationRhythm = MeditationRhythm.GENTLE,
    val breathingMs: Long = 0L,      // durée de la respiration, arrondie au cycle entier
    val showTime: Boolean = true,
    val paused: Boolean = false,
    val finished: Boolean = false,
    val finishedAt: Long = 0L,       // SystemClock.elapsedRealtime() à la fin (animation de l'étoile)
    val meditationId: Long = 0L,     // la méditation enregistrée dans le journal
    val note: String? = null,
    val minutes: Int = 3,
    val prayer: String? = null       // la prière de la lettre, à la fin (20/11)
)

/**
 * La séance de méditation : une horloge qui ne compte que le temps hors pause,
 * les sons (cloche, fond sonore) et la vibration à chaque phase.
 */
class MeditationSessionViewModel(
    application: Application,
    savedStateHandle: SavedStateHandle
) : AndroidViewModel(application) {

    private val letterId: Int = savedStateHandle["letterId"] ?: 1
    private val minutes: Int = savedStateHandle["minutes"] ?: 3
    private val rhythm: MeditationRhythm =
        MeditationRhythm.entries.firstOrNull { it.name == savedStateHandle.get<String>("rhythm") } ?: MeditationRhythm.GENTLE

    private val _state = MutableStateFlow(SessionState(rhythm = rhythm, minutes = minutes))
    private val dao = OracleDatabase.get(application).meditationDao()
    val state: StateFlow<SessionState> = _state.asStateFlow()

    // L'horloge : temps accumulé avant la dernière reprise + temps depuis la reprise
    private var accumulatedMs = 0L
    private var resumedAt = 0L
    private var running = false

    private var sound = true
    private var vibration = false
    private var ambiance = MeditationAmbiance.SILENCE

    private var ambiancePlayer: MediaPlayer? = null
    private var bellPlayer: MediaPlayer? = null
    private var tickJob: Job? = null
    private var fadeJob: Job? = null

    init {
        viewModelScope.launch {
            val app = getApplication<Application>()
            val letters = withContext(Dispatchers.IO) { LetterRepository.getLetters(app) }
            val prayer = withContext(Dispatchers.IO) { PrayerRepository.getPrayers(app)[letterId] }
            sound = SettingsRepository.meditationSound(app).first()
            vibration = SettingsRepository.meditationVibration(app).first()
            ambiance = SettingsRepository.meditationAmbiance(app).first()
            val showTime = SettingsRepository.meditationShowTime(app).first()

            // On finit au bout du cycle en cours : la durée est arrondie au cycle entier supérieur
            val cycleMs = rhythm.cycleMs
            val wanted = minutes * 60_000L
            val breathingMs = ((wanted + cycleMs - 1) / cycleMs) * cycleMs

            _state.update {
                it.copy(
                    letter = letters.firstOrNull { l -> l.id == letterId },
                    breathingMs = breathingMs,
                    showTime = showTime,
                    prayer = prayer
                )
            }
            start()
        }
    }

    /** Le temps écoulé hors pause, en millisecondes (lu à chaque image par l'écran). */
    fun activeMs(): Long =
        if (running) accumulatedMs + (SystemClock.elapsedRealtime() - resumedAt) else accumulatedMs

    private fun start() {
        resumedAt = SystemClock.elapsedRealtime()
        running = true
        if (sound) playBell()
        startAmbiance()
        startTicker()
    }

    fun pause() {
        val s = _state.value
        if (!running || s.finished) return
        accumulatedMs = activeMs()
        running = false
        tickJob?.cancel()
        fadeJob?.cancel()
        runCatching { ambiancePlayer?.pause() }
        _state.update { it.copy(paused = true) }
    }

    fun resume() {
        val s = _state.value
        if (running || s.finished || s.letter == null) return
        resumedAt = SystemClock.elapsedRealtime()
        running = true
        ambiancePlayer?.let { p -> runCatching { p.setVolume(AMBIANCE_VOLUME, AMBIANCE_VOLUME); p.start() } }
        _state.update { it.copy(paused = false) }
        startTicker()
    }

    /** Arrêt avant la fin : tout se tait tout de suite, la méditation ne compte pas. */
    fun stop() {
        running = false
        tickJob?.cancel()
        releaseAudio()
    }

    /** Surveille le changement de phase (vibration) et la fin de la séance. */
    private fun startTicker() {
        tickJob?.cancel()
        tickJob = viewModelScope.launch {
            var lastPhase = -1
            while (true) {
                val t = activeMs() - LEAD_IN_MS
                if (t >= _state.value.breathingMs) {
                    finish()
                    return@launch
                }
                if (t >= 0) {
                    val phase = rhythm.breathAt(t).index
                    if (phase != lastPhase) {
                        if (lastPhase != -1 || t < 200) vibrate(longArrayOf(0, 35))
                        lastPhase = phase
                    }
                }
                delay(40)
            }
        }
    }

    private suspend fun finish() {
        accumulatedMs = LEAD_IN_MS + _state.value.breathingMs
        running = false
        _state.update { it.copy(finished = true, paused = false, finishedAt = SystemClock.elapsedRealtime()) }
        // Allée jusqu'au bout : elle compte, on l'enregistre tout de suite
        val id = dao.insert(
            MeditationEntity(
                day = LocalDate.now().toString(),
                timestamp = System.currentTimeMillis(),
                letterId = letterId,
                durationMinutes = minutes,
                rhythm = rhythm,
                completed = true
            )
        )
        _state.update { it.copy(meditationId = id) }
        ambiancePlayer?.let { fadeVolume(it, AMBIANCE_VOLUME, 0f, FADE_OUT_MS) }
        stopAmbiance()
        if (sound) playBell()
        vibrate(longArrayOf(0, 300, 150, 300))
    }

    fun saveNote(text: String) {
        val id = _state.value.meditationId
        if (id == 0L) return
        val note = text.trim().ifEmpty { null }
        _state.update { it.copy(note = note) }
        viewModelScope.launch { dao.updateNote(id, note) }
    }

    // --- Sons ---

    private fun playBell() {
        bellPlayer?.release()
        bellPlayer = MediaPlayer.create(getApplication(), R.raw.cloche)?.apply {
            setOnCompletionListener { it.release(); if (bellPlayer === it) bellPlayer = null }
            start()
        }
    }

    private fun startAmbiance() {
        val resId = when (ambiance) {
            MeditationAmbiance.WATER -> R.raw.bruit_eau
            MeditationAmbiance.BIRDS -> R.raw.chant_oiseau
            MeditationAmbiance.SILENCE -> return
        }
        val player = MediaPlayer.create(getApplication(), resId) ?: return
        player.isLooping = true
        player.setVolume(0f, 0f)
        player.start()
        ambiancePlayer = player
        fadeJob?.cancel()
        fadeJob = viewModelScope.launch { fadeVolume(player, 0f, AMBIANCE_VOLUME, FADE_IN_MS) }
    }

    private suspend fun fadeVolume(player: MediaPlayer, from: Float, to: Float, durationMs: Long) {
        val steps = (durationMs / FADE_STEP_MS).toInt().coerceAtLeast(1)
        for (i in 1..steps) {
            val v = from + (to - from) * i / steps
            runCatching { player.setVolume(v, v) }
            delay(FADE_STEP_MS)
        }
    }

    private fun stopAmbiance() {
        fadeJob?.cancel()
        fadeJob = null
        ambiancePlayer?.let { runCatching { it.stop() }; it.release() }
        ambiancePlayer = null
    }

    private fun releaseAudio() {
        stopAmbiance()
        bellPlayer?.release()
        bellPlayer = null
    }

    // --- Vibration ---

    private fun vibrate(pattern: LongArray) {
        if (!vibration) return
        Vibration.play(getApplication(), VibrationEffect.createWaveform(pattern, -1))
    }

    override fun onCleared() {
        releaseAudio()
    }
}
