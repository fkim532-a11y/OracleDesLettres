package com.kim.oraclelettres.ui.sky

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import kotlin.math.PI
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Density
import com.kim.oraclelettres.data.model.Letter
import com.kim.oraclelettres.data.model.Sefira
import com.kim.oraclelettres.data.model.TreeData
import com.kim.oraclelettres.ui.components.letterCenter
import com.kim.oraclelettres.ui.components.letterSize
import com.kim.oraclelettres.ui.components.sefiraCenter
import com.kim.oraclelettres.ui.components.sphereRadius
import com.kim.oraclelettres.ui.theme.FrankRuhlLibre
import com.kim.oraclelettres.ui.theme.GoldBrush
import com.kim.oraclelettres.ui.theme.GoldLight
import kotlin.math.max
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kim.oraclelettres.R
import com.kim.oraclelettres.ui.components.StarryBackground
import com.kim.oraclelettres.ui.components.TreeLook
import com.kim.oraclelettres.ui.components.drawTreeOfLife
import com.kim.oraclelettres.ui.components.pathPoint
import com.kim.oraclelettres.ui.components.rememberTreeTexts
import com.kim.oraclelettres.ui.draw.PillButton
import com.kim.oraclelettres.ui.theme.CormorantGaramond
import com.kim.oraclelettres.ui.theme.Gold
import com.kim.oraclelettres.ui.theme.GoldParticle
import com.kim.oraclelettres.ui.theme.Ivory
import com.kim.oraclelettres.ui.theme.IvoryLight
import com.kim.oraclelettres.ui.theme.NightCenter
import com.kim.oraclelettres.ui.theme.NightEdge
import kotlin.math.min
import kotlin.math.sin

// L'arbre occupe, dans son cadre 9:16, à peu près de 3 % à 83 % de la hauteur (sphères et halos compris)
private const val TREE_TOP = 0.03f
private const val TREE_SPAN = 0.80f
private const val SPARKLES_PER_PATH = 5

