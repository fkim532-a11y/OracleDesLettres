package com.kim.oraclelettres.ui.breastplate

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.kim.oraclelettres.ui.components.LetterRevelation
import com.kim.oraclelettres.ui.draw.NoteDialog
import com.kim.oraclelettres.ui.theme.NightEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.produceState
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.graphics.drawscope.scale
import com.kim.oraclelettres.data.model.DrawTheme
import com.kim.oraclelettres.ui.draw.PillButton
import com.kim.oraclelettres.ui.draw.ThemeChips
import com.kim.oraclelettres.ui.theme.GoldParticle
import kotlin.math.sin
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.roundToInt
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.runtime.DisposableEffect
import com.kim.oraclelettres.data.SettingsRepository
import com.kim.oraclelettres.ui.components.RevealMusic
import com.kim.oraclelettres.ui.components.SpeakerButton
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kim.oraclelettres.R
import com.kim.oraclelettres.data.Language
import androidx.compose.foundation.shape.CircleShape
import com.kim.oraclelettres.data.model.Letter
import com.kim.oraclelettres.data.model.Stone
import com.kim.oraclelettres.ui.components.StarryBackground
import com.kim.oraclelettres.ui.theme.CormorantGaramond
import com.kim.oraclelettres.ui.theme.FrankRuhlLibre
import com.kim.oraclelettres.ui.theme.Gold
import com.kim.oraclelettres.ui.theme.GoldBrush
import com.kim.oraclelettres.ui.theme.GoldLight
import com.kim.oraclelettres.ui.theme.Ivory
import com.kim.oraclelettres.ui.theme.IvoryLight
import com.kim.oraclelettres.ui.theme.NightCenter

/** Les champs de saisie : bords arrondis (22/11, le rectangle d'Android « n'était pas très joli »). */
private val FieldShape = RoundedCornerShape(16.dp)

// Le plateau : 3 colonnes, 4 rangées
private val BOARD_PAD = 22.dp              // marge à gauche et à droite des pierres
private val BOARD_VPAD = 6.dp              // marge au-dessus et au-dessous (petite : le bouton doit tenir à l'écran)
private val STONE_GAP = 8.dp
private const val STONE_SIZE = 0.82f       // diamètre du médaillon / largeur de sa case
// 20/11 (« on dirait des yeux et une bouche ») : les deux lettres rapprochées comme un mot, au centre de la pierre
// (avant : 0,30 et remontées de 0,12, avec le nom de la tribu dessous, elles faisaient un visage)
private const val LETTER_SPREAD = 0.20f     // demi-écart entre deux lettres / rayon
private const val LETTER_LIFT = 0.0f        // lettres remontées / rayon
private const val SHOW_TRIBE = true         // le nom de la tribu gravé en petit sous les lettres
private val EngravedBronze = Color(0xFF4A3410) // nom de la tribu sur une pierre claire (diamant)
private const val STONE_WIDE = 1.2f        // 20/11 : pierres en ovale couché, comme un pectoral de film (largeur / hauteur ; 1 = rond, 1,12 écarté)
private const val STONE_RIM_DP = 0f        // monture d'or autour d'une vraie pierre : aucune (choix du 17/11, essayé à 2 et 1 dp)
private const val STONE_RIM_ALPHA = 1f
private val ROOT_AREA = 96.dp               // place de la racine, au-dessus des pierres, pendant et après le tirage
private val BrightGold = Color(0xFFFFE9A8)  // une lettre tirée, dorée et lumineuse

// Couleurs des sphères de l'arbre (maquette demarrage_menu_E.html)
private val SphereRim = Color(0xFFE6C877)
private val SphereTop = Color(0xFF1C1F4A)
private val SphereBottom = Color(0xFF0B0C24)

