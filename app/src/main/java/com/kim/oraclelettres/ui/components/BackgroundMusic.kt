package com.kim.oraclelettres.ui.components

import android.content.Context
import android.media.AudioManager
import android.media.MediaPlayer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.NavController
import androidx.navigation.compose.currentBackStackEntryAsState
import com.kim.oraclelettres.R
import com.kim.oraclelettres.data.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlin.math.sqrt

/** Volume de la musique de fond (assez bas, à régler à l'oreille). */
private const val MUSIC_VOLUME = 0.2f
/** Fondus (26/11) : la coupure en 1,5 s était trop nette en entrant dans un tirage. */
private const val FADE_OUT_MS = 3500L
private const val FADE_IN_MS = 2500L
private const val FADE_STEP_MS = 50L

/**
 * La musique de fond (26/11) : « Sacred Echoes » de JamesFrancoJr (Pixabay), en boucle.
 * Elle attend la fin du tonnerre du démarrage, se tait en fondu pendant les tirages qui
 * demandent de la concentration (lettre du jour, pectoral, méditation) et reprend au retour,
 * là où elle s'était arrêtée. Muette en silencieux et en vibreur, en pause en arrière-plan.
 */
object BackgroundMusic {

    /** Vrai tant que le démarrage n'a pas décidé, puis pendant le tonnerre. */
    val holdForStartup = MutableStateFlow(true)

    private var player: MediaPlayer? = null
    private var volume = 0f
    private var fadeJob: Job? = null
    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    fun setPlaying(context: Context, play: Boolean) {
        fadeJob?.cancel()
        if (play) {
            val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            if (audio.ringerMode != AudioManager.RINGER_MODE_NORMAL) return
            val p = player ?: MediaPlayer.create(context.applicationContext, R.raw.musique)?.apply {
                isLooping = true
                setVolume(0f, 0f)
                volume = 0f
            }?.also { player = it } ?: return
            if (!p.isPlaying) p.start()
        }
        val p = player ?: return
        // Courbe douce pour l'oreille : on fait varier la racine du volume, pas le volume
        // (un fondu linéaire semble rester fort puis tomber d'un coup à la fin)
        val from = sqrt(volume)
        val to = sqrt(if (play) MUSIC_VOLUME else 0f)
        val steps = ((if (play) FADE_IN_MS else FADE_OUT_MS) / FADE_STEP_MS).toInt()
        fadeJob = scope.launch {
            for (i in 1..steps) {
                delay(FADE_STEP_MS)
                val r = from + (to - from) * i / steps
                volume = r * r
                p.setVolume(volume, volume)
            }
            if (!play) p.pause()
        }
    }

    /** Réglage éteint : on lâche le lecteur (il sera recréé si on rallume). */
    fun release() {
        fadeJob?.cancel()
        player?.release()
        player = null
        volume = 0f
    }
}

/** Musique des tirages (07/12) : départ dans le morceau et fondus d'entrée et de sortie. */
private const val REVEAL_START_MS = 16_000
private const val REVEAL_FADE_MS = 2000L
/** Plus fort que la musique de fond : à 20 %, elle paraissait faible après le tintement (joué à 100 %). */
private const val REVEAL_VOLUME = 0.5f

/**
 * La musique des tirages (07/12) : « Sacred Echoes » à partir de 0:16, après le tintement
 * de la lettre du jour (révélation et lecture) et dès « Interroger le pectoral » (le haut-parleur la coupe
 * et la relance), en boucle. Un lecteur à part de la musique de fond, qui reste coupée sur l'écran
 * de la lettre du jour. Muette en silencieux et en vibreur.
 */
object RevealMusic {

    /** Vrai dès que la musique a vraiment démarré (pas en silencieux ni réglage éteint), jusqu'à l'arrêt. */
    val started = MutableStateFlow(false)

    private var player: MediaPlayer? = null
    private var volume = 0f
    private var fadeJob: Job? = null
    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    fun start(context: Context) {
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        if (audio.ringerMode != AudioManager.RINGER_MODE_NORMAL) return
        fadeJob?.cancel()
        player?.release()
        val p = MediaPlayer.create(context.applicationContext, R.raw.musique) ?: return
        player = p
        volume = 0f
        p.isLooping = true
        p.setVolume(0f, 0f)
        p.seekTo(REVEAL_START_MS)
        p.start()
        started.value = true
        fadeTo(p, REVEAL_VOLUME) {}
    }

    /** Le haut-parleur barré : fondu de sortie, puis pause (la reprise repart du même endroit). */
    fun pause() {
        val p = player ?: return
        fadeTo(p, 0f) { p.pause() }
    }

    fun resume() {
        val p = player ?: return
        if (!p.isPlaying) p.start()
        fadeTo(p, REVEAL_VOLUME) {}
    }

    /** Fondu de sortie, puis le lecteur est lâché. */
    fun stop() {
        started.value = false
        val p = player ?: return
        fadeTo(p, 0f) {
            p.release()
            if (player === p) player = null
        }
    }

    // Même courbe douce que la musique de fond : on fait varier la racine du volume
    private fun fadeTo(p: MediaPlayer, target: Float, then: () -> Unit) {
        fadeJob?.cancel()
        val from = sqrt(volume)
        val to = sqrt(target)
        val steps = (REVEAL_FADE_MS / FADE_STEP_MS).toInt()
        fadeJob = scope.launch {
            for (i in 1..steps) {
                delay(FADE_STEP_MS)
                val r = from + (to - from) * i / steps
                volume = r * r
                p.setVolume(volume, volume)
            }
            then()
        }
    }
}

/** Routes où la musique se tait : les tirages qui demandent de la concentration. */
private val QUIET_ROUTES = setOf("draw", "breastplate", "meditate", "meditation")

/** Décide à chaque changement d'écran, de réglage ou de premier plan si la musique joue. */
@Composable
fun BackgroundMusicEffect(navController: NavController) {
    val context = LocalContext.current
    val entry by navController.currentBackStackEntryAsState()
    val route = entry?.destination?.route?.substringBefore('?')?.substringBefore('/')
    val enabled by SettingsRepository.backgroundMusic(context).collectAsState(initial = null)
    val hold by BackgroundMusic.holdForStartup.collectAsState()
    val lifecycle by LocalLifecycleOwner.current.lifecycle.currentStateFlow.collectAsState()
    val foreground = lifecycle.isAtLeast(Lifecycle.State.STARTED)

    LaunchedEffect(route, enabled, hold, foreground) {
        when {
            enabled == null -> Unit   // réglage pas encore lu
            enabled == false -> BackgroundMusic.release()
            else -> BackgroundMusic.setPlaying(
                context,
                play = foreground && !hold && route != null && route !in QUIET_ROUTES
            )
        }
    }
}