/** Mon ciel : l'Arbre de Vie, dont les chemins s'allument au fil des méditations. */
@Composable
fun SkyScreen(
    onBack: () -> Unit,
    onMeditate: (letterId: Int) -> Unit,
    isDebug: Boolean,
    viewModel: SkyViewModel = viewModel()
) {
    val tree by viewModel.tree.collectAsStateWithLifecycle()
    val counts by viewModel.counts.collectAsStateWithLifecycle()
    val showIntro by viewModel.showIntro.collectAsStateWithLifecycle()
    val testLevel by viewModel.testLevel.collectAsStateWithLifecycle()
    val selected by viewModel.selected.collectAsStateWithLifecycle()
    val letters by viewModel.letters.collectAsStateWithLifecycle()
    val birthLetter by viewModel.birthLetter.collectAsStateWithLifecycle()

    val completeSeen by viewModel.completeSeen.collectAsStateWithLifecycle()

    // En sortant d'une méditation : le chemin de la lettre passe de son ancien éclat au nouveau
    val lightUp = remember { Animatable(if (viewModel.light > 0) 0f else 1f) }
    LaunchedEffect(showIntro) {
        if (!showIntro && lightUp.value < 1f) {
            delay(600)
            lightUp.animateTo(1f, tween(2600, easing = FastOutSlowInEasing))
        }
    }

    // Les 22 chemins allumés : tout l'arbre rayonne, puis le message
    val treeT = tree
    val allLit = treeT != null && treeT.paths.all { (counts[it.letter] ?: 0) > 0 }
    val showComplete = allLit && !completeSeen && !showIntro && lightUp.value >= 1f
    val flash = remember { Animatable(0f) }
    var messageReady by remember { mutableStateOf(false) }
    LaunchedEffect(showComplete) {
        messageReady = false
        if (showComplete) {
            flash.snapTo(0f)
            flash.animateTo(1f, tween(900, easing = FastOutSlowInEasing))
            messageReady = true   // le message vient au sommet du rayonnement
            flash.animateTo(0.25f, tween(2200, easing = FastOutSlowInEasing))
        } else flash.snapTo(0f)
    }

    // Retour : ferme d'abord la fiche ouverte
    BackHandler(enabled = selected != null) { viewModel.select(null) }

    // Horloge pour le scintillement des chemins les plus médités
    val time by produceState(0f) {
        val start = withFrameMillis { it }
        while (true) withFrameMillis { value = (it - start) / 1000f }
    }

    StarryBackground {
        val t = tree ?: return@StarryBackground
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            Header(onBack = onBack, onHelp = viewModel::openIntro)

            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                val density = LocalDensity.current
                val w = with(density) { maxWidth.toPx() }
                val h = with(density) { maxHeight.toPx() }
                // Cadre 9:16 réglé pour que l'arbre entier remplisse la place disponible
                val frameH = min(h / TREE_SPAN, w / 0.9f * 16f / 9f)
                val frameW = frameH * 9f / 16f
                val top = (h - TREE_SPAN * frameH) / 2f - TREE_TOP * frameH
                val frame = Rect((w - frameW) / 2f, top, (w + frameW) / 2f, top + frameH)
                val texts = rememberTreeTexts(t, frame)

                // Éclat de chaque chemin ; celui qui vient d'être médité s'allume sous nos yeux
                val p = lightUp.value
                val glowOf: (Int) -> Float = { l ->
                    val n = counts[l] ?: 0
                    if (l == viewModel.light && p < 1f) {
                        val before = pathGlowFor(n - 1)
                        before + (pathGlowFor(n) - before) * p + 0.6f * sin(PI.toFloat() * p)
                    } else pathGlowFor(n)
                }
                // Une sphère s'allume dès qu'un des chemins qui la touchent est allumé
                val sphereGlow = t.sefirot.associate { s ->
                    s.id to t.paths.filter { it.from == s.id || it.to == s.id }.maxOf { glowOf(it.letter) }
                }
                val look = TreeLook(
                    pathProgress = { 1f },
                    letterAlpha = { 1f },
                    sphereBorn = { 1f },
                    pulse = flash.value,
                    pathGlow = glowOf,
                    pathFill = { l ->
                        val n = counts[l] ?: 0
                        if (l == viewModel.light && p < 1f) {
                            val before = pathFillFor(n - 1)
                            before + (pathFillFor(n) - before) * p
                        } else pathFillFor(n)
                    },
                    sphereGlow = { id -> sphereGlow[id] ?: 0f }
                )

                Canvas(
                    Modifier
                        .fillMaxSize()
                        .pointerInput(t, frame, isDebug) {
                            detectTapGestures(
                                onTap = { pos -> viewModel.select(hitTest(t, frame, pos, density)) },
                                onLongPress = if (isDebug) { _ -> viewModel.nextTestLevel() } else null
                            )
                        }
                ) {
                    drawTreeOfLife(t, frame, look, texts)

                    // Ce que l'on a touché : un anneau doré autour du médaillon ou de la sphère
                    when (val sel = selected) {
                        is SkySelection.PathOf -> {
                            val c = letterCenter(t, frame, sel.letterId)
                            drawSelectionRing(c, letterSize(frame) * 0.66f + 5.dp.toPx())
                        }
                        is SkySelection.Sphere -> {
                            val c = sefiraCenter(t.sefirot.first { it.id == sel.sefiraId }, frame)
                            drawSelectionRing(c, sphereRadius(frame) * 1.2f)
                        }
                        null -> Unit
                    }

                    // 7 méditations et plus : de petites étoiles scintillent le long du chemin
                    t.paths.filter { (counts[it.letter] ?: 0) >= SPARKLE_FROM }.forEach { p ->
                        for (i in 0 until SPARKLES_PER_PATH) {
                            val f = (i + 0.5f) / SPARKLES_PER_PATH + 0.06f * sin(p.letter * 1.7f + i * 2.3f)
                            val c = pathPoint(t, frame, p.letter, f.coerceIn(0.05f, 0.95f))
                            val tw = (0.5f + 0.5f * sin(time * (1.2f + 0.3f * i) + p.letter * 0.9f + i * 2.1f))
                            val glow = 10.dp.toPx()
                            drawCircle(
                                brush = Brush.radialGradient(
                                    listOf(GoldParticle.copy(alpha = 0.7f * tw), Color.Transparent),
                                    center = c, radius = glow
                                ),
                                radius = glow, center = c
                            )
                            drawCircle(Color.White.copy(alpha = 0.9f * tw), radius = 2.dp.toPx(), center = c)
                        }
                    }
                }

                // La lettre de naissance : une petite étoile à quatre branches, en haut à droite de son médaillon
                birthLetter?.let { id ->
                    Canvas(Modifier.fillMaxSize()) {
                        val m = letterCenter(t, frame, id)
                        val r = letterSize(frame) * 0.66f
                        drawBirthStar(Offset(m.x + r * 1.05f, m.y - r * 1.05f), r * 0.62f)
                    }
                }

                testLevel?.let { level ->
                    Text(
                        text = "essai : $level méditation${if (level > 1) "s" else ""} par lettre",
                        style = TextStyle(fontFamily = CormorantGaramond, fontSize = 14.sp, color = Ivory.copy(alpha = 0.6f)),
                        modifier = Modifier.align(Alignment.TopCenter)
                    )
                }
            }

            // Le compteur
            val lit = t.paths.count { (counts[it.letter] ?: 0) > 0 }
            Text(
                text = if (lit == 0) stringResource(R.string.sky_none)
                else pluralStringResource(R.plurals.sky_count, lit, lit),
                textAlign = TextAlign.Center,
                style = TextStyle(
                    fontFamily = CormorantGaramond,
                    fontStyle = FontStyle.Italic,
                    fontSize = 17.sp,
                    fontFeatureSettings = "lnum",
                    color = Ivory.copy(alpha = 0.75f)
                ),
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 16.dp)
            )
        }

        when (val sel = selected) {
            is SkySelection.PathOf -> letters.firstOrNull { it.id == sel.letterId }?.let { letter ->
                PathCard(
                    letter = letter,
                    count = counts[letter.id] ?: 0,
                    isBirth = letter.id == birthLetter,
                    onMeditate = { onMeditate(letter.id) },
                    onClose = { viewModel.select(null) },
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
            is SkySelection.Sphere -> t.sefirot.firstOrNull { it.id == sel.sefiraId }?.let { sefira ->
                SphereCard(
                    sefira = sefira,
                    onClose = { viewModel.select(null) },
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
            null -> Unit
        }

        if (showIntro) Intro(text = t.intro, onEnter = viewModel::closeIntro)

        if (showComplete && messageReady) {
            CompleteMessage(onClose = viewModel::closeComplete, modifier = Modifier.align(Alignment.BottomCenter))
        }
    }
}

@Composable
private fun Header(onBack: () -> Unit, onHelp: () -> Unit) {
    val backLabel = stringResource(R.string.back)
    val helpLabel = stringResource(R.string.sky_help)
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        Text(
            text = "←",
            style = TextStyle(fontSize = 26.sp, color = Ivory),
            modifier = Modifier
                .semantics { contentDescription = backLabel }
                .clickable(onClick = onBack)
                .padding(8.dp)
        )
        Text(
            text = stringResource(R.string.sky_title).uppercase(),
            textAlign = TextAlign.Center,
            style = TextStyle(
                fontFamily = CormorantGaramond,
                fontWeight = FontWeight.Medium,
                fontSize = 18.sp,
                letterSpacing = 0.3.em,
                color = IvoryLight
            ),
            modifier = Modifier.weight(1f)
        )
        Text(
            text = "?",
            textAlign = TextAlign.Center,
            style = TextStyle(fontFamily = CormorantGaramond, fontSize = 18.sp, color = Gold),
            modifier = Modifier
                .semantics { contentDescription = helpLabel }
                .clip(CircleShape)
                .border(1.dp, Gold.copy(alpha = 0.6f), CircleShape)
                .clickable(onClick = onHelp)
                .padding(horizontal = 11.dp, vertical = 2.dp)
        )
    }
}

/** L'introduction (champ `intro` de tree_fr.json), par-dessus l'arbre. */
@Composable
private fun Intro(text: String, onEnter: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(NightEdge.copy(alpha = 0.78f))
            .pointerInput(Unit) { detectTapGestures { } }   // l'arbre dessous ne réagit pas
            .padding(24.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .clip(RoundedCornerShape(20.dp))
                .background(NightCenter.copy(alpha = 0.95f))
                .border(1.dp, Gold.copy(alpha = 0.4f), RoundedCornerShape(20.dp))
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 24.dp)
        ) {
            Text(
                text = stringResource(R.string.sky_title).uppercase(),
                style = TextStyle(
                    fontFamily = CormorantGaramond,
                    fontWeight = FontWeight.Medium,
                    fontSize = 18.sp,
                    letterSpacing = 0.3.em,
                    color = Gold
                )
            )
            Spacer(Modifier.padding(top = 14.dp))
            Text(
                text = text,
                style = TextStyle(
                    fontFamily = CormorantGaramond,
                    fontSize = 19.sp,
                    lineHeight = 27.sp,
                    color = IvoryLight
                )
            )
            PillButton(
                text = stringResource(R.string.sky_enter),
                onClick = onEnter,
                modifier = Modifier.padding(top = 24.dp)
            )
        }
    }
}

