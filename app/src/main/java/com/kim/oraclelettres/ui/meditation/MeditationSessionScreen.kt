package com.kim.oraclelettres.ui.meditation

import androidx.activity.compose.BackHandler
import android.os.SystemClock
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import com.kim.oraclelettres.data.model.Letter
import com.kim.oraclelettres.ui.draw.NoteBlock
import com.kim.oraclelettres.ui.draw.NoteDialog
import com.kim.oraclelettres.ui.theme.GoldLight
import kotlin.math.sin
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kim.oraclelettres.R
import com.kim.oraclelettres.data.Language
import com.kim.oraclelettres.ui.components.StarryBackground
import com.kim.oraclelettres.ui.draw.PillButton
import com.kim.oraclelettres.ui.theme.CormorantGaramond
import com.kim.oraclelettres.ui.theme.FrankRuhlLibre
import com.kim.oraclelettres.ui.theme.Gold
import com.kim.oraclelettres.ui.theme.GoldBrush
import com.kim.oraclelettres.ui.theme.GoldParticle
import com.kim.oraclelettres.ui.theme.Ivory
import com.kim.oraclelettres.ui.theme.IvoryLight
import com.kim.oraclelettres.ui.theme.NightCenter
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min

// Disposition, en fraction de la hauteur de l'écran
private const val LETTER_FONT = 0.34f     // taille de la lettre
private const val LETTER_TOP = 0.18f      // haut de la lettre
private const val WORD_TOP = 0.67f        // « Inspirez », « Retenez », « Expirez » (07/12 : 0,62 touché par la jambe de Qoph agrandie)

private const val SMALL = 0.95f           // lettre à poumons vides (07/12 : 0,85 trop petite)
private const val BIG = 1.55f             // lettre à poumons pleins (07/12 : 1,15 ne grandissait pas assez)
private const val WORD_FADE_S = 0.8f      // fondu du mot, en secondes
private const val STAR_END = 0.17f        // l'étoile se pose au-dessus de « Méditation accomplie »
private const val END_TOP = 0.25f         // haut de l'écran de fin

