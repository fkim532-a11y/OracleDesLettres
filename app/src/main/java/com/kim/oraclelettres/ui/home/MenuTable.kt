package com.kim.oraclelettres.ui.home

import androidx.annotation.StringRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.kim.oraclelettres.R
import com.kim.oraclelettres.ui.theme.CormorantGaramond
import com.kim.oraclelettres.ui.theme.FrankRuhlLibre
import com.kim.oraclelettres.ui.theme.Gold
import com.kim.oraclelettres.ui.theme.GoldLight
import com.kim.oraclelettres.ui.theme.GoldParticle
import com.kim.oraclelettres.ui.theme.Ivory
import com.kim.oraclelettres.ui.theme.IvoryLight
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val FooterGrey = Color(0xFF8F8AA8)

/** Hauteur d'écran de référence (le téléphone de François, 853 dp) et agrandissement de la table à cette hauteur. */
private const val REF_HEIGHT_DP = 853f
private const val MENU_GROWTH = 1.3f

/**
 * Les tailles de la table suivent la hauteur de l'écran (19/11 : à 100 %, elle était trop petite) ;
 * [k] multiplie les tailles de base. Un texte garde au moins sa taille « sp » : le réglage du
 * téléphone l'emporte s'il donne plus grand.
 */
@Composable
private fun menuScale(): Float =
    (LocalConfiguration.current.screenHeightDp / REF_HEIGHT_DP * MENU_GROWTH).coerceAtLeast(1f)

/** Taille de texte : la plus grande entre [base] sp (réglage du téléphone) et [base] × [k] dp (taille de l'écran). */
@Composable
private fun textSize(base: Float, k: Float): TextUnit = with(LocalDensity.current) {
    maxOf(base.sp.toPx(), (base * k).dp.toPx()).toSp()
}

/** Une entrée de la table : son libellé et la page qu'elle ouvre. */
class MenuEntry(@param:StringRes val label: Int, val onClick: () -> Unit)

/**
 * Le menu de l'accueil (modèle G, 19/11) : une table, comme celle d'un livre ancien.
 * En haut la lettre du jour en or (une étoile si elle n'est pas tirée), puis les entrées
 * en capitales espacées séparées par de petits filets d'or, et le pied de page.
 */
@Composable
fun MenuTable(
    dailyLetter: String?,
    onDaily: () -> Unit,
    entries: List<MenuEntry>,
    onJournal: () -> Unit,
    onSettings: () -> Unit,
    onAbout: () -> Unit,
    onRevelationTest: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val k = menuScale()
    BoxWithConstraints(modifier) {
    // Anneau : 37,5 % de la largeur (comme le modèle), sans dépasser 21 % de la hauteur
    val ringDiameter = minOf(maxWidth * 0.375f, maxHeight * 0.21f)
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxSize()) {
        Spacer(Modifier.weight(1f))

        // La lettre du jour (24/11, d'après le modèle) : dans un anneau de poussière d'or,
        // sous elle « LETTRE DU JOUR », écrit comme une entrée du menu
        // (24/11 : en petit or avec une étoile, elle semblait ne plus faire partie du menu)
        Flash(onClick = onDaily, k = k) { glow ->
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                DailyMedallion(dailyLetter, glow, ringDiameter)
                Spacer(Modifier.height(ringDiameter * 0.16f))
                EntryText(stringResource(R.string.menu_daily), glow, k)
            }
        }

        // Les entrées, séparées par un petit filet d'or (le premier sous la lettre du jour)
        entries.forEach { entry ->
            Filet(k)
            Flash(onClick = entry.onClick, k = k) { glow ->
                EntryText(stringResource(entry.label), glow, k)
            }
        }

        Spacer(Modifier.weight(1f))
        Footer(onJournal, onSettings, onAbout, onRevelationTest, k)
    }
    }
}

/** Le nom d'une entrée : capitales espacées en ivoire, qui s'éclairent en or au toucher. */
@Composable
private fun EntryText(label: String, glow: Float, k: Float) {
    Text(
        text = label.uppercase(),
        maxLines = 1,
        softWrap = false,
        style = TextStyle(
            fontFamily = CormorantGaramond,
            fontSize = textSize(17f, k),
            letterSpacing = 0.3.em,
            fontFeatureSettings = "lnum",   // « 22 » à la hauteur des capitales
            color = lerp(IvoryLight, GoldLight, glow),
            shadow = Shadow(GoldParticle.copy(alpha = 0.7f * glow), blurRadius = 24f)
        )
    )
}