/** Le pectoral : les 12 pierres, médaillons de nuit cerclés d'or (étape 7a : affichage et fiches). */
@Composable
fun BreastplateScreen(
    onBack: () -> Unit,
    onMeditate: (letterId: Int) -> Unit,
    viewModel: BreastplateViewModel = viewModel()
) {
    val data by viewModel.data.collectAsStateWithLifecycle()
    val letters by viewModel.letters.collectAsStateWithLifecycle()
    val selected by viewModel.selected.collectAsStateWithLifecycle()
    val introOpen by viewModel.introOpen.collectAsStateWithLifecycle()
    val draw by viewModel.draw.collectAsStateWithLifecycle()
    val roots by viewModel.roots.collectAsStateWithLifecycle()
    val scroll = rememberScrollState()
    var editing by rememberSaveable { mutableStateOf(false) }
    // La lettre dont on regarde la révélation (toucher une lettre de la racine)
    var revealed by rememberSaveable { mutableStateOf<Int?>(null) }

    BackHandler(enabled = revealed != null) { revealed = null }
    BackHandler(enabled = selected != null && revealed == null) { viewModel.select(null) }
    BackHandler(enabled = introOpen && revealed == null && selected == null) { viewModel.toggleIntro() }

    // La musique des tirages (07/12) : dès « Interroger le pectoral », jusqu'à « Interroger à nouveau »,
    // la sortie de l'écran ou l'arrière-plan ; le haut-parleur de l'en-tête la coupe et la relance
    val context = LocalContext.current
    var music by remember { mutableStateOf(false) }
    var muted by remember { mutableStateOf(false) }
    val musicOn by SettingsRepository.revealMusic(context).collectAsStateWithLifecycle(initialValue = false)
    val musicStarted by RevealMusic.started.collectAsStateWithLifecycle()
    val lifecycle by LocalLifecycleOwner.current.lifecycle.currentStateFlow.collectAsStateWithLifecycle()
    val foreground = lifecycle.isAtLeast(Lifecycle.State.STARTED)
    LaunchedEffect(draw.stage, foreground) {
        if (!foreground || draw.stage == DrawStage.IDLE) music = false
        else if (draw.stage == DrawStage.SHIMMER) music = true
    }
    LaunchedEffect(music) {
        muted = false
        if (music) { if (musicOn) RevealMusic.start(context) } else RevealMusic.stop()
    }
    DisposableEffect(Unit) { onDispose { RevealMusic.stop() } }

    // Le tirage commence : on remonte en haut, où la racine va se former
    LaunchedEffect(draw.stage == DrawStage.SHIMMER) {
        if (draw.stage == DrawStage.SHIMMER) scroll.animateScrollTo(0)
    }

    StarryBackground {
        val bp = data ?: return@StarryBackground
        // L'en-tête reste en haut (07/12), pour garder le haut-parleur à portée pendant la lecture
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
        // L'introduction s'ouvre par le « ? » de l'en-tête (20/11 : plus de texte repliable en haut)
        Header(
            onBack, onHelp = viewModel::toggleIntro,
            speaker = music && musicStarted, muted = muted,
            onSpeaker = {
                muted = !muted
                if (muted) RevealMusic.pause() else RevealMusic.resume()
            },
            modifier = Modifier.padding(horizontal = 20.dp)
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(scroll)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
        ) {
            Spacer(Modifier.height(4.dp))
            Board(
                stones = bp.stones,
                letters = letters,
                selected = selected,
                draw = draw,
                onTap = { id -> viewModel.select(if (id == selected) null else id) },
                onRootTap = { i -> revealed = draw.letters.getOrNull(i) }
            )

            // La question et le thème s'effacent en fondu quand le tirage commence (sans faire sauter la page)
            AnimatedVisibility(
                visible = draw.stage == DrawStage.IDLE,
                enter = fadeIn(tween(500)),
                exit = fadeOut(tween(600)) + shrinkVertically(tween(900, delayMillis = 600))
            ) {
                AskBlock(
                    question = draw.question,
                    onQuestion = viewModel::setQuestion,
                    theme = draw.theme,
                    onTheme = viewModel::setTheme,
                    onAsk = viewModel::interrogate
                )
            }
            when (draw.stage) {
                DrawStage.DONE -> Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                ) {
                    if (draw.question.isNotBlank()) {
                        Text(
                            text = Language.quote(draw.question.trim()),
                            textAlign = TextAlign.Center,
                            style = TextStyle(fontFamily = CormorantGaramond, fontStyle = FontStyle.Italic, fontSize = 18.sp, color = Ivory)
                        )
                    }
                    val drawn = draw.letters.mapNotNull { l -> letters.firstOrNull { it.id == l } }
                    RootReading(
                        letters = drawn,
                        theme = draw.theme,
                        roots = roots,
                        seed = draw.drawId,
                        note = draw.note,
                        onEditNote = { editing = true },
                        onMeditate = onMeditate,
                        onLetterTap = { revealed = it.id }
                    )
                    PillButton(
                        text = stringResource(R.string.bp_again),
                        onClick = viewModel::again,
                        modifier = Modifier.padding(top = 20.dp)
                    )
                }
                else -> Unit
            }
            Spacer(Modifier.height(if (selected != null) 260.dp else 40.dp))
        }
        }

        if (editing) {
            NoteDialog(
                initial = draw.note.orEmpty(),
                onSave = { viewModel.saveNote(it); editing = false },
                onDismiss = { editing = false }
            )
        }

        // La révélation d'une lettre de la racine, par-dessus ; toucher l'écran ou retour la referme
        revealed?.let { id ->
            letters.firstOrNull { it.id == id }?.let { letter ->
                Box(Modifier.fillMaxSize().background(NightEdge)) {
                    StarryBackground { LetterRevelation(letter = letter, onOpenReading = { revealed = null }) }
                }
            }
        }

        // L'introduction, par-dessus le pectoral (avant le premier tirage, puis par le « ? »)
        if (introOpen && revealed == null) {
            IntroDialog(text = bp.intro, onClose = viewModel::toggleIntro)
        }

        selected?.let { id ->
            bp.stones.firstOrNull { it.id == id }?.let { stone ->
                StoneCard(
                    stone = stone,
                    letters = stone.letters.mapNotNull { l -> letters.firstOrNull { it.id == l } },
                    onClose = { viewModel.select(null) },
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
        }
    }
}

