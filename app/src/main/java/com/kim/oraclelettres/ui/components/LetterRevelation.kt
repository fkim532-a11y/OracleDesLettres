package com.kim.oraclelettres.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import com.kim.oraclelettres.data.model.Letter
import com.kim.oraclelettres.ui.theme.CormorantGaramond
import com.kim.oraclelettres.ui.theme.FrankRuhlLibre
import com.kim.oraclelettres.ui.theme.GoldBrush
import com.kim.oraclelettres.ui.theme.GoldTextureBrush
import com.kim.oraclelettres.R
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.graphics.ImageBitmap
import com.kim.oraclelettres.ui.theme.GoldParticle
import com.kim.oraclelettres.ui.theme.Ivory
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.sin
import androidx.compose.ui.graphics.lerp
import kotlin.random.Random

// Disposition, en proportion de l'écran (réglée sur la maquette essai_tirage_aleph.html)
// 20/11 : la grande lettre en « feuille d'or » (photo gold_leaf), gardée ; false = l'or poli de GoldBrush
private const val GOLD_LEAF_TRIAL = true

private const val LETTER_FONT = 0.44f    // taille de police de la lettre / hauteur de l'écran
private const val LETTER_TOP = -0.01f    // haut de la boîte de texte (le dessin commence vers 15 %)
private const val NAME_TOP = 0.495f      // haut du nom
private const val NAME_FONT = 0.02f      // taille du nom / hauteur de l'écran
private const val SYMBOL_ZONE_TOP = 0.555f    // le symbole vit sous le nom…
private const val SYMBOL_ZONE_BOTTOM = 0.90f   // …et au-dessus de la flèche ; il est centré dans cette zone

// Petits décalages verticaux pour les lettres qui dépassent (fraction de la hauteur, + = plus bas)
private val LETTER_NUDGE = mapOf(
    12 to 0.05f,    // Lamed : sa hampe montait jusqu'en haut de l'écran
    19 to -0.03f    // Qoph : sa jambe descendait jusqu'au nom
)

// D'où partent les particules, dans le symbole : (x, y, largeur de la source), en fraction du symbole.
// Par défaut : le haut du symbole, sur toute sa largeur.
private data class ParticleSource(val x: Float, val y: Float, val spread: Float)
private val DEFAULT_SOURCE = ParticleSource(0.5f, 0.03f, 1f)
private val PARTICLE_SOURCES = mapOf(
    1 to ParticleSource(0.74f, 0.24f, 0.22f),  // Aleph : dans le souffle du bœuf, à mi-hauteur de la fumée
    7 to ParticleSource(0.63f, 0.17f, 0.08f),  // Zayin : la flamme de la grande bougie
    10 to ParticleSource(0.49f, 0.135f, 0.06f), // Yod : l'étincelle au-dessus de la main
    11 to ParticleSource(0.50f, 0.15f, 0.05f),  // Kaph : la goutte d'or au-dessus des mains
    16 to ParticleSource(0.48f, 0.52f, 0.14f),  // Ayin : le cœur de la source, comme des bulles
    19 to ParticleSource(0.70f, 0.45f, 0.18f),  // Qoph : le soleil levant
    21 to ParticleSource(0.50f, 0.06f, 0.18f),  // Shin : le sommet de la flamme
    2 to ParticleSource(0.60f, 0.55f, 0.10f),   // Beth : la porte allumée
    3 to ParticleSource(0.63f, 0.05f, 0.05f),   // Guimel : la lune
    4 to ParticleSource(0.60f, 0.50f, 0.08f),   // Daleth : la lumière derrière la porte
    5 to ParticleSource(0.50f, 0.72f, 0.08f),   // Hé : les mains levées
    6 to ParticleSource(0.50f, 0.15f, 0.20f),   // Vav : l'étoile du pilier, parmi les constellations
    8 to ParticleSource(0.50f, 0.04f, 0.12f),   // Heth : la cime de l'arbuste
    9 to ParticleSource(0.515f, 0.50f, 0.06f),  // Teth : la graine
    12 to ParticleSource(0.49f, 0.10f, 0.03f),  // Lamed : la pointe de l'aiguillon
    13 to ParticleSource(0.60f, 0.10f, 0.20f),  // Mem : la crête de la vague
    14 to ParticleSource(0.86f, 0.20f, 0.05f),  // Noun : la bouche du poisson, comme des bulles
    17 to ParticleSource(0.80f, 0.50f, 0.25f),  // Pé : le souffle
    18 to ParticleSource(0.45f, 0.03f, 0.10f),  // Tsadé : le haut du roseau
    20 to ParticleSource(0.40f, 0.22f, 0.12f),  // Resh : au-dessus de la tête, comme des pensées
    22 to ParticleSource(0.60f, 0.40f, 0.08f)   // Tav : le sceau
)