/**
 * Qu'a-t-on touché ? D'abord le médaillon d'une lettre, puis une sphère, puis le canal d'un chemin.
 * Les zones sont un peu plus grandes que le dessin, pour ne pas manquer les petits médaillons.
 */
private fun hitTest(tree: TreeData, frame: Rect, pos: Offset, density: Density): SkySelection? {
    val minTouch = with(density) { 22.dp.toPx() }

    val letter = tree.paths
        .map { it.letter to (letterCenter(tree, frame, it.letter) - pos).getDistance() }
        .filter { (_, d) -> d < max(letterSize(frame) * 0.66f * 1.3f, minTouch) }
        .minByOrNull { it.second }
    if (letter != null) return SkySelection.PathOf(letter.first)

    val rc = sphereRadius(frame)
    tree.sefirot.firstOrNull { (sefiraCenter(it, frame) - pos).getDistance() < rc * 1.1f }
        ?.let { return SkySelection.Sphere(it.id) }

    // Le long d'un canal : distance au segment, entre les bords des deux sphères
    val near = tree.paths.map { p ->
        val a = pathPoint(tree, frame, p.letter, 0f)
        val b = pathPoint(tree, frame, p.letter, 1f)
        val ab = b - a
        val k = (((pos - a).x * ab.x + (pos - a).y * ab.y) / (ab.x * ab.x + ab.y * ab.y)).coerceIn(0f, 1f)
        p.letter to (a + ab * k - pos).getDistance()
    }.minByOrNull { it.second }
    if (near != null && near.second < 0.013f * frame.width + minTouch / 2f) return SkySelection.PathOf(near.first)

    return null
}