@Composable
private fun Header(
    onBack: () -> Unit,
    onHelp: () -> Unit,
    speaker: Boolean,
    muted: Boolean,
    onSpeaker: () -> Unit,
    modifier: Modifier = Modifier
) {
    val backLabel = stringResource(R.string.back)
    val helpLabel = stringResource(R.string.bp_about)
    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier.padding(top = 8.dp)) {
        Text(
            text = "←",
            style = TextStyle(fontSize = 26.sp, color = Ivory),
            modifier = Modifier
                .semantics { contentDescription = backLabel }
                .clickable(onClick = onBack)
                .padding(8.dp)
        )
        Text(
            text = stringResource(R.string.menu_breastplate).uppercase(),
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
        // Le haut-parleur de la musique (07/12), à gauche du « ? », seulement pendant un tirage
        if (speaker) SpeakerButton(muted = muted, onClick = onSpeaker)
        // Le « ? » ouvre l'introduction, comme dans Mon ciel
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

/** L'introduction du pectoral (champ `intro`), dans une fenêtre par-dessus ; toucher à côté la referme. */
@Composable
private fun IntroDialog(text: String, onClose: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(NightEdge.copy(alpha = 0.78f))
            .clickable(interactionSource = null, indication = null, onClick = onClose)
            .padding(24.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .clip(RoundedCornerShape(20.dp))
                .background(NightCenter.copy(alpha = 0.95f))
                .border(1.dp, Gold.copy(alpha = 0.4f), RoundedCornerShape(20.dp))
                .clickable(interactionSource = null, indication = null) { }   // toucher la fenêtre ne la ferme pas
                .verticalScroll(rememberScrollState())
                .padding(24.dp)
        ) {
            Text(
                text = stringResource(R.string.bp_about).uppercase(),
                textAlign = TextAlign.Center,
                style = TextStyle(fontFamily = CormorantGaramond, fontWeight = FontWeight.Medium, fontSize = 17.sp, letterSpacing = 0.2.em, color = Gold)
            )
            Text(
                text = text,
                style = TextStyle(fontFamily = CormorantGaramond, fontSize = 19.sp, lineHeight = 27.sp, color = IvoryLight),
                modifier = Modifier.padding(top = 14.dp)
            )
            PillButton(
                text = stringResource(R.string.sky_close),
                onClick = onClose,
                modifier = Modifier.padding(top = 20.dp)
            )
        }
    }
}

/** Centre d'une pierre (en px) : 3 colonnes, 4 rangées. */
private fun stoneCenter(stone: Stone, cell: Float, pad: Float, gap: Float, vpad: Float) = Offset(
    pad + (stone.col - 1) * (cell + gap) + cell / 2f,
    vpad + (stone.row - 1) * (cell + gap) + cell / 2f
)

/** La forme finale d'une lettre en fin de mot (Kaph, Mem, Noun, Pé, Tsadé). */
private val FINAL_FORMS = mapOf(11 to "ך", 13 to "ם", 14 to "ן", 17 to "ף", 18 to "ץ")

/** Le pectoral : les 12 pierres posées sur le ciel, en 4 rangées de 3 (sans plateau ni cadre, 17/11). */
@Composable
private fun ColumnScope.Board(
    stones: List<Stone>,
    letters: List<Letter>,
    selected: Int?,
    draw: BreastplateDraw,
    onTap: (Int) -> Unit,
    onRootTap: (Int) -> Unit
) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val density = LocalDensity.current
        val pad = with(density) { BOARD_PAD.toPx() }
        val gap = with(density) { STONE_GAP.toPx() }
        val vpad = with(density) { BOARD_VPAD.toPx() }
        val w = with(density) { maxWidth.toPx() }
        val cell = (w - 2 * pad - 2 * gap) / 3f
        val radius = cell / 2f * STONE_SIZE
        val stonesH = 2 * vpad + 4 * cell + 3 * gap
        val rootFull = with(density) { ROOT_AREA.toPx() }

        // Pendant et après le tirage, la place de la racine s'ouvre au-dessus des pierres
        val rootOpen by animateFloatAsState(
            targetValue = if (draw.stage == DrawStage.IDLE) 0f else 1f,
            // Les pierres descendent lentement, sans à-coup, pour laisser la place à la racine
            animationSpec = tween(1600, easing = CubicBezierEasing(0.45f, 0f, 0.25f, 1f)),
            label = "rootOpen"
        )
        val top = rootFull * rootOpen
        val boardHeight: Dp = with(density) { (stonesH + top).toDp() }

        // Horloge du scintillement
        val time by produceState(0f) {
            val start = withFrameMillis { it }
            while (true) withFrameMillis { value = (it - start) / 1000f }
        }
        // La pierre qui vient de s'allumer pulse (deux fois si la lettre sort deux fois)
        val pulse = remember { Animatable(0f) }
        LaunchedEffect(draw.lit) {
            if (draw.lit > 0) {
                pulse.snapTo(0f)
                pulse.animateTo(1f, tween(450, easing = FastOutSlowInEasing))
                pulse.animateTo(0f, tween(900, easing = FastOutSlowInEasing))
            }
        }
        // Les 3 lettres quittent leurs pierres et montent former la racine
        val rise = remember { Animatable(0f) }
        LaunchedEffect(draw.stage) {
            when (draw.stage) {
                DrawStage.RISE -> rise.animateTo(1f, tween(RISE_MS.toInt() - 200, easing = FastOutSlowInEasing))
                DrawStage.DONE -> rise.snapTo(1f)
                else -> rise.snapTo(0f)
            }
        }

        // Les photos des pierres (stone_01 … stone_12) ; une pierre sans photo garde le médaillon de nuit
        val context = LocalContext.current
        val images: Map<Int, ImageBitmap?> = remember(stones) {
            stones.associate { s ->
                val id = context.resources.getIdentifier("stone_%02d".format(s.id), "drawable", context.packageName)
                s.id to if (id != 0) ImageBitmap.imageResource(context.resources, id) else null
            }
        }

        // Chaque lettre mesurée seule (pour l'allumer seule), le nom de la tribu, et la racine en grand
        val measurer = rememberTextMeasurer()
        val hebrew = { size: Float -> TextStyle(fontFamily = FrankRuhlLibre, fontWeight = FontWeight.Bold, fontSize = with(density) { size.toSp() }) }
        val glyphs: Map<Int, TextLayoutResult> = remember(letters, cell) {
            letters.associate { it.id to measurer.measure(it.char, hebrew(radius * 0.62f)) }
        }
        val tribes: Map<Int, TextLayoutResult> = remember(stones, cell) {
            stones.associate { it.id to measurer.measure(it.tribeHebrew, hebrew(radius * 0.21f)) }
        }
        val rootSize = rootFull * 0.62f
        val rootGlyphs: Map<String, TextLayoutResult> = remember(letters, cell) {
            (letters.map { it.char } + FINAL_FORMS.values).associateWith { measurer.measure(it, hebrew(rootSize)) }
        }

        val stoneOf: (Int) -> Stone? = { l -> stones.firstOrNull { l in it.letters } }
        // Position d'une lettre sur sa pierre : deux lettres côte à côte, la première à droite (ordre hébreu)
        fun letterPos(s: Stone, l: Int): Offset {
            val c = stoneCenter(s, cell, pad, gap, vpad) + Offset(0f, top)
            val n = s.letters.size
            val k = s.letters.indexOf(l)
            val dx = if (n == 2) (if (k == 0) 1f else -1f) * radius * LETTER_SPREAD else 0f
            return Offset(c.x + dx, c.y - radius * LETTER_LIFT)
        }
        // La fiche d'une pierre ne s'ouvre qu'après le tirage (avant, un texte gênait : 17/11)
        val busy = draw.stage != DrawStage.DONE

        Canvas(
            Modifier
                .fillMaxWidth()
                .height(boardHeight)
                .pointerInput(stones, cell, top, busy) {
                    if (!busy) detectTapGestures { pos ->
                        // Une lettre de la racine (en haut), sinon une pierre
                        if (pos.y < top) {
                            val i = (0..2).minByOrNull { k -> kotlin.math.abs(w / 2f + (1 - k) * rootSize * 1.05f - pos.x) }
                            i?.let(onRootTap)
                        } else {
                            stones.firstOrNull { (stoneCenter(it, cell, pad, gap, vpad) + Offset(0f, top) - pos).getDistance() < cell / 2f }
                                ?.let { onTap(it.id) }
                        }
                    }
                }
        ) {
            val litLetters = draw.letters.take(draw.lit)
            val litStones = litLetters.mapNotNull { stoneOf(it)?.id }.toSet()
            val current = draw.letters.getOrNull(draw.lit - 1)?.let { stoneOf(it)?.id }

            stones.forEach { s ->
                val c = stoneCenter(s, cell, pad, gap, vpad) + Offset(0f, top)
                // Lumière de la pierre : scintillement, puis allumée (et pulsation à l'allumage)
                val shimmer = if (draw.stage == DrawStage.SHIMMER) 0.5f + 0.5f * sin(time * 3.2f + s.id * 1.3f) else 0f
                val light = when {
                    s.id in litStones && draw.stage != DrawStage.IDLE -> 0.6f + if (s.id == current && draw.stage == DrawStage.LIGHTING) 0.4f * pulse.value else 0f
                    else -> 0.45f * shimmer
                }
                val dimmed = draw.stage in setOf(DrawStage.LIGHTING, DrawStage.RISE, DrawStage.DONE) && s.id !in litStones
                drawStone(s, images[s.id], c, radius, if (SHOW_TRIBE) tribes[s.id] else null, light, dimmed, selected = s.id == selected)

                // Les lettres gravées : celles qui sont tirées deviennent dorées et lumineuses
                s.letters.forEach { l ->
                    val layout = glyphs[l] ?: return@forEach
                    val drawnHere = l in litLetters && draw.stage != DrawStage.IDLE
                    if (drawnHere && rise.value > 0f) return@forEach   // elle est partie former la racine
                    val p = letterPos(s, l)
                    drawText(
                        layout,
                        color = if (drawnHere) BrightGold else GoldLight.copy(alpha = if (dimmed || (draw.stage != DrawStage.IDLE && draw.stage != DrawStage.SHIMMER)) 0.55f else 1f),
                        topLeft = Offset(p.x - layout.size.width / 2f, p.y - layout.size.height / 2f),
                        shadow = if (drawnHere) Shadow(GoldParticle, blurRadius = 12.dp.toPx())
                        else if (images[s.id] != null) Shadow(Color.Black.copy(alpha = 0.9f), blurRadius = 5.dp.toPx()) else null
                    )
                }
            }

            // La racine : les 3 lettres montent et s'alignent de droite à gauche
            if (rise.value > 0f) {
                val e = rise.value
                draw.letters.forEachIndexed { i, l ->
                    val s = stoneOf(l) ?: return@forEachIndexed
                    val from = letterPos(s, l)
                    val to = Offset(w / 2f + (1 - i) * rootSize * 1.05f, rootFull * 0.52f)
                    val pos = from + (to - from) * e
                    val char = if (i == 2 && e > 0.6f) FINAL_FORMS[l] ?: letters.first { it.id == l }.char
                    else letters.first { it.id == l }.char
                    val layout = rootGlyphs[char] ?: return@forEachIndexed
                    val k = (radius * 0.62f / rootSize) + (1f - radius * 0.62f / rootSize) * e
                    scale(k, pivot = pos) {
                        drawText(
                            layout,
                            color = BrightGold,
                            topLeft = Offset(pos.x - layout.size.width / 2f, pos.y - layout.size.height / 2f),
                            shadow = Shadow(GoldParticle, blurRadius = (12 + 8 * e).dp.toPx())
                        )
                    }
                }
            }
        }
    }
}

