package com.kim.oraclelettres.ui.meditation

import androidx.annotation.StringRes
import com.kim.oraclelettres.R
import com.kim.oraclelettres.data.model.MeditationAmbiance
import com.kim.oraclelettres.data.model.MeditationRhythm

/** Les moments d'une respiration. */
enum class BreathKind(@param:StringRes val word: Int) {
    INHALE(R.string.breath_inhale),          // la lettre grandit
    HOLD(R.string.breath_hold),              // poumons pleins : immobile, le halo pulse
    EXHALE(R.string.breath_exhale),          // la lettre rapetisse
    HOLD_EMPTY(R.string.breath_hold)         // poumons vides : petite et immobile, halo très faible
}

data class BreathPhase(val kind: BreathKind, val seconds: Int)

/** Les phases d'un cycle de respiration, selon le rythme choisi (CLAUDE.md, « Méditation »). */
val MeditationRhythm.phases: List<BreathPhase>
    get() = when (this) {
        MeditationRhythm.GENTLE -> listOf(
            BreathPhase(BreathKind.INHALE, 4), BreathPhase(BreathKind.HOLD, 2), BreathPhase(BreathKind.EXHALE, 6)
        )
        MeditationRhythm.COHERENCE -> listOf(
            BreathPhase(BreathKind.INHALE, 5), BreathPhase(BreathKind.EXHALE, 5)
        )
        MeditationRhythm.SQUARE -> listOf(
            BreathPhase(BreathKind.INHALE, 4), BreathPhase(BreathKind.HOLD, 4),
            BreathPhase(BreathKind.EXHALE, 4), BreathPhase(BreathKind.HOLD_EMPTY, 4)
        )
        MeditationRhythm.DEEP -> listOf(
            BreathPhase(BreathKind.INHALE, 4), BreathPhase(BreathKind.HOLD, 7), BreathPhase(BreathKind.EXHALE, 8)
        )
    }

@get:StringRes
val MeditationRhythm.label: Int
    get() = when (this) {
        MeditationRhythm.GENTLE -> R.string.rhythm_gentle
        MeditationRhythm.COHERENCE -> R.string.rhythm_coherence
        MeditationRhythm.SQUARE -> R.string.rhythm_square
        MeditationRhythm.DEEP -> R.string.rhythm_deep
    }

@get:StringRes
val MeditationRhythm.detail: Int
    get() = when (this) {
        MeditationRhythm.GENTLE -> R.string.rhythm_gentle_detail
        MeditationRhythm.COHERENCE -> R.string.rhythm_coherence_detail
        MeditationRhythm.SQUARE -> R.string.rhythm_square_detail
        MeditationRhythm.DEEP -> R.string.rhythm_deep_detail
    }

/** Les durées proposées, en minutes. */
val MEDITATION_DURATIONS = listOf(3, 5, 10, 15)

@get:StringRes
val MeditationAmbiance.label: Int
    get() = when (this) {
        MeditationAmbiance.SILENCE -> R.string.ambiance_silence
        MeditationAmbiance.WATER -> R.string.ambiance_water
        MeditationAmbiance.BIRDS -> R.string.ambiance_birds
    }

/** La durée d'un cycle complet de respiration, en millisecondes. */
val MeditationRhythm.cycleMs: Long
    get() = phases.sumOf { it.seconds } * 1000L

/**
 * Où en est la respiration au temps [ms] (compté depuis la première inspiration) :
 * la phase, l'avancement dans la phase (0 → 1), et un numéro qui change à chaque phase.
 */
data class BreathMoment(val kind: BreathKind, val progress: Float, val seconds: Int, val index: Int)

fun MeditationRhythm.breathAt(ms: Long): BreathMoment {
    val cycle = cycleMs
    val cycleNumber = (ms / cycle).toInt()
    var inCycle = ms % cycle
    phases.forEachIndexed { i, phase ->
        val len = phase.seconds * 1000L
        if (inCycle < len) {
            return BreathMoment(phase.kind, inCycle.toFloat() / len, phase.seconds, cycleNumber * phases.size + i)
        }
        inCycle -= len
    }
    val last = phases.last()
    return BreathMoment(last.kind, 1f, last.seconds, cycleNumber * phases.size + phases.lastIndex)
}