// Petites lumières vivantes posées sur un symbole (flammes…) : (x, y, rayon) en fraction du symbole
// strength : intensité (1 = flamme vive ; moins pour une lueur large comme le soleil de Qoph)
// fire : vacillement rapide et irrégulier, comme un feu (sinon : lent, comme une bougie)
private data class SymbolLight(val x: Float, val y: Float, val radius: Float, val strength: Float = 1f, val fire: Boolean = false)
private val SYMBOL_LIGHTS = mapOf(
    7 to listOf(                               // Zayin : les deux bougies allumées
        SymbolLight(0.628f, 0.205f, 0.075f),
        SymbolLight(0.706f, 0.410f, 0.060f)
    ),
    10 to listOf(SymbolLight(0.49f, 0.135f, 0.075f)),                  // Yod : l'étincelle palpite
    11 to listOf(SymbolLight(0.50f, 0.150f, 0.050f)),                  // Kaph : la goutte luit
    16 to listOf(SymbolLight(0.48f, 0.585f, 0.10f, strength = 0.55f)), // Ayin : le cœur du tourbillon
    19 to listOf(SymbolLight(0.70f, 0.49f, 0.16f, strength = 0.6f)),   // Qoph : le soleil à l'horizon
    21 to listOf(                                                      // Shin : une lueur par flamme, qui vacille comme un feu
        SymbolLight(0.22f, 0.70f, 0.07f, strength = 0.55f, fire = true),
        SymbolLight(0.50f, 0.66f, 0.08f, strength = 0.6f, fire = true),
        SymbolLight(0.80f, 0.70f, 0.07f, strength = 0.55f, fire = true)
    ),
    2 to listOf(SymbolLight(0.60f, 0.64f, 0.12f, strength = 0.55f, fire = true)), // Beth : la porte vacille comme un foyer
    3 to listOf(SymbolLight(0.63f, 0.05f, 0.08f, strength = 0.7f)),               // Guimel : la lune
    4 to listOf(SymbolLight(0.60f, 0.56f, 0.18f, strength = 0.45f)),              // Daleth : la lumière derrière la porte
    5 to listOf(SymbolLight(0.50f, 0.32f, 0.13f, strength = 0.4f)),               // Hé : sous l'arche
    6 to listOf(SymbolLight(0.50f, 0.17f, 0.04f, strength = 0.9f)),               // Vav : l'étoile du pilier
    9 to listOf(SymbolLight(0.515f, 0.52f, 0.07f, strength = 0.8f)),              // Teth : la graine
    12 to listOf(SymbolLight(0.49f, 0.11f, 0.03f, strength = 0.8f)),              // Lamed : la pointe
    15 to listOf(SymbolLight(0.50f, 0.45f, 0.25f, strength = 0.3f)),              // Samekh : le cœur du cercle
    22 to listOf(SymbolLight(0.60f, 0.46f, 0.10f, strength = 0.7f))               // Tav : le sceau
)

// Flammèches : petites braises rouges et orangées qui montent des flammes en vacillant et s'éteignent.
// Zones de départ (x, y, largeur) en fraction du symbole.
// spray : gouttelettes qui jaillissent puis retombent (Mem), sinon braises qui montent (Shin)
private class Embers(val zones: List<ParticleSource>, val start: Color, val end: Color, val spray: Boolean = false)
private val EMBERS = mapOf(
    21 to Embers(                              // Shin : les trois flammes ; orange clair qui rougit en refroidissant
        listOf(
            ParticleSource(0.22f, 0.64f, 0.16f),
            ParticleSource(0.50f, 0.54f, 0.16f),
            ParticleSource(0.80f, 0.64f, 0.16f)
        ),
        start = Color(0xFFFFB347), end = Color(0xFFF04A2A)
    ),
    13 to Embers(                              // Mem : gouttelettes argentées qui jaillissent de la crête
        listOf(ParticleSource(0.62f, 0.14f, 0.16f)),
        start = Color(0xFFF2F5FA), end = Color(0xFF9FB4D8), spray = true
    )
)
private const val EMBER_COUNT = 30
private const val PARTICLE_COUNT = 35