/**
 * Une pierre : la photo découpée en ovale couché (ou, sans photo, un médaillon de nuit à anneau de couleur),
 * le nom de la tribu, et sa lumière pendant le tirage. Les lettres sont dessinées à part.
 */
private fun DrawScope.drawStone(
    stone: Stone,
    image: ImageBitmap?,
    c: Offset,
    r: Float,
    tribe: TextLayoutResult?,
    light: Float,
    dimmed: Boolean,
    selected: Boolean
) {
    // La pierre allumée brille d'une lumière dorée autour d'elle
    // La pierre est un ovale couché : demi-largeur rx, demi-hauteur r (rx = r : un rond)
    val rx = r * STONE_WIDE
    val oval = Rect(c.x - rx, c.y - r, c.x + rx, c.y + r)
    if (light > 0f) {
        drawOval(
            Brush.radialGradient(
                listOf(GoldParticle.copy(alpha = 0.75f * light), Color.Transparent),
                center = c, radius = rx * 1.55f
            ),
            topLeft = Offset(c.x - rx * 1.55f, c.y - r * 1.55f), size = Size(2 * rx * 1.55f, 2 * r * 1.55f)
        )
    }
    if (selected) {
        val m = 5.dp.toPx()
        drawOval(GoldLight, topLeft = Offset(oval.left - m, oval.top - m), size = Size(oval.width + 2 * m, oval.height + 2 * m), style = Stroke(1.5.dp.toPx()))
    }
    if (image != null) {
        clipPath(Path().apply { addOval(oval) }) {
            // La photo carrée couvre l'ovale : sa largeur, centrée (le haut et le bas sont coupés)
            drawImage(
                image,
                dstOffset = IntOffset((c.x - rx).roundToInt(), (c.y - rx).roundToInt()),
                dstSize = IntSize((2 * rx).roundToInt(), (2 * rx).roundToInt())
            )
            // Elle s'éclaire de l'intérieur, ou s'assombrit si elle n'a pas parlé
            if (light > 0f) drawOval(Color.White.copy(alpha = 0.22f * light), topLeft = oval.topLeft, size = oval.size)
            if (dimmed) drawOval(Color.Black.copy(alpha = 0.35f), topLeft = oval.topLeft, size = oval.size)
        }
    } else {
        drawCircle(
            Brush.radialGradient(listOf(SphereTop, SphereBottom), center = Offset(c.x, c.y - r * 0.3f), radius = r),
            radius = r, center = c
        )
        drawCircle(Color(stone.color), radius = r * 0.86f, center = c, style = Stroke(2.2.dp.toPx()))
        drawCircle(SphereRim, radius = r, center = c, style = Stroke(2.dp.toPx()))
    }
    if (image != null && STONE_RIM_DP > 0f) {
        drawCircle(SphereRim.copy(alpha = STONE_RIM_ALPHA), radius = r, center = c, style = Stroke(STONE_RIM_DP.dp.toPx()))
    }
    tribe?.let {
        // Sur une pierre très claire (le diamant), l'or se perdait : le nom y est gravé en bronze sombre
        val clear = image != null && Color(stone.color).luminance() > 0.6f
        drawText(
            it,
            color = when {
                clear -> EngravedBronze.copy(alpha = if (dimmed) 0.55f else 0.95f)
                image != null -> GoldLight.copy(alpha = if (dimmed) 0.5f else 0.85f)
                else -> SphereRim.copy(alpha = 0.6f)
            },
            topLeft = Offset(c.x - it.size.width / 2f, c.y + r * 0.52f - it.size.height / 2f),
            shadow = when {
                clear -> Shadow(Color.White.copy(alpha = 0.6f), blurRadius = 3.dp.toPx())
                image != null -> Shadow(Color.Black.copy(alpha = 0.9f), blurRadius = 5.dp.toPx())
                else -> null
            }
        )
    }
}