/** « La lettre qui respire » : la lettre en grand suit la respiration choisie. */
@Composable
fun MeditationSessionScreen(
    onBack: () -> Unit,
    onSky: (letterId: Int) -> Unit,
    viewModel: MeditationSessionViewModel = viewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var askStop by remember { mutableStateOf(false) }
    var editing by rememberSaveable { mutableStateOf(false) }

    // L'écran reste allumé pendant la séance
    val view = LocalView.current
    DisposableEffect(Unit) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }

    // L'application passe en arrière-plan : la séance se met en pause
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { viewModel.pause() }

    fun askToStop() {
        viewModel.pause()
        askStop = true
    }
    BackHandler { if (state.finished) onBack() else askToStop() }

    // Un compteur d'images : il fait relire l'horloge de la séance à chaque image
    val frame by produceState(0L) { while (true) withFrameMillis { value = it } }

    StarryBackground {
        val letter = state.letter ?: return@StarryBackground
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val h = maxHeight
            val density = LocalDensity.current
            val letterFont = with(density) { (h * LETTER_FONT).toSp() }

            val active = frame.let { viewModel.activeMs() }
            val t = active - LEAD_IN_MS

            // La fin : la lettre devient une étoile qui monte, puis l'écran de fin
            if (state.finished) {
                val sinceEnd = frame.let { (SystemClock.elapsedRealtime() - state.finishedAt) / 1000f }
                EndScene(
                    letter = letter,
                    letterFont = letterFont,
                    height = h,
                    seconds = sinceEnd,
                    state = state,
                    onEditNote = { editing = true },
                    onSky = { onSky(letter.id) },
                    onBack = onBack
                )
                return@BoxWithConstraints
            }

            // L'échelle de la lettre et la force de son halo (0 → 1)
            var appear = 1f
            var scale: Float
            var glow: Float
            var word: Int? = null
            var wordAlpha = 0f
            if (t < 0) {
                appear = (active.toFloat() / LEAD_IN_MS).coerceIn(0f, 1f)
                scale = SMALL; glow = 0.15f * appear
            } else {
                val m = state.rhythm.breathAt(t)
                val e = FastOutSlowInEasing.transform(m.progress)
                when (m.kind) {
                    BreathKind.INHALE -> { scale = SMALL + (BIG - SMALL) * e; glow = 0.15f + 0.85f * e }
                    BreathKind.EXHALE -> { scale = BIG - (BIG - SMALL) * e; glow = 1f - 0.85f * e }
                    BreathKind.HOLD -> {
                        // immobile, le halo pulse doucement (une pulsation toutes les 2 s)
                        scale = BIG
                        val s = m.progress * m.seconds
                        glow = 0.85f + 0.15f * cos(2f * PI.toFloat() * s / 2f)
                    }
                    BreathKind.HOLD_EMPTY -> { scale = SMALL; glow = 0.05f }
                }
                word = m.kind.word
                val s = m.progress * m.seconds
                wordAlpha = min(s / WORD_FADE_S, (m.seconds - s) / WORD_FADE_S).coerceIn(0f, 1f)
            }

            Text(
                text = letter.char,
                textAlign = TextAlign.Center,
                style = TextStyle(
                    brush = GoldBrush,
                    fontFamily = FrankRuhlLibre,
                    fontWeight = FontWeight.Bold,
                    fontSize = letterFont,
                    lineHeight = letterFont,
                    shadow = Shadow(
                        color = GoldParticle.copy(alpha = (0.2f + 0.6f * glow) * appear),
                        blurRadius = with(density) { (6 + 36 * glow).dp.toPx() }
                    )
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .offset(y = h * LETTER_TOP)
                    .graphicsLayer { alpha = appear; scaleX = scale; scaleY = scale }
            )

            // Le mot de la phase, en fondu ; « En pause » ; ou la fin
            val caption = when {
                state.paused -> stringResource(R.string.session_paused)
                word != null -> stringResource(word)
                else -> ""
            }
            Text(
                text = caption,
                textAlign = TextAlign.Center,
                style = TextStyle(
                    fontFamily = CormorantGaramond,
                    fontStyle = FontStyle.Italic,
                    fontSize = 24.sp,
                    letterSpacing = 0.08.em,
                    color = IvoryLight.copy(alpha = if (state.paused) 0.9f else 0.85f * wordAlpha)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .offset(y = h * WORD_TOP)
            )

            // En bas : l'intention, le temps restant, les commandes
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 32.dp, vertical = 20.dp)
            ) {
                Text(
                    text = Language.quote(letter.meditation.intention),
                    textAlign = TextAlign.Center,
                    style = TextStyle(
                        fontFamily = CormorantGaramond,
                        fontStyle = FontStyle.Italic,
                        fontSize = 17.sp,
                        lineHeight = 22.sp,
                        color = Ivory.copy(alpha = 0.5f)
                    )
                )
                run {
                    if (state.showTime) {
                        val left = ((LEAD_IN_MS + state.breathingMs - active + 999) / 1000).coerceAtLeast(0)
                        Text(
                            text = "%d:%02d".format(left / 60, left % 60),
                            style = TextStyle(
                                fontFamily = CormorantGaramond,
                                fontSize = 16.sp,
                                fontFeatureSettings = "lnum",
                                color = Ivory.copy(alpha = 0.45f)
                            ),
                            modifier = Modifier.padding(top = 14.dp)
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(36.dp),
                        modifier = Modifier.padding(top = 10.dp)
                    ) {
                        SmallCommand(
                            text = stringResource(if (state.paused) R.string.session_resume else R.string.session_pause),
                            onClick = { if (state.paused) viewModel.resume() else viewModel.pause() }
                        )
                        SmallCommand(text = stringResource(R.string.session_stop), onClick = ::askToStop)
                    }
                }
            }
        }

        if (editing) {
            NoteDialog(
                initial = state.note.orEmpty(),
                onSave = { viewModel.saveNote(it); editing = false },
                onDismiss = { editing = false }
            )
        }
        if (askStop) {
            AlertDialog(
                onDismissRequest = { askStop = false; viewModel.resume() },
                title = { Text(stringResource(R.string.session_stop_title), style = TextStyle(fontFamily = CormorantGaramond, fontSize = 22.sp, color = Gold)) },
                text = { Text(stringResource(R.string.session_stop_text), style = TextStyle(fontFamily = CormorantGaramond, fontSize = 18.sp, color = Ivory)) },
                confirmButton = {
                    TextButton(onClick = { askStop = false; viewModel.stop(); onBack() }) {
                        Text(stringResource(R.string.session_stop_confirm))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { askStop = false; viewModel.resume() }) {
                        Text(stringResource(R.string.session_continue))
                    }
                },
                containerColor = NightCenter
            )
        }
    }
}

@Composable
private fun SmallCommand(text: String, onClick: () -> Unit) {
    Text(
        text = text,
        style = TextStyle(fontFamily = CormorantGaramond, fontSize = 18.sp, letterSpacing = 0.05.em, color = Ivory.copy(alpha = 0.7f)),
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    )
}

/**
 * La fin de la méditation : la lettre rapetisse et devient une étoile qui monte lentement
 * et reste au-dessus de « Méditation accomplie », de la note et de « Revenir ».
 * (Provisoire : quand Mon ciel existera, l'étoile y mènera.)
 */
