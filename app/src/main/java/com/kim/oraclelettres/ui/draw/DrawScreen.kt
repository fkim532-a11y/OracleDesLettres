package com.kim.oraclelettres.ui.draw

import android.content.Context
import android.content.pm.ApplicationInfo
import android.os.VibrationEffect
import com.kim.oraclelettres.ui.components.Vibration
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlinx.coroutines.launch
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import kotlin.random.Random
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kim.oraclelettres.ui.components.LetterRevelation
import com.kim.oraclelettres.ui.components.FaintTree
import com.kim.oraclelettres.ui.components.PageHeader
import kotlinx.coroutines.delay
import com.kim.oraclelettres.R
import com.kim.oraclelettres.data.model.TreeData
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.kim.oraclelettres.data.db.DrawEntity
import com.kim.oraclelettres.data.model.DrawTheme
import com.kim.oraclelettres.ui.theme.IvoryLight
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.runtime.mutableFloatStateOf
import kotlin.math.min
import com.kim.oraclelettres.ui.components.StarryBackground
import com.kim.oraclelettres.ui.components.RevealMusic
import com.kim.oraclelettres.ui.components.SpeakerButton
import com.kim.oraclelettres.data.SettingsRepository
import com.kim.oraclelettres.ui.theme.CormorantGaramond
import com.kim.oraclelettres.ui.theme.FrankRuhlLibre
import com.kim.oraclelettres.ui.theme.Gold
import com.kim.oraclelettres.ui.theme.GoldBrush
import com.kim.oraclelettres.ui.theme.GoldParticle
import com.kim.oraclelettres.ui.theme.Ivory
import com.kim.oraclelettres.ui.theme.NightCenter
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private val LETTER_BOX = 56.dp   // case de chaque lettre (la lettre est centrée dedans)
private val DRIFT_X = 14.dp      // amplitude de la dérive
private val DRIFT_Y = 10.dp
private val WAVE_RADIUS = 120.dp   // l'anneau de lumière au toucher, à la fin de son élargissement
private const val WAVE_MS = 900
/** Durée du tintement (`tintement.ogg`) : la musique de la révélation part après lui. */
private const val CHIME_MS = 1600L

/** Une vibration courte et douce au moment du choix (toujours, même si celle de la méditation est éteinte). */
private fun touchPulse(context: Context) = Vibration.play(context, VibrationEffect.createOneShot(40, 120))

/**
 * Le tintement de cristal au moment du choix (23/11, `outils/fabriquer_tintement.py`) :
 * muet en silencieux et en vibreur, comme le tonnerre du démarrage ; pas de réglage à part.
 */
private fun touchChime(context: Context) = playOnce(context, R.raw.tintement)