private fun DrawScope.drawSelectionRing(c: Offset, radius: Float) {
    drawCircle(
        brush = Brush.radialGradient(
            listOf(Color.Transparent, GoldParticle.copy(alpha = 0.45f), Color.Transparent),
            center = c, radius = radius + 8.dp.toPx()
        ),
        radius = radius + 8.dp.toPx(), center = c
    )
    drawCircle(GoldLight, radius = radius, center = c, style = Stroke(2.dp.toPx()))
}

/** Le cadre des fiches, en bas de l'écran, avec une croix pour fermer. */
/** L'étoile de la lettre de naissance : quatre branches fines, blanc doré, avec un léger halo. */
private fun DrawScope.drawBirthStar(c: Offset, r: Float) {
    drawCircle(
        brush = Brush.radialGradient(listOf(GoldParticle.copy(alpha = 0.55f), Color.Transparent), center = c, radius = r * 1.6f),
        radius = r * 1.6f, center = c
    )
    val inner = r * 0.22f
    val star = androidx.compose.ui.graphics.Path().apply {
        moveTo(c.x, c.y - r)
        lineTo(c.x + inner, c.y - inner); lineTo(c.x + r, c.y)
        lineTo(c.x + inner, c.y + inner); lineTo(c.x, c.y + r)
        lineTo(c.x - inner, c.y + inner); lineTo(c.x - r, c.y)
        lineTo(c.x - inner, c.y - inner); close()
    }
    drawPath(star, Color(0xFFFFF3C4))
}

