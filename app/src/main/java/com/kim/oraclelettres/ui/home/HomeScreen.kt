package com.kim.oraclelettres.ui.home

import android.content.pm.ApplicationInfo
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.booleanResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kim.oraclelettres.R
import com.kim.oraclelettres.data.model.TreeData
import com.kim.oraclelettres.ui.components.StarryBackground
import com.kim.oraclelettres.ui.components.StartupTimeline
import com.kim.oraclelettres.ui.components.drawTreeOfLife
import com.kim.oraclelettres.ui.components.rememberTreeTexts
import com.kim.oraclelettres.ui.theme.CormorantGaramond
import com.kim.oraclelettres.ui.theme.FrankRuhlLibre
import com.kim.oraclelettres.ui.theme.Gold
import com.kim.oraclelettres.ui.theme.GoldBrush
import com.kim.oraclelettres.ui.theme.Ivory
import kotlin.math.min
import kotlin.math.roundToInt

private val HintGrey = Color(0xFF8F8AA8)   // invitation à glisser et « PASSER »
private const val HEBREW_TITLE = "אותיות"   // « lettres »
private const val BIG_SCALE = 1.06f          // l'arbre en grand, agrandi autour de son centre
private val TITLE_TOP_GAP = 40.dp            // menu affiché : le titre, sous la barre d'état

/**
 * Accueil : l'Arbre de Vie se dessine dans le ciel (animation de démarrage),
 * puis le titre et l'invitation à glisser vers le haut.
 * En glissant (modèle G, 19/11) : l'arbre s'efface, le titre monte en haut de l'écran,
 * et la table du menu apparaît dessous.
 */
@Composable
fun HomeScreen(
    onDailyLetter: () -> Unit,
    onGallery: () -> Unit,
    onJournal: () -> Unit,
    onSettings: () -> Unit,
    onAbout: () -> Unit,
    onMeditate: () -> Unit,
    onSky: () -> Unit,
    onBreastplate: () -> Unit,
    onPrayers: () -> Unit,
    onMyLetters: () -> Unit,   // Mon prénom et Ma naissance, regroupés (20/11)
    onRevelationTest: (() -> Unit)? = null,   // version de test seulement
    viewModel: HomeViewModel = viewModel()
) {
    val tree by viewModel.tree.collectAsStateWithLifecycle()
    val startAt by viewModel.startAt.collectAsStateWithLifecycle()
    val menuShown by viewModel.menuShown.collectAsStateWithLifecycle()
    val dailyLetter by viewModel.dailyLetter.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refreshDay() }

    val loadedTree = tree
    val start = startAt
    if (loadedTree == null || start == null) {
        StarryBackground(starsAlpha = { 0f })   // le temps de lire l'arbre et la date
        return
    }

    StartupScene(
        tree = loadedTree,
        startAt = start,
        menuShown = menuShown,
        onShowMenu = viewModel::showMenu,
        onSeen = viewModel::onStartupSeen,
        onThunder = viewModel::playThunder,
        onStopThunder = viewModel::stopThunder
    ) { modifier ->
        MenuTable(
            // Si la lettre du jour est déjà tirée, elle remplace l'étoile
            dailyLetter = dailyLetter,
            onDaily = onDailyLetter,
            entries = listOf(
                MenuEntry(R.string.menu_letters, onGallery),
                MenuEntry(R.string.menu_breastplate, onBreastplate),
                MenuEntry(R.string.menu_meditate, onMeditate),
                MenuEntry(R.string.menu_prayers, onPrayers),
                MenuEntry(R.string.menu_sky, onSky),
                MenuEntry(R.string.menu_my_letters, onMyLetters)
            ),
            onJournal = onJournal,
            onSettings = onSettings,
            onAbout = onAbout,
            onRevelationTest = onRevelationTest,
            modifier = modifier
        )
    }
}