@Composable
private fun BoxScope.EndScene(
    letter: Letter,
    letterFont: TextUnit,
    height: Dp,
    seconds: Float,
    state: SessionState,
    onEditNote: () -> Unit,
    onSky: () -> Unit,
    onBack: () -> Unit
) {
    fun step(from: Float, length: Float) = ((seconds - from) / length).coerceIn(0f, 1f)

    // 0 → 1,2 s : la lettre rapetisse et s'efface
    val shrink = FastOutSlowInEasing.transform(step(0f, 1.2f))
    if (shrink < 1f) {
        Text(
            text = letter.char,
            textAlign = TextAlign.Center,
            style = TextStyle(
                brush = GoldBrush,
                fontFamily = FrankRuhlLibre,
                fontWeight = FontWeight.Bold,
                fontSize = letterFont,
                lineHeight = letterFont,
                shadow = Shadow(GoldParticle.copy(alpha = 0.5f), blurRadius = 30f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .offset(y = height * LETTER_TOP)
                .graphicsLayer {
                    alpha = 1f - shrink
                    val k = SMALL * (1f - 0.9f * shrink)
                    scaleX = k; scaleY = k
                }
        )
    }

    // 0,6 s : l'étoile naît au cœur de la lettre ; 1,2 → 6,2 s : elle monte lentement en grandissant,
    // puis reste posée au-dessus de « Méditation accomplie » et scintille doucement
    val starAlpha = step(0.6f, 0.6f)
    val rise = FastOutSlowInEasing.transform(step(1.2f, 5f))
    if (starAlpha > 0f) {
        val twinkle = (0.4f + 0.6f * rise) * (1f + 0.08f * sin(seconds * 2.5f))
        Canvas(Modifier.fillMaxSize()) {
            val startY = size.height * (LETTER_TOP + LETTER_FONT * 0.55f)
            val endY = size.height * STAR_END
            val c = Offset(size.width / 2f, startY + (endY - startY) * rise)
            val glow = 80.dp.toPx() * twinkle
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(GoldParticle.copy(alpha = 0.55f * starAlpha), Color.Transparent),
                    center = c,
                    radius = glow
                ),
                radius = glow,
                center = c
            )
            drawPath(starPath(c, 36.dp.toPx() * twinkle, 6.5.dp.toPx() * twinkle), GoldLight.copy(alpha = starAlpha))
            drawCircle(IvoryLight.copy(alpha = starAlpha), radius = 2.2.dp.toPx(), center = c)
        }
    }

    // ≈ 5,2 s : l'écran de fin
    val end = step(5.2f, 1.5f)
    if (end > 0f) {
        val small = with(LocalDensity.current) { 64.dp.toSp() }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(start = 32.dp, end = 32.dp, top = height * END_TOP, bottom = 24.dp)
                .graphicsLayer { alpha = end }
        ) {
            Text(
                text = stringResource(R.string.session_done),
                textAlign = TextAlign.Center,
                style = TextStyle(
                    fontFamily = CormorantGaramond,
                    fontStyle = FontStyle.Italic,
                    fontSize = 28.sp,
                    letterSpacing = 0.05.em,
                    color = IvoryLight
                )
            )
            Text(
                text = letter.char,
                style = TextStyle(
                    brush = GoldBrush,
                    fontFamily = FrankRuhlLibre,
                    fontWeight = FontWeight.Bold,
                    fontSize = small,
                    lineHeight = small,
                    shadow = Shadow(GoldParticle.copy(alpha = 0.45f), blurRadius = 24f)
                ),
                modifier = Modifier.padding(top = 24.dp)
            )
            Text(
                text = letter.name.uppercase(),
                style = TextStyle(
                    fontFamily = CormorantGaramond,
                    fontSize = 16.sp,
                    letterSpacing = 0.45.em,
                    color = Ivory.copy(alpha = 0.9f)
                ),
                modifier = Modifier.padding(top = 8.dp)
            )
            Text(
                text = stringResource(R.string.meditation_summary, state.minutes, stringResource(state.rhythm.label)),
                style = TextStyle(
                    fontFamily = CormorantGaramond,
                    fontSize = 16.sp,
                    fontFeatureSettings = "lnum",
                    color = Gold
                ),
                modifier = Modifier.padding(top = 6.dp)
            )
            // La prière de la lettre, sous un petit filet d'or (20/11)
            state.prayer?.let { prayer ->
                Box(Modifier.padding(top = 22.dp, bottom = 18.dp).size(width = 30.dp, height = 1.dp).background(Gold.copy(alpha = 0.6f)))
                Text(
                    text = prayer,
                    textAlign = TextAlign.Center,
                    style = TextStyle(
                        fontFamily = CormorantGaramond,
                        fontStyle = FontStyle.Italic,
                        fontSize = 18.sp,
                        lineHeight = 26.sp,
                        color = IvoryLight
                    )
                )
            }
            if (state.meditationId != 0L) {
                NoteBlock(note = state.note, onEdit = onEditNote)
            }
            PillButton(
                text = stringResource(R.string.session_see_sky),
                onClick = onSky,
                modifier = Modifier.padding(top = 20.dp)
            )
            Text(
                text = stringResource(R.string.session_back),
                style = TextStyle(fontFamily = CormorantGaramond, fontSize = 17.sp, color = Ivory.copy(alpha = 0.7f)),
                modifier = Modifier
                    .padding(top = 12.dp)
                    .clickable(onClick = onBack)
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }
    }
}

/** Une étoile à quatre branches, centrée en [c]. */
private fun starPath(c: Offset, long: Float, short: Float) = Path().apply {
    moveTo(c.x, c.y - long)
    lineTo(c.x + short, c.y - short)
    lineTo(c.x + long, c.y)
    lineTo(c.x + short, c.y + short)
    lineTo(c.x, c.y + long)
    lineTo(c.x - short, c.y + short)
    lineTo(c.x - long, c.y)
    lineTo(c.x - short, c.y - short)
    close()
}