/** Le petit filet d'or entre deux entrées. */
@Composable
private fun Filet(k: Float) {
    Box(
        Modifier
            .size(width = 30.dp * k, height = 1.dp)
            .background(Gold.copy(alpha = 0.7f))
    )
}

/**
 * Une zone qu'on touche : elle s'éclaire en or un court instant ([glow] de 0 à 1), puis ouvre la page.
 * Marges larges pour un toucher facile.
 */
@Composable
private fun Flash(onClick: () -> Unit, k: Float, content: @Composable (glow: Float) -> Unit) {
    val glow = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                scope.launch {
                    glow.animateTo(1f, tween(260))
                    onClick()
                    glow.snapTo(0f)
                }
            }
            .padding(horizontal = 24.dp, vertical = 8.dp * k)
    ) {
        content(glow.value)
    }
}

/** Pied de page : Journal · Réglages · À propos (et « Essai » dans la version de test). */
@Composable
private fun Footer(
    onJournal: () -> Unit,
    onSettings: () -> Unit,
    onAbout: () -> Unit,
    onRevelationTest: (() -> Unit)?,
    k: Float
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(bottom = 16.dp)
    ) {
        // Trois colonnes : une icône d'or fine au-dessus de chaque mot (24/11)
        Row(horizontalArrangement = Arrangement.SpaceEvenly, modifier = Modifier.fillMaxWidth()) {
            listOf(
                Triple(R.string.menu_journal, onJournal, FooterIcon.BOOK),
                Triple(R.string.menu_settings, onSettings, FooterIcon.GEAR),
                Triple(R.string.menu_about, onAbout, FooterIcon.INFO)
            ).forEach { (label, onClick, icon) ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clickable(onClick = onClick)
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Canvas(Modifier.size(22.dp)) { drawFooterIcon(icon) }
                    Text(
                        text = stringResource(label),
                        style = footerStyle(k).copy(color = Ivory),
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        }
        // Version de test seulement
        onRevelationTest?.let {
            Text(
                text = "Essai",
                style = TextStyle(fontFamily = CormorantGaramond, fontSize = 12.sp, color = FooterGrey),
                modifier = Modifier
                    .clickable(onClick = it)
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            )
        }
    }
}

@Composable
private fun footerStyle(k: Float) = TextStyle(
    fontFamily = CormorantGaramond,
    fontSize = textSize(10f, k),
    letterSpacing = 0.05.em,
    color = FooterGrey
)

// ——— La lettre du jour dans son anneau (24/11) ———

/** Or de la lettre, pris sur le modèle : remplissage chaud, liseré presque blanc, halo orangé. */
private val LetterFill = Brush.verticalGradient(listOf(Color(0xFFF8D888), Color(0xFFE8B865), Color(0xFFC98F3E)))
internal val LetterRim = Color(0xFFFFF3C4)
private val LetterGlow = Color(0xFFFFC45A)
private val DustGold = Color(0xFFF3D98B)
/** Or des petits textes du titre et de « LETTRE DU JOUR ». */
internal val TitleGold = Color(0xFFD9B866)

/** Une paillette dans la lettre : position dans le cadre de la lettre (0 à 1), taille (en diamètres), phase du scintillement. */
private class Glitter(val x: Float, val y: Float, val size: Float, val phase: Float, val star: Boolean)

private val GlitterColor = Color(0xFFFFFBE8)

/** 70 paillettes tirées dans le cadre de la lettre ; seules celles qui tombent dans son dessin se voient (≈ 30). */
private val GLITTER: List<Glitter> = run {
    val rnd = java.util.Random(11)
    List(70) { i ->
        Glitter(
            x = rnd.nextFloat(), y = rnd.nextFloat(),
            size = 0.003f + rnd.nextFloat() * 0.004f,
            phase = rnd.nextFloat(),
            star = i % 9 == 0
        )
    }
}

/** Un grain de poussière : angle, distance au centre (en rayons), taille (en rayons), opacité. */
private class Grain(val angle: Float, val dist: Float, val size: Float, val alpha: Float)

/** 900 grains tirés une fois pour toutes : serrés sur l'anneau, quelques-uns plus loin, d'autres semés dedans. */
private val DUST: List<Grain> = run {
    val rnd = java.util.Random(7)
    val sizes = floatArrayOf(1f, 1f, 1f, 2f, 2f, 3f)
    List(900) { i ->
        val dist = when {
            i < 650 -> 1f + rnd.nextGaussian().toFloat() * 0.0375f
            i < 800 -> 1f + rnd.nextGaussian().toFloat() * 0.125f
            else -> 0.3f + rnd.nextFloat() * 0.7f
        }
        Grain(
            angle = rnd.nextFloat() * 2f * PI.toFloat(),
            dist = dist,
            size = sizes[rnd.nextInt(sizes.size)] / 240f,
            alpha = 0.35f + rnd.nextFloat() * 0.65f
        )
    }
}

/**
 * La lettre du jour (ou une étoile si elle n'est pas tirée) dans un anneau de poussière d'or
 * avec deux étincelles (le filet à losange dessous, retiré le 24/11). [glow] : l'éclat du toucher.
 */
@Composable
private fun DailyMedallion(letter: String?, glow: Float, diameter: Dp) {
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    val style = TextStyle(
        fontFamily = FrankRuhlLibre,
        fontWeight = FontWeight.Bold,
        fontSize = with(density) { (diameter * 1.04f).toSp() }
    )
    val layout = remember(letter, style) { letter?.let { measurer.measure(it, style) } }
    // Les paillettes scintillent sur un cycle de 4 s
    val twinkle by rememberInfiniteTransition(label = "paillettes").animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(4000, easing = LinearEasing), RepeatMode.Restart),
        label = "paillettes"
    )
    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(diameter)) {
        // Dessinée sur le Canvas, pas dans un Text : la boîte d'un Text, plus petite que la lettre,
        // la décalait et coupait son halo en rectangle (24/11)
        Canvas(Modifier.fillMaxSize()) {
            drawDustRing(glow)
            if (layout != null) {
                // Centrée sur le dessin de la lettre (et non sur sa boîte de texte)
                val b = layout.getPathForRange(0, layout.layoutInput.text.length).getBounds()
                val at = Offset(center.x - b.center.x, center.y - b.center.y)
                val r = size.minDimension
                // 1. le halo : une lettre pleine dessous (une ombre sous un dégradé en prendrait les couleurs)
                drawText(layout, color = LetterGlow, topLeft = at, drawStyle = Fill,
                    shadow = Shadow(LetterGlow.copy(alpha = 0.7f + 0.3f * glow), blurRadius = r * 0.12f))
                // 2. l'or chaud
                drawText(layout, brush = LetterFill, topLeft = at, drawStyle = Fill)
                // 2 bis. les paillettes, gardées dans le dessin de la lettre
                val glyph = layout.getPathForRange(0, layout.layoutInput.text.length)
                glyph.translate(at)
                clipPath(glyph) {
                    GLITTER.forEach { g ->
                        val a = 0.5f + 0.5f * sin(2f * PI.toFloat() * (twinkle + g.phase))
                        val p = Offset(at.x + b.left + g.x * b.width, at.y + b.top + g.y * b.height)
                        drawCircle(GlitterColor.copy(alpha = a * a), radius = r * g.size, center = p)
                        if (g.star && a > 0.6f) drawSparkle(p, r * g.size * 4f * a, GlitterColor.copy(alpha = a), thin = 0.15f)
                    }
                }
                // 3. le liseré clair et lumineux
                drawText(layout, color = LetterRim, topLeft = at,
                    shadow = Shadow(LetterGlow, blurRadius = r * 0.05f),
                    drawStyle = Stroke(width = r * 0.024f, join = StrokeJoin.Round))
            }
        }
        if (letter == null) {
            Text(
                text = "✦",
                style = TextStyle(
                    fontSize = with(density) { (diameter * 0.3f).toSp() },
                    color = GoldLight,
                    shadow = Shadow(GoldParticle.copy(alpha = 0.45f + 0.5f * glow), blurRadius = 18f + 30f * glow)
                )
            )
        }
    }
}