// Une particule dorée : elle naît en haut du symbole et monte vers la lettre en s'effaçant
private class Particle(
    val x: Float,        // position de départ dans la largeur du symbole (-0.5..0.5)
    val delay: Float,    // secondes avant la première apparition
    val life: Float,     // durée d'une montée (s)
    val rise: Float,     // vitesse de montée (fraction de hauteur d'écran par seconde)
    val sway: Float      // petit balancement horizontal
)

/**
 * La révélation d'une lettre (écran central de l'application) :
 * voile, symbole argenté, particules dorées, la lettre qui se forme, son nom, le halo qui respire.
 * Aucun autre texte. Au bout de 2 s, une petite flèche ↑ invite à ouvrir la lecture.
 */
@Composable
fun LetterRevelation(
    letter: Letter,
    onOpenReading: () -> Unit,
    modifier: Modifier = Modifier
) {
    val veil = remember { Animatable(0f) }
    val symbolAppear = remember { Animatable(0f) }
    val letterAppear = remember { Animatable(0f) }
    val nameAppear = remember { Animatable(0f) }
    val arrowAppear = remember { Animatable(0f) }
    val particlesOn = remember { Animatable(0f) }

    // Déroulé (temps depuis le début), comme la maquette
    LaunchedEffect(letter.id) {
        launch { delay(300); veil.animateTo(0.35f, tween(1800)) }
        launch { delay(1200); symbolAppear.animateTo(1f, tween(2800, easing = FastOutSlowInEasing)) }
        launch { delay(3500); particlesOn.snapTo(1f) }
        launch { delay(4300); letterAppear.animateTo(1f, tween(2200, easing = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f))) }
        launch { delay(6400); nameAppear.animateTo(1f, tween(2000)) }
        launch { delay(8400); arrowAppear.animateTo(1f, tween(1200)) }
    }

    // Respiration du halo : cycle de 5 s
    val breath by rememberInfiniteTransition(label = "halo").animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2500, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "breath"
    )

    // Horloge des particules
    val particleTime = produceState(0f) {
        val start = withFrameNanos { it }
        while (true) withFrameNanos { value = (it - start) / 1_000_000_000f }
    }
    val particles = remember(letter.id) {
        List(PARTICLE_COUNT) {
            Particle(
                x = Random.nextFloat() - 0.5f,
                delay = Random.nextFloat() * 3.5f,
                life = Random.nextFloat() * 4f + 4f,
                rise = Random.nextFloat() * 0.03f + 0.02f,
                sway = (Random.nextFloat() - 0.5f) * 0.02f
            )
        }
    }
    val particleStart = remember(letter.id) { floatArrayOf(-1f) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            // Toucher l'écran ou glisser vers le haut ouvre la lecture, une fois la flèche visible
            .pointerInput(letter.id) {
                detectVerticalDragGestures { _, dragAmount ->
                    if (dragAmount < -12f && arrowAppear.value > 0.5f) onOpenReading()
                }
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { if (arrowAppear.value > 0.5f) onOpenReading() }
    ) {
        val density = LocalDensity.current
        val w = maxWidth
        val h = maxHeight
        val letterFont = with(density) { (h * LETTER_FONT).toSp() }
        val nameFont = with(density) { (h * NAME_FONT).toSp() }
        val haloRadius = with(density) { (5.dp + 5.dp * breath).toPx() }
        val haloAlpha = 0.33f + 0.20f * breath

        // Voile noir sur le ciel
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = veil.value }
                .background(Color.Black)
        )

        // Symbole : largeur symbolWidth × écran, centré dans la zone sous le nom
        val symbolTop: Float      // en fraction de la hauteur
        var symbolWFrac = 0f      // largeur affichée du symbole (fraction de la largeur)
        var symbolHFrac = 0f      // hauteur affichée du symbole (fraction de la hauteur)
        if (letter.symbolRes != 0) {
            val painter = painterResource(letter.symbolRes)
            val ratio = painter.intrinsicSize.height / painter.intrinsicSize.width
            val maxHeight = h * (SYMBOL_ZONE_BOTTOM - SYMBOL_ZONE_TOP)
            var symbolW = w * letter.symbolWidth
            var symbolH = symbolW * ratio
            if (symbolH > maxHeight) {
                symbolH = maxHeight
                symbolW = symbolH / ratio
            }
            symbolTop = (SYMBOL_ZONE_TOP + SYMBOL_ZONE_BOTTOM) / 2f - symbolH / h / 2f
            symbolWFrac = symbolW / w
            symbolHFrac = symbolH / h
            Image(
                painter = painter,
                contentDescription = letter.pictogram,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = h * symbolTop)
                    .size(symbolW, symbolH)
                    .graphicsLayer {
                        alpha = 0.78f * symbolAppear.value
                        val s = 0.97f + 0.03f * symbolAppear.value
                        scaleX = s; scaleY = s
                    }
                    .blur(5.dp * (1f - symbolAppear.value)) // flou qui se dissipe (Android 12+)
            )
        } else {
            symbolTop = SYMBOL_ZONE_BOTTOM
        }

        // Flammes allumées : un halo doré qui vacille doucement, posé sur le symbole
        val lights = SYMBOL_LIGHTS[letter.id].orEmpty()
        val embers = EMBERS[letter.id]
        if (lights.isNotEmpty() || embers != null) {
            Canvas(Modifier.fillMaxSize()) {
                val appear = symbolAppear.value
                if (appear == 0f) return@Canvas
                val t = particleTime.value
                val left = (0.5f - symbolWFrac / 2f) * size.width
                val top = symbolTop * size.height
                val sw = symbolWFrac * size.width
                val sh = symbolHFrac * size.height
                lights.forEachIndexed { i, light ->
                    // vacillement : deux ondes lentes mêlées
                    val flicker = if (light.fire)
                        0.78f + 0.12f * sin(t * 2.6f + i * 2.1f) + 0.07f * sin(t * 4.3f + i * 4.7f) + 0.03f * sin(t * 7.1f + i)
                    else 0.88f + 0.08f * sin(t * 2.4f + i * 2f) + 0.04f * sin(t * 4.1f + i)
                    val center = Offset(left + light.x * sw, top + light.y * sh)
                    val r = light.radius * sh * flicker
                    drawCircle(
                        brush = Brush.radialGradient(
                            0f to Color(0xFFFFF3C4).copy(alpha = 0.95f * appear * light.strength),
                            0.25f to GoldParticle.copy(alpha = 0.75f * appear * light.strength),
                            1f to Color.Transparent,
                            center = center, radius = r * 1.5f
                        ),
                        radius = r * 1.5f,
                        center = center
                    )
                }
                // Les flammèches : chacune naît dans une flamme, monte en ondulant, passe de l'orange au rouge et s'éteint
                if (embers != null) repeat(EMBER_COUNT) { i ->
                    val life = 1.6f + 1.4f * frac(i * 0.618f)
                    val age = t + life * frac(i * 0.377f)          // départs décalés
                    val k = (age % life) / life
                    val loop = (age / life).toInt()
                    val zone = embers.zones[i % embers.zones.size]
                    val dx = (frac(i * 0.731f + loop * 0.513f) - 0.5f) * zone.spread
                    val x: Float
                    val y: Float
                    if (embers.spray) {
                        // jaillit vers le haut et la droite, puis retombe
                        x = left + (zone.x + dx) * sw + k * sw * (0.05f + 0.10f * frac(i * 0.83f))
                        y = top + zone.y * sh - sh * (0.22f + 0.12f * frac(i * 0.29f)) * 4f * k * (1f - k) + k * k * sh * 0.08f
                    } else {
                        x = left + (zone.x + dx) * sw + sin(t * 2.2f + i * 1.3f) * 4.dp.toPx() * k
                        y = top + zone.y * sh - k * sh * (0.30f + 0.15f * frac(i * 0.29f))
                    }
                    val a = (if (k < 0.15f) k / 0.15f else 1f - (k - 0.15f) / 0.85f) * (0.75f + 0.25f * sin(t * 9f + i * 2.7f))
                    drawCircle(
                        color = lerp(embers.start, embers.end, k).copy(alpha = (a * appear).coerceIn(0f, 1f)),
                        radius = (1.5f + 1.5f * frac(i * 0.457f)).dp.toPx() * (1f - 0.4f * k),
                        center = Offset(x, y)
                    )
                }
            }
        }

        // Particules dorées : de la source du symbole (son haut, ou le souffle du bœuf…) vers la lettre
        val source = PARTICLE_SOURCES[letter.id] ?: DEFAULT_SOURCE
        val sourceX = 0.5f + (source.x - 0.5f) * symbolWFrac
        val sourceY = symbolTop + source.y * symbolHFrac
        val sourceWidth = source.spread * symbolWFrac
        Canvas(Modifier.fillMaxSize()) {
            if (particlesOn.value == 0f) return@Canvas
            val now = particleTime.value
            if (particleStart[0] < 0f) particleStart[0] = now
            val t = now - particleStart[0]
            val radius = 1.4.dp.toPx()
            particles.forEachIndexed { i, p ->
                val age = t - p.delay
                if (age < 0f) return@forEachIndexed
                val loop = (age / p.life).toInt()
                val k = (age % p.life) / p.life
                val a = if (k < 0.2f) k / 0.2f else 1f - (k - 0.2f) / 0.8f
                // chaque montée part d'un endroit un peu différent
                val jitter = sin((i * 12.9898f + loop * 78.233f)) * 0.15f
                val x = sourceX + (p.x * 0.5f + jitter) * sourceWidth + p.sway * k * 10f
                val y = sourceY - p.rise * (age % p.life)
                drawCircle(
                    color = GoldParticle.copy(alpha = (a * 0.75f).coerceIn(0f, 1f)),
                    radius = radius,
                    center = Offset(x * size.width, y * size.height)
                )
            }
        }

        // La lettre : se forme (fondu et grandissement), puis son halo respire
        val goldLeaf = ImageBitmap.imageResource(R.drawable.gold_leaf)
        val letterBrush = remember(goldLeaf) { if (GOLD_LEAF_TRIAL) GoldTextureBrush(goldLeaf) else GoldBrush }
        Text(
            text = letter.char,
            textAlign = TextAlign.Center,
            style = TextStyle(
                brush = letterBrush,
                fontFamily = FrankRuhlLibre,
                fontWeight = FontWeight.Bold,
                fontSize = letterFont,
                lineHeight = letterFont,
                shadow = Shadow(
                    color = GoldParticle.copy(alpha = haloAlpha * letterAppear.value),
                    blurRadius = haloRadius
                )
            ),
            modifier = Modifier
                .fillMaxWidth()
                .offset(y = h * (LETTER_TOP + (LETTER_NUDGE[letter.id] ?: 0f)))
                .graphicsLayer {
                    alpha = letterAppear.value
                    val s = 0.6f + 0.4f * letterAppear.value
                    scaleX = s; scaleY = s
                }
        )

        // Le nom, en capitales espacées
        Text(
            text = letter.name.uppercase(),
            textAlign = TextAlign.Center,
            style = TextStyle(
                fontFamily = CormorantGaramond,
                fontSize = nameFont,
                letterSpacing = 0.45.em,
                color = Ivory.copy(alpha = 0.9f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .offset(y = h * NAME_TOP)
                .graphicsLayer { alpha = nameAppear.value }
        )

        // Petite flèche vers le haut, sans texte
        val arrowLift by rememberInfiniteTransition(label = "arrow").animateFloat(
            initialValue = 0f, targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(1600, easing = LinearEasing), RepeatMode.Reverse),
            label = "lift"
        )
        Text(
            text = "︿",
            textAlign = TextAlign.Center,
            style = TextStyle(fontSize = nameFont * 1.6f, color = Ivory),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 6.dp)
                .offset(y = (-4).dp * arrowLift)
                .graphicsLayer { alpha = 0.7f * arrowAppear.value }
        )
    }
}

/** Partie décimale : un « hasard » fixe pour chaque flammèche. */
private fun frac(v: Float): Float = v - kotlin.math.floor(v)