@Composable
fun DrawScreen(onBack: () -> Unit, onMeditate: (Int) -> Unit, viewModel: DrawViewModel = viewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refreshDay() }
    // Vrai seulement pour la version de test installée depuis Android Studio
    val isDebug = (LocalContext.current.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0

    // Temps écoulé (secondes), lu seulement au dessin : pas de recomposition à chaque image
    val time = produceState(0f) {
        val start = withFrameNanos { it }
        while (true) withFrameNanos { value = (it - start) / 1_000_000_000f }
    }

    // Lumière de la grille : 1 = allumée, 0 = éteinte
    val gridLight = remember { Animatable(1f) }
    // L'éclair qui ouvre la grille (08/12) : lequel, et son temps (ms) ; null = pas d'éclair
    val boltContext = LocalContext.current
    var bolt by remember { mutableStateOf<BoltKind?>(null) }
    val boltTime = remember { Animatable(0f) }
    LaunchedEffect(state.phase) {
        when (state.phase) {
            GridPhase.THEMES -> { bolt = null; gridLight.snapTo(0f) }
            GridPhase.VISIBLE -> {
                // Après le choix du thème : un éclair tiré au hasard frappe, puis les lettres s'allument à sa lumière
                gridLight.snapTo(0f)
                val kind = if (Random.nextBoolean()) BoltKind.DESCENDS else BoltKind.STRIKES
                bolt = kind
                boltTime.snapTo(0f)
                launch { delay(thunderDelayMs(kind).toLong()); playThunder(boltContext) }
                launch { delay(kind.strikeMs.toLong()); strikePulse(boltContext) }
                launch {
                    boltTime.animateTo(kind.endMs.toFloat(), tween(kind.endMs, easing = LinearEasing))
                    bolt = null
                }
                delay(lettersDelayMs(kind).toLong())
                gridLight.animateTo(1f, tween(2200, easing = FastOutSlowInEasing))
            }
            GridPhase.DIMMING -> {
                gridLight.animateTo(0f, tween(2000, easing = LinearEasing))
                viewModel.onDimmed()
            }
            GridPhase.WAITING, GridPhase.REVEAL, GridPhase.READING -> gridLight.snapTo(0f)
            GridPhase.CHOSEN -> {
                gridLight.snapTo(0f)
                delay(2600)          // la lettre se rallume, puis la révélation commence
                viewModel.onReveal()
            }
        }
    }
    // La lettre choisie se rallume
    val chosenLight by animateFloatAsState(
        targetValue = if (state.phase == GridPhase.CHOSEN) 1f else 0f,
        animationSpec = tween(1400),
        label = "chosenLight"
    )

    // Le toucher dans le noir : une vibration courte, un tintement, et une onde de lumière qui part du doigt
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var touchAt by remember { mutableStateOf<Offset?>(null) }
    val wave = remember { Animatable(0f) }     // 0 → 1 : l'onde s'élargit et s'éteint
    // La musique de la révélation (07/12) : seulement après un tirage, pendant la révélation et la
    // lecture, jusqu'au retour aux thèmes ; le haut-parleur de la lecture la coupe et la relance
    var revealMusic by remember { mutableStateOf(false) }
    var revealMuted by remember { mutableStateOf(false) }
    val revealStarted by RevealMusic.started.collectAsStateWithLifecycle()
    val revealMusicOn by SettingsRepository.revealMusic(context).collectAsStateWithLifecycle(initialValue = false)
    val lifecycle by LocalLifecycleOwner.current.lifecycle.currentStateFlow.collectAsStateWithLifecycle()
    val foreground = lifecycle.isAtLeast(Lifecycle.State.STARTED)
    LaunchedEffect(state.phase, foreground) {
        if (!foreground || state.phase == GridPhase.THEMES) revealMusic = false
    }
    LaunchedEffect(revealMusic) {
        revealMuted = false
        if (revealMusic) {
            delay(CHIME_MS)
            if (revealMusicOn) RevealMusic.start(context)
        } else RevealMusic.stop()
    }
    DisposableEffect(Unit) { onDispose { RevealMusic.stop() } }

    fun onTouch(at: Offset) {
        touchAt = at
        touchPulse(context)
        touchChime(context)
        revealMusic = true
        scope.launch {
            wave.snapTo(0f)
            wave.animateTo(1f, tween(WAVE_MS, easing = FastOutSlowInEasing))
            touchAt = null
        }
    }

    // Retour du téléphone pendant la lecture : on revient à la révélation
    BackHandler(enabled = state.phase == GridPhase.READING, onBack = viewModel::onCloseReading)
    // Devant les lettres, avant « Je suis prêt », ou pendant la révélation : retour à la liste des thèmes
    BackHandler(
        enabled = state.phase == GridPhase.VISIBLE || state.phase == GridPhase.REVEAL,
        onBack = viewModel::onBackToThemes
    )

    val density = LocalDensity.current
    val letterSize = with(density) { 34.dp.toSp() }
    val chosenSize = with(density) { 44.dp.toSp() }

    StarryBackground {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val widthPx = constraints.maxWidth.toFloat()
            val heightPx = constraints.maxHeight.toFloat()
            val boxPx = with(density) { LETTER_BOX.toPx() }
            val driftXPx = with(density) { DRIFT_X.toPx() }
            val driftYPx = with(density) { DRIFT_Y.toPx() }

            // Centre actuel d'une lettre (position de base + dérive)
            fun centerOf(star: GridStar, t: Float) = Offset(
                star.position.x * widthPx + sin(t * star.driftSpeed + star.driftPhase) * driftXPx,
                star.position.y * heightPx + cos(t * star.driftSpeed * 0.8f + star.driftPhase) * driftYPx
            )

            // Zone de toucher : active seulement dans le noir
            Box(
                Modifier
                    .fillMaxSize()
                    .pointerInput(state.phase, state.stars) {
                        if (state.phase != GridPhase.WAITING) return@pointerInput
                        // Dès que le doigt se pose (23/11) : au relâcher, le tintement venait trop tard
                        detectTapGestures(onPress = { tap ->
                            val t = time.value
                            val nearest = state.stars.minByOrNull { (centerOf(it, t) - tap).getDistance() }
                            nearest?.let {
                                onTouch(tap)
                                viewModel.onChosen(it.letter.id)
                            }
                        })
                    }
            )

            // L'éclair, sous les lettres
            bolt?.let { GridLightning(it, timeMs = { boltTime.value }, modifier = Modifier.fillMaxSize()) }

            // L'onde : un point de lumière vif sous le doigt, et un anneau fin qui s'élargit en s'effaçant
            touchAt?.let { at ->
                val ringMax = with(density) { WAVE_RADIUS.toPx() }
                val ringWidth = with(density) { 1.6.dp.toPx() }
                val glow = with(density) { 46.dp.toPx() }
                Canvas(Modifier.fillMaxSize()) {
                    val p = wave.value
                    val fade = 1f - p
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(GoldParticle.copy(alpha = 0.9f * fade * fade), GoldParticle.copy(alpha = 0f)),
                            center = at, radius = glow * (0.6f + 0.4f * p)
                        ),
                        radius = glow * (0.6f + 0.4f * p), center = at
                    )
                    drawCircle(
                        color = Gold.copy(alpha = 0.8f * fade),
                        radius = ringMax * p, center = at,
                        style = Stroke(width = ringWidth * (1f + fade))
                    )
                }
            }

            state.stars.forEach { star ->
                val isChosen = star.letter.id == state.chosenId
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .offset {
                            val c = centerOf(star, time.value)
                            IntOffset((c.x - boxPx / 2).roundToInt(), (c.y - boxPx / 2).roundToInt())
                        }
                        .size(LETTER_BOX)
                        .graphicsLayer {
                            val twinkle = 0.85f + 0.15f * sin(time.value * 1.3f + star.driftPhase)
                            alpha = if (isChosen) chosenLight else gridLight.value * twinkle
                        }
                ) {
                    Text(
                        text = star.letter.char,
                        style = TextStyle(
                            brush = GoldBrush,
                            fontFamily = FrankRuhlLibre,
                            fontWeight = FontWeight.Bold,
                            fontSize = if (isChosen) chosenSize else letterSize,
                            shadow = if (isChosen) Shadow(GoldParticle, blurRadius = 28f) else null
                        )
                    )
                }
            }

            // La liste des thèmes, avant que les lettres apparaissent : l'en-tête, l'arbre en filigrane
            // (pour qu'on ne se croie plus sur le menu, 20/11) et la liste au milieu du ciel
            AnimatedVisibility(
                visible = state.phase == GridPhase.THEMES && state.stars.isNotEmpty(),
                enter = fadeIn(tween(600)), exit = fadeOut(tween(500))
            ) {
                Box(Modifier.fillMaxSize()) {
                    state.tree?.let { FaintTree(it, Modifier.fillMaxSize()) }
                    PageHeader(title = stringResource(R.string.menu_daily), onBack = onBack, modifier = Modifier.align(Alignment.TopCenter))
                    ThemeList(
                        drawn = state.drawnToday,
                        letterChar = { id -> state.stars.firstOrNull { it.letter.id == id }?.letter?.char ?: "" },
                        onSelect = viewModel::onThemeSelected,
                        // 23/11 : centrée, la question touchait presque l'en-tête ; descendue de 20 dp, médaillon du bas au centre de Malkhout (téléphone de François)
                        modifier = Modifier.align(Alignment.Center).padding(top = 40.dp)
                    )
                }
            }

            // Bas de l'écran : consigne et bouton
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(start = 32.dp, end = 32.dp, bottom = 32.dp)
            ) {
                AnimatedVisibility(
                    visible = state.phase in setOf(GridPhase.VISIBLE, GridPhase.DIMMING, GridPhase.WAITING),
                    // après l'éclair (on n'y entre que depuis la liste des thèmes)
                    enter = fadeIn(tween(1000, delayMillis = 2800)), exit = fadeOut()
                ) {
                    Text(
                        // Deux temps : le calme avant « Je suis prêt », puis le geste dans le noir
                        text = stringResource(
                            if (state.phase == GridPhase.VISIBLE) R.string.draw_intro_calm else R.string.draw_intro_touch
                        ),
                        textAlign = TextAlign.Center,
                        style = TextStyle(
                            fontFamily = CormorantGaramond,
                            fontStyle = FontStyle.Italic,
                            fontSize = 19.sp,
                            lineHeight = 26.sp,
                            color = Ivory.copy(alpha = if (state.phase == GridPhase.VISIBLE) 0.9f else 0.45f)
                        )
                    )
                }
                AnimatedVisibility(
                    visible = state.phase == GridPhase.VISIBLE,
                    enter = fadeIn(tween(1000, delayMillis = 3100)), exit = fadeOut()
                ) {
                    // « Je suis prêt » bat comme un cœur, lentement : boum-boum… repos (≈ 40 par minute)
                    val beat by rememberInfiniteTransition(label = "ready").animateFloat(
                        initialValue = 0f, targetValue = 0f,
                        animationSpec = infiniteRepeatable(
                            keyframes {
                                durationMillis = 1500
                                0f at 0
                                1f at 150 using FastOutSlowInEasing
                                0.15f at 330
                                0.7f at 470 using FastOutSlowInEasing
                                0f at 760
                            },
                            RepeatMode.Restart
                        ),
                        label = "beat"
                    )
                    PillButton(
                        text = stringResource(R.string.draw_ready),
                        onClick = viewModel::onReady,
                        modifier = Modifier
                            .padding(top = 20.dp)
                            .graphicsLayer {
                                scaleX = 1f + 0.06f * beat
                                scaleY = 1f + 0.06f * beat
                            }
                            .shadow(
                                elevation = (2 + 10 * beat).dp,
                                shape = RoundedCornerShape(50),
                                ambientColor = GoldParticle,
                                spotColor = GoldParticle
                            )
                    )
                }
            }

            // La révélation de la lettre choisie
            val chosen = state.stars.firstOrNull { it.letter.id == state.chosenId }?.letter
            // Elle reste en place sous la lecture : le retour y ramène sans rejouer l'animation
            AnimatedVisibility(
                visible = state.phase in setOf(GridPhase.REVEAL, GridPhase.READING) && chosen != null,
                enter = fadeIn(tween(600)), exit = fadeOut(tween(600))
            ) {
                chosen?.let { LetterRevelation(letter = it, onOpenReading = viewModel::onOpenReading) }
            }

            // La lecture, par-dessus la révélation
            AnimatedVisibility(
                visible = state.phase == GridPhase.READING && chosen != null,
                enter = fadeIn(tween(900)), exit = fadeOut(tween(500))
            ) {
                chosen?.let {
                    DrawReading(
                        letter = it,
                        theme = state.theme,
                        note = state.current?.note,
                        onSaveNote = viewModel::onSaveNote,
                        canDrawAnother = state.canDrawAnother,
                        onAnotherTheme = viewModel::onAnotherTheme,
                        onMeditate = { onMeditate(it.id) },
                        onRestartForTest = if (isDebug) viewModel::restartForTest else null
                    )
                }
            }

            // Le haut-parleur de la lecture (07/12) : fixe en haut à droite, seulement si la musique joue
            AnimatedVisibility(
                visible = state.phase == GridPhase.READING && revealStarted,
                enter = fadeIn(tween(900)), exit = fadeOut(tween(500)),
                modifier = Modifier.align(Alignment.TopEnd)
            ) {
                SpeakerButton(
                    muted = revealMuted,
                    modifier = Modifier.statusBarsPadding().padding(top = 4.dp, end = 8.dp),
                    onClick = {
                        revealMuted = !revealMuted
                        if (revealMuted) RevealMusic.pause() else RevealMusic.resume()
                    }
                )
            }
        }
    }
}