/** Avant le tirage : la question (facultative), le thème, et « Interroger le pectoral ». */
@Composable
private fun AskBlock(
    question: String,
    onQuestion: (String) -> Unit,
    theme: DrawTheme,
    onTheme: (DrawTheme) -> Unit,
    onAsk: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth().padding(top = 2.dp)) {
        OutlinedTextField(
            shape = FieldShape,
            value = question,
            onValueChange = onQuestion,
            placeholder = {
                Text(
                    stringResource(R.string.bp_question_hint),
                    style = TextStyle(fontFamily = CormorantGaramond, fontStyle = FontStyle.Italic, fontSize = 15.sp, color = Ivory.copy(alpha = 0.55f))
                )
            },
            textStyle = TextStyle(fontFamily = CormorantGaramond, fontSize = 18.sp, color = IvoryLight),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Gold,
                unfocusedBorderColor = Gold.copy(alpha = 0.35f),
                cursorColor = Gold
            ),
            modifier = Modifier.fillMaxWidth()
        )
        ThemeChips(selected = theme, drawn = emptySet(), onSelect = onTheme, modifier = Modifier.padding(top = 8.dp))
        PillButton(
            text = stringResource(R.string.bp_ask),
            onClick = onAsk,
            modifier = Modifier.padding(top = 12.dp)
        )
    }
}