@Composable
private fun SkyCardFrame(onClose: () -> Unit, modifier: Modifier, content: @Composable ColumnScope.() -> Unit) {
    val closeLabel = stringResource(R.string.sky_close)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(12.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(NightCenter.copy(alpha = 0.96f))
            .border(1.dp, Gold.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
            .pointerInput(Unit) { detectTapGestures { } }   // un toucher sur la fiche ne passe pas à l'arbre
    ) {
        Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 18.dp)) { content() }
        Text(
            text = "×",
            style = TextStyle(fontSize = 26.sp, color = Ivory.copy(alpha = 0.7f)),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .semantics { contentDescription = closeLabel }
                .clickable(onClick = onClose)
                .padding(horizontal = 14.dp, vertical = 4.dp)
        )
    }
}

/** La fiche d'un chemin : la lettre, son nom, combien de fois on l'a méditée, et « Méditer ». */
@Composable
private fun PathCard(letter: Letter, count: Int, isBirth: Boolean, onMeditate: () -> Unit, onClose: () -> Unit, modifier: Modifier) {
    val size = with(LocalDensity.current) { 56.dp.toSp() }
    SkyCardFrame(onClose, modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = letter.char,
                style = TextStyle(
                    brush = GoldBrush,
                    fontFamily = FrankRuhlLibre,
                    fontWeight = FontWeight.Bold,
                    fontSize = size,
                    lineHeight = size
                )
            )
            Column(Modifier.padding(start = 18.dp)) {
                Text(
                    text = letter.name.uppercase(),
                    style = TextStyle(fontFamily = CormorantGaramond, fontSize = 17.sp, letterSpacing = 0.35.em, color = IvoryLight)
                )
                Text(
                    text = if (count == 0) stringResource(R.string.sky_never)
                    else pluralStringResource(R.plurals.sky_meditated, count, count),
                    style = TextStyle(fontFamily = CormorantGaramond, fontSize = 16.sp, fontFeatureSettings = "lnum", color = Gold)
                )
                if (isBirth) {
                    Text(
                        text = stringResource(R.string.sky_birth_letter),
                        style = TextStyle(fontFamily = CormorantGaramond, fontStyle = FontStyle.Italic, fontSize = 16.sp, color = IvoryLight)
                    )
                }
            }
        }
        PillButton(
            text = stringResource(R.string.meditate_with_letter),
            onClick = onMeditate,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(top = 14.dp)
        )
    }
}

/** La fiche d'une sphère : nom hébreu, translittération et nom français, petit texte. */
@Composable
private fun SphereCard(sefira: Sefira, onClose: () -> Unit, modifier: Modifier) {
    SkyCardFrame(onClose, modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = sefira.hebrew,
                style = TextStyle(
                    brush = GoldBrush,
                    fontFamily = FrankRuhlLibre,
                    fontWeight = FontWeight.Bold,
                    fontSize = 30.sp
                )
            )
            Text(
                text = "${sefira.translit} · ${sefira.name}",
                style = TextStyle(fontFamily = CormorantGaramond, fontSize = 19.sp, color = IvoryLight),
                modifier = Modifier.padding(start = 14.dp, end = 32.dp)
            )
        }
        Text(
            text = sefira.text,
            style = TextStyle(fontFamily = CormorantGaramond, fontSize = 18.sp, lineHeight = 25.sp, color = Ivory),
            modifier = Modifier.padding(top = 8.dp)
        )
    }
}

/** Le message de fin de parcours, quand les 22 chemins sont allumés (montré une seule fois). */
@Composable
private fun CompleteMessage(onClose: () -> Unit, modifier: Modifier) {
    SkyCardFrame(onClose, modifier) {
        Text(
            text = stringResource(R.string.sky_complete),
            textAlign = TextAlign.Center,
            style = TextStyle(
                fontFamily = CormorantGaramond,
                fontStyle = FontStyle.Italic,
                fontSize = 20.sp,
                lineHeight = 28.sp,
                color = IvoryLight
            ),
            modifier = Modifier.fillMaxWidth().padding(top = 18.dp, start = 8.dp, end = 8.dp)
        )
    }
}