/**
 * La liste des thèmes, à l'ouverture : une icône d'or à gauche de chaque nom en capitales espacées ;
 * déjà tiré aujourd'hui, la lettre dans un médaillon posé sur l'axe de l'arbre, sous le nom (23/11).
 * Les cinq tirés : un petit mot sous la liste.
 */
@Composable
private fun ThemeList(
    drawn: Map<DrawTheme, DrawEntity>,
    letterChar: (Int) -> String,
    onSelect: (DrawTheme) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        Text(
            text = stringResource(R.string.draw_theme_title),
            textAlign = TextAlign.Center,
            style = TextStyle(
                fontFamily = CormorantGaramond,
                fontStyle = FontStyle.Italic,
                fontSize = 22.sp,
                color = IvoryLight
            ),
            modifier = Modifier.padding(bottom = 36.dp)   // 23/11 : 16 → 36, la question respire au-dessus des icônes
        )
        // Pas de filet entre les thèmes : les traits de l'arbre, dessous, les séparent déjà.
        // 23/11 : icône à gauche (« sobre »), noms alignés à gauche, le bloc entier centré sur l'écran.
        BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
            // Une taille commune aux cinq noms, pour que le plus long tienne sur une ligne
            // (« AMOUR ET RELATIONS » était coupé à côté des icônes). Mesurée sur le texte réellement
            // dessiné : un nom qui déborde fait rapetisser les cinq ensemble, juste assez.
            val labels = DrawTheme.entries.map { it.fullLabel().uppercase() }
            val density = LocalDensity.current
            var fit by remember(labels, constraints.maxWidth, density) { mutableFloatStateOf(1f) }
            val labelStyle = TextStyle(fontFamily = CormorantGaramond, fontSize = 15.sp * fit, letterSpacing = 0.2.em, color = IvoryLight)
            val onLabelLayout: (TextLayoutResult) -> Unit = { r ->
                val full = r.multiParagraph.intrinsics.maxIntrinsicWidth
                if (full > r.size.width) fit = min(fit, fit * r.size.width / full * 0.98f)
            }
            Column(modifier = Modifier.width(IntrinsicSize.Max)) {
                DrawTheme.entries.forEachIndexed { i, theme ->
                    val draw = drawn[theme]
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelect(theme) }
                            .padding(horizontal = 8.dp, vertical = 9.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            // Colonne fixe de 44 dp : les noms partent tous du même bord
                            Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) {
                                Image(
                                    painter = painterResource(theme.iconRes()),
                                    contentDescription = null,
                                    modifier = Modifier.size(theme.iconSize())
                                )
                            }
                            Spacer(Modifier.width(16.dp))
                            Text(text = labels[i], maxLines = 1, softWrap = false, style = labelStyle, onTextLayout = onLabelLayout)
                        }
                        if (draw != null) {
                            // Le bloc est centré sur l'écran : son milieu est l'axe de l'arbre
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .align(Alignment.CenterHorizontally)
                                    .padding(top = 2.dp)
                                    .size(30.dp)
                                    .background(MedallionNight, CircleShape)
                                    .border(1.2.dp, MedallionGold, CircleShape)
                            ) {
                                Text(
                                    text = letterChar(draw.letters.first()),
                                    style = TextStyle(
                                        brush = GoldBrush,
                                        fontFamily = FrankRuhlLibre,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = with(density) { 17.dp.toSp() }   // en dp : doit tenir dans le rond
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
        if (drawn.size == DrawTheme.entries.size) {
            Text(
                text = stringResource(R.string.draw_all_drawn),
                textAlign = TextAlign.Center,
                style = TextStyle(
                    fontFamily = CormorantGaramond,
                    fontStyle = FontStyle.Italic,
                    fontSize = 15.sp,
                    lineHeight = 21.sp,
                    color = Ivory.copy(alpha = 0.8f)
                ),
                modifier = Modifier.padding(top = 24.dp)
            )
        }
    }
}

/**
 * L'icône d'or d'un thème (23/11) : cœur, cartable et colombe de l'Oracle de Marie, étoile et rameau
 * de Gemini, préparés par `outils/preparer_themes.py`.
 */
private fun DrawTheme.iconRes() = when (this) {
    DrawTheme.GENERAL -> R.drawable.theme_general
    DrawTheme.LOVE -> R.drawable.theme_love
    DrawTheme.WORK -> R.drawable.theme_work
    DrawTheme.WELLBEING -> R.drawable.theme_wellbeing
    DrawTheme.SPIRITUAL -> R.drawable.theme_spiritual
}

/** Les médaillons des lettres tirées : ceux des chemins de l'arbre (fond nuit, filet d'or). */
private val MedallionNight = Color(0xFF0B0C24)
private val MedallionGold = Color(0xFFD4AF55)

/** Taille de chaque icône, pour un même poids à l'œil : le cœur est plein, la colombe ajourée. */
private fun DrawTheme.iconSize() = when (this) {
    DrawTheme.GENERAL -> 34.dp
    DrawTheme.LOVE -> 31.dp
    DrawTheme.WORK -> 36.dp
    DrawTheme.WELLBEING -> 37.dp
    DrawTheme.SPIRITUAL -> 40.dp
}

/** Le nom complet d'un thème (« Chemin spirituel »). */
@Composable
private fun DrawTheme.fullLabel() = stringResource(
    when (this) {
        DrawTheme.GENERAL -> R.string.theme_general
        DrawTheme.LOVE -> R.string.theme_love
        DrawTheme.WORK -> R.string.theme_work
        DrawTheme.WELLBEING -> R.string.theme_wellbeing
        DrawTheme.SPIRITUAL -> R.string.theme_spiritual
    }
)

/** Bouton en pastille, sur le modèle de la maquette (fond nuit, filet doré). */
@Composable
fun PillButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Text(
        text = text,
        textAlign = TextAlign.Center,
        style = TextStyle(
            fontFamily = CormorantGaramond,
            fontWeight = FontWeight.Medium,
            fontSize = 18.sp,
            letterSpacing = 0.05.em,
            color = Ivory
        ),
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(NightCenter.copy(alpha = 0.8f))
            .border(1.dp, Gold.copy(alpha = 0.5f), RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 28.dp, vertical = 10.dp)
    )
}