@Composable
private fun StartupScene(
    tree: TreeData,
    startAt: Float,
    menuShown: Boolean,
    onShowMenu: (Boolean) -> Unit,
    onSeen: () -> Unit,
    onThunder: () -> Unit,
    onStopThunder: () -> Unit,
    menu: @Composable (modifier: Modifier) -> Unit
) {
    // Version de test, ou version « vidéo » (-Pvideo) : l'appui long rejoue le démarrage
    val isDebug = (LocalContext.current.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0 ||
        booleanResource(R.bool.video_build)

    // Horloge de l'animation (s) : lue seulement au dessin, pas de recomposition à chaque image
    var base by remember { mutableFloatStateOf(startAt) }
    var clockKey by remember { mutableIntStateOf(0) }
    val time = remember { mutableFloatStateOf(startAt) }
    LaunchedEffect(clockKey) {
        val from = base
        val t0 = withFrameNanos { it }
        while (true) withFrameNanos { time.floatValue = from + (it - t0) / 1_000_000_000f }
    }
    LaunchedEffect(Unit) {
        if (startAt == 0f) onThunder()   // l'animation entière : le tonnerre avec l'éclair
        onSeen()
    }
    // L'appli passe en arrière-plan : le tonnerre se tait
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { onStopThunder() }

    fun jumpTo(t: Float) {
        base = t
        clockKey++
        if (t == 0f) onThunder() else onStopThunder()
    }

    BackHandler(enabled = menuShown) { onShowMenu(false) }

    val up by animateFloatAsState(
        targetValue = if (menuShown) 1f else 0f,
        animationSpec = tween(1400, easing = CubicBezierEasing(0.3f, 0.7f, 0.2f, 1f)),
        label = "up"
    )
    // En même temps (19/11) : l'arbre s'efface doucement (1,2 s) pendant que le titre monte,
    // la table accrochée dessous (elle suit le titre depuis le bas de l'écran, en apparaissant)
    val treeAlpha by animateFloatAsState(
        targetValue = if (menuShown) 0f else 1f,
        animationSpec = tween(1200, easing = FastOutSlowInEasing),
        label = "tree"
    )

    val density = LocalDensity.current
    val swipe = with(density) { 30.dp.toPx() }

    StarryBackground(starsAlpha = { StartupTimeline.starsAlpha(time.floatValue) }) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                // Glisser vers le haut : le menu ; vers le bas : retour à l'arbre
                .pointerInput(Unit) {
                    var total = 0f
                    detectVerticalDragGestures(
                        onDragStart = { total = 0f },
                        onDragEnd = {
                            if (total < -swipe) onShowMenu(true) else if (total > swipe) onShowMenu(false)
                        }
                    ) { _, dy -> total += dy }
                }
                // Toucher l'écran, une fois l'invitation visible : le menu.
                // Version de test : un appui long rejoue le démarrage.
                .pointerInput(isDebug) {
                    detectTapGestures(
                        onTap = { if (StartupTimeline.hintAlpha(time.floatValue) > 0.5f) onShowMenu(true) },
                        onLongPress = if (isDebug) {
                            { onShowMenu(false); jumpTo(0f) }
                        } else null
                    )
                }
        ) {
            val w = constraints.maxWidth.toFloat()
            val h = constraints.maxHeight.toFloat()
            // L'arbre garde les proportions de la maquette (9:16) ; la hauteur en plus va dans les marges
            val frameH = min(h, w * 16f / 9f)
            val frameW = frameH * 9f / 16f
            val frame = Rect((w - frameW) / 2f, (h - frameH) / 2f, (w + frameW) / 2f, (h + frameH) / 2f)
            val texts = rememberTreeTexts(tree, frame)

            // L'arbre en grand (agrandi autour de son centre, qui ne bouge pas) ; il s'efface quand le menu apparaît.
            // Il respire lentement : ses halos s'éclairent puis s'adoucissent (sans s'assombrir).
            val treeCenter = frame.top + 0.44f * frame.height        // milieu de l'arbre, de Keter à Malkhout
            val bigShift = treeCenter * (1f - BIG_SCALE)
            fun Modifier.bigTree() = graphicsLayer {
                scaleX = BIG_SCALE
                scaleY = BIG_SCALE
                transformOrigin = TransformOrigin(0.5f, 0f)
                translationY = bigShift
            }
            if (treeAlpha > 0f) {
                Canvas(
                    Modifier
                        .fillMaxSize()
                        .bigTree()
                        .graphicsLayer { alpha = treeAlpha }
                ) {
                    drawTreeOfLife(tree, frame, StartupTimeline.look(time.floatValue, breathDepth = 1f), texts)
                }
            }

            // Le titre, sous l'arbre ; quand le menu apparaît, il monte en haut de l'écran (sous la barre d'état)
            val statusBar = WindowInsets.statusBars.getTop(density).toFloat()
            val titleTop = frame.top + frame.height * 0.82f                         // avant l'agrandissement
            val titleTopTarget = statusBar + with(density) { TITLE_TOP_GAP.toPx() }  // à l'écran
            val titleRise = titleTopTarget - (titleTop * BIG_SCALE + bigShift)
            var titleHeight by remember { mutableIntStateOf(0) }
            val hebrewSize = with(density) { (frameH * 0.061f).toSp() }   // × 1,2 le 24/11 (modèle)
            val brandSize = with(density) { maxOf(frameH * 0.017f, 11.dp.toPx()).toSp() }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .offset { IntOffset(0, titleTop.roundToInt()) }
                    .onSizeChanged { titleHeight = it.height }
                    .graphicsLayer {
                        // Agrandi comme l'arbre (autour du haut de l'écran), puis monté quand le menu apparaît
                        scaleX = BIG_SCALE
                        scaleY = BIG_SCALE
                        transformOrigin = TransformOrigin(0.5f, 0f)
                        translationY = titleTop * (BIG_SCALE - 1f) + bigShift + up * titleRise
                        // Si le menu est ouvert avant la fin du démarrage, le titre apparaît avec lui
                        alpha = maxOf(StartupTimeline.titleAlpha(time.floatValue), up)
                    }
            ) {
                Text(
                    text = HEBREW_TITLE,
                    style = TextStyle(
                        brush = GoldBrush,
                        fontFamily = FrankRuhlLibre,
                        fontWeight = FontWeight.Bold,
                        fontSize = hebrewSize
                    )
                )
                // En or, entre deux filets à étoile (24/11, d'après le modèle)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = 6.dp)
                ) {
                    TitleOrnament(mirror = false)
                    Text(
                        text = stringResource(R.string.home_brand),
                        style = TextStyle(
                            fontFamily = CormorantGaramond,
                            fontWeight = FontWeight.Medium,
                            fontSize = brandSize,
                            letterSpacing = 0.22.em,
                            color = TitleGold
                        ),
                        // l'interlettrage laisse un blanc après la dernière lettre : on l'équilibre devant
                        modifier = Modifier.padding(start = 3.dp, end = 0.dp)
                    )
                    TitleOrnament(mirror = true)
                }
            }

            // En bas : l'invitation à glisser vers le haut, avec un chevron qui monte et descend
            val hintSize = with(density) { maxOf(frameH * 0.0135f, 11.dp.toPx()).toSp() }
            val bounce by rememberInfiniteTransition(label = "hint").animateFloat(
                initialValue = 0f, targetValue = 1f,
                animationSpec = infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Reverse),
                label = "bounce"
            )
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 18.dp)
                    .graphicsLayer {
                        alpha = (1f - up) * StartupTimeline.hintAlpha(time.floatValue)
                    }
            ) {
                Text(
                    text = "︿",
                    style = TextStyle(fontSize = hintSize * 1.6f, color = Gold),
                    modifier = Modifier.graphicsLayer {
                        translationY = -6.dp.toPx() * bounce
                        alpha = 0.5f + 0.5f * bounce
                    }
                )
                Text(
                    text = stringResource(R.string.home_swipe_up),
                    style = TextStyle(
                        fontFamily = CormorantGaramond,
                        fontSize = hintSize,
                        letterSpacing = 0.2.em,
                        color = HintGrey
                    )
                )
            }

            // « PASSER › » pendant l'animation : saute à la fin
            val skipSize = with(density) { maxOf(frameH * 0.015f, 11.dp.toPx()).toSp() }
            Text(
                text = stringResource(R.string.home_skip),
                style = TextStyle(
                    fontFamily = CormorantGaramond,
                    fontSize = skipSize,
                    letterSpacing = 0.15.em,
                    color = HintGrey
                ),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(end = 16.dp, bottom = 14.dp)
                    .graphicsLayer { alpha = (1f - up) * StartupTimeline.skipAlpha(time.floatValue) }
                    .clickable(
                        enabled = !menuShown,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        if (StartupTimeline.skipAlpha(time.floatValue) > 0.5f) jumpTo(StartupTimeline.SKIP_TO)
                    }
                    .padding(12.dp)
            )

            // La table du menu, accrochée sous le titre : elle monte avec lui et apparaît en fondu
            val menuTop = titleTopTarget + titleHeight * BIG_SCALE   // sa place, titre monté
            if (up > 0f) {
                menu(
                    Modifier
                        .fillMaxWidth()
                        .height(with(density) { (h - menuTop).toDp() })
                        .offset { IntOffset(0, (menuTop - (1f - up) * titleRise).roundToInt()) }
                        .graphicsLayer { alpha = up }
                        .navigationBarsPadding()
                )
            }
        }
    }
}

/** Un filet d'or terminé par une petite étoile, de chaque côté de « ORACLE DES LETTRES ». */
@Composable
private fun TitleOrnament(mirror: Boolean) {
    Canvas(Modifier.size(width = 54.dp, height = 8.dp)) {
        val y = size.height / 2f
        val starX = if (mirror) 10.dp.toPx() else size.width - 10.dp.toPx()
        val lineFrom = if (mirror) starX + 5.dp.toPx() else 0f
        val lineTo = if (mirror) size.width else starX - 5.dp.toPx()
        drawLine(Gold, Offset(lineFrom, y), Offset(lineTo, y), 1.dp.toPx())
        drawSparkle(Offset(starX, y), 3.2.dp.toPx(), Gold)
    }
}