/** La fiche d'une pierre : nom, tribu et sens du nom, lettres gravées. */
@Composable
private fun StoneCard(stone: Stone, letters: List<Letter>, onClose: () -> Unit, modifier: Modifier) {
    val closeLabel = stringResource(R.string.sky_close)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(12.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(NightCenter.copy(alpha = 0.96f))
            .border(1.dp, Gold.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
            .pointerInput(Unit) { detectTapGestures { } }
    ) {
        Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(18.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color(stone.color))
                        .border(1.dp, GoldLight, RoundedCornerShape(50))
                )
                Text(
                    text = stone.hebrewName,
                    style = TextStyle(brush = GoldBrush, fontFamily = FrankRuhlLibre, fontWeight = FontWeight.Bold, fontSize = 26.sp),
                    modifier = Modifier.padding(start = 12.dp)
                )
                Text(
                    text = "${stone.name} · ${stone.translit}",
                    style = TextStyle(fontFamily = CormorantGaramond, fontSize = 19.sp, color = IvoryLight),
                    modifier = Modifier.padding(start = 12.dp, end = 32.dp)
                )
            }
            Text(
                text = stringResource(R.string.bp_tribe, stone.tribe, stone.tribeHebrew),
                style = TextStyle(fontFamily = CormorantGaramond, fontSize = 18.sp, color = Ivory),
                modifier = Modifier.padding(top = 8.dp)
            )
            Text(
                text = stone.tribeMeaning,
                style = TextStyle(fontFamily = CormorantGaramond, fontStyle = FontStyle.Italic, fontSize = 18.sp, color = Gold)
            )
            Text(
                text = stringResource(R.string.bp_engraved) + "  " + letters.joinToString("  ·  ") { "${it.char} ${it.name}" },
                style = TextStyle(fontFamily = CormorantGaramond, fontSize = 18.sp, color = Ivory),
                modifier = Modifier.padding(top = 8.dp)
            )
        }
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