private fun DrawScope.drawDustRing(glow: Float) {
    val r = size.minDimension / 2f
    val c = center
    // lueur douce au centre, et une bande de lumière le long de l'anneau
    drawCircle(
        Brush.radialGradient(listOf(Color(0xFFE0B050).copy(alpha = 0.20f + 0.15f * glow), Color.Transparent), c, r * 0.85f),
        radius = r * 0.85f, center = c
    )
    drawCircle(
        Brush.radialGradient(
            0.60f to Color.Transparent,
            0.833f to Color(0xFFC9A048).copy(alpha = 0.30f),
            1f to Color.Transparent,
            center = c, radius = r * 1.2f
        ),
        radius = r * 1.2f, center = c
    )
    // la poussière d'or, avec un léger halo par grain
    for (g in DUST) {
        val p = Offset(c.x + r * g.dist * cos(g.angle), c.y + r * g.dist * sin(g.angle))
        val rad = (g.size * r / 2f).coerceAtLeast(0.6f)
        drawCircle(DustGold.copy(alpha = g.alpha * 0.18f), radius = rad * 3f, center = p)
        drawCircle(DustGold.copy(alpha = g.alpha), radius = rad, center = p)
    }
    // deux étincelles, en haut à gauche et à droite
    for ((angle, half) in listOf(-2.35f to 26f / 240f, -0.35f to 16f / 240f)) {
        val p = Offset(c.x + r * cos(angle), c.y + r * sin(angle))
        val h = half * r
        drawCircle(
            Brush.radialGradient(listOf(Color(0xFFFFF0C0).copy(alpha = 0.6f), Color.Transparent), p, h * 0.8f),
            radius = h * 0.8f, center = p
        )
        drawSparkle(p, h, Color(0xFFFFF6D8), thin = 0.12f)
    }
}

/** Une étoile à quatre branches (✦) de demi-taille [half] ; [thin] : largeur des branches. */
internal fun DrawScope.drawSparkle(c: Offset, half: Float, color: Color, thin: Float = 0.3f) {
    val t = half * thin
    drawPath(Path().apply {
        moveTo(c.x, c.y - half); lineTo(c.x + t, c.y - t); lineTo(c.x + half, c.y); lineTo(c.x + t, c.y + t)
        lineTo(c.x, c.y + half); lineTo(c.x - t, c.y + t); lineTo(c.x - half, c.y); lineTo(c.x - t, c.y - t); close()
    }, color)
}

internal enum class FooterIcon { BOOK, GEAR, INFO }

/** Les icônes du pied de page, en traits d'or fins. */
internal fun DrawScope.drawFooterIcon(icon: FooterIcon) {   // aussi dans la bienvenue (07/12)
    val w = size.width; val h = size.height; val c = center
    val stroke = Stroke(1.2.dp.toPx(), join = StrokeJoin.Round)
    val color = Color(0xFFD4AF55)
    when (icon) {
        FooterIcon.BOOK -> {
            // Livre ouvert : deux pages, l'épaisseur des pages dessous et des lignes d'écriture (24/11)
            val top = h * 0.16f; val bottom = h * 0.72f; val dip = h * 0.06f; val edge = h * 0.10f
            val l = w * 0.04f; val r = w * 0.96f
            drawPath(Path().apply {
                moveTo(c.x, top + dip); lineTo(l, top); lineTo(l, bottom - dip); lineTo(c.x, bottom); close()
            }, color, style = stroke)
            drawPath(Path().apply {
                moveTo(c.x, top + dip); lineTo(r, top); lineTo(r, bottom - dip); lineTo(c.x, bottom); close()
            }, color, style = stroke)
            // la tranche des pages
            drawPath(Path().apply {
                moveTo(l, bottom - dip); lineTo(l, bottom - dip + edge); lineTo(c.x, bottom + edge)
                lineTo(r, bottom - dip + edge); lineTo(r, bottom - dip)
            }, color, style = stroke)
            // trois lignes d'écriture sur chaque page, qui suivent la pente de la page
            val thin = Stroke(width = stroke.width * 0.7f)
            for (i in 1..3) {
                val t = i / 4.5f
                val yOut = top + (bottom - dip - top) * t + h * 0.03f
                val yIn = top + dip + (bottom - top - dip) * t + h * 0.03f
                drawLine(color, Offset(l + w * 0.09f, yOut + (yIn - yOut) * 0.2f), Offset(c.x - w * 0.08f, yOut + (yIn - yOut) * 0.85f), thin.width)
                drawLine(color, Offset(r - w * 0.09f, yOut + (yIn - yOut) * 0.2f), Offset(c.x + w * 0.08f, yOut + (yIn - yOut) * 0.85f), thin.width)
            }
        }
        FooterIcon.GEAR -> {
            val outer = w * 0.46f; val inner = w * 0.35f; val teeth = 8
            drawPath(Path().apply {
                for (i in 0 until teeth * 4) {
                    val a = (i * 2 * PI / (teeth * 4)).toFloat()
                    val rr = if ((i / 2) % 2 == 0) outer else inner
                    val p = Offset(c.x + rr * cos(a), c.y + rr * sin(a))
                    if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
                }
                close()
            }, color, style = stroke)
            drawCircle(color, radius = w * 0.14f, center = c, style = stroke)
        }
        FooterIcon.INFO -> {
            drawCircle(color, radius = w * 0.46f, center = c, style = stroke)
            drawCircle(color, radius = w * 0.06f, center = Offset(c.x, c.y - h * 0.2f))
            drawLine(color, Offset(c.x, c.y - h * 0.04f), Offset(c.x, c.y + h * 0.27f), 1.8.dp.toPx())
        }
    }
}
