package com.kim.oraclelettres.ui.components

import android.graphics.Paint
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.kim.oraclelettres.data.model.Sefira
import com.kim.oraclelettres.data.model.TreeData
import com.kim.oraclelettres.ui.theme.FrankRuhlLibre
import com.kim.oraclelettres.ui.theme.IvoryLight

// Couleurs de l'arbre à canaux (maquette demarrage_menu_E.html)
// Or chaud, plus lumineux (24/11, rendu « C » : l'ancien or paraissait fade à côté de la lettre du jour)
private val SphereRim = Color(0xFFF6CF7A)
private val SphereTop = Color(0xFF1C1F4A)
private val SphereBottom = Color(0xFF0B0C24)
private val ChannelGold = Color(0xFFE8B860)
private val GlowGold = Color(0xFFE0A040)
private val HaloGold = Color(0xFFF8D088)
private val LetterGold = Color(0xFFF8D888)
private val BoltWhite = Color(0xFFFFF1C4)
private val SeedWhite = Color(0xFFFFF6DA)

/**
 * Ce que l'on voit de l'arbre à un instant donné (valeurs de 0 à 1, sauf [bolt]).
 * L'animation de démarrage, et plus tard Mon ciel, fabriquent ces valeurs.
 */
class TreeLook(
    val pathProgress: (letterId: Int) -> Float,   // tracé du canal
    val letterAlpha: (letterId: Int) -> Float,    // lettre au milieu du canal
    val sphereBorn: (sefiraId: Int) -> Float,     // sphère allumée
    val bolt: Float = 0f,                         // avancement de l'éclair, de 0 à 9 segments
    val boltAlpha: Float = 0f,
    val keterSeed: Float = 0f,                    // le point de lumière qui naît à Keter
    val pulse: Float = 0f,                        // rayonnement de tout l'arbre : plus clair et plus large
    val breath: Float = 0f,                       // respiration : plus clair seulement, sans grandir (18/11)
    // Mon ciel : éclat de chaque chemin et de chaque sphère (0 = éteint, pâle ; 1 = comme au démarrage ;
    // au-delà, plus vif). Le démarrage garde 1 partout.
    val pathGlow: (letterId: Int) -> Float = { 1f },
    val sphereGlow: (sefiraId: Int) -> Float = { 1f },
    // Mon ciel : lumière dorée qui remplit l'intérieur du canal (0 = vide, 1 = plein)
    val pathFill: (letterId: Int) -> Float = { 0f }
)

/** Textes mesurés une seule fois : noms hébreux des sphères et lettres des chemins. */
class TreeTexts(
    val sphereNames: Map<Int, TextLayoutResult>,
    val letters: Map<Int, TextLayoutResult>
)

/**
 * Place du médaillon le long de son chemin (0 = sphère de départ, 1 = arrivée ; 0,5 par défaut).
 * Resh (Tiferet → Yessod) croise Mem (Hod – Netsah) en son milieu : on le remonte sous Tiferet.
 */
private val LETTER_AT = mapOf(20 to 0.31f)

/** Taille de l'arbre dans son cadre : rayon des sphères, largeur des canaux, taille des lettres. */
fun sphereRadius(frame: Rect) = 0.072f * frame.width
private fun channelWidth(frame: Rect) = 0.026f * frame.width
fun letterSize(frame: Rect) = 0.026f * frame.height

/** Centre d'une sphère dans le cadre. Malkhout un peu plus bas, pour laisser la place à Tav. */
fun sefiraCenter(s: Sefira, frame: Rect) = Offset(
    frame.left + (0.12f + s.x * 0.76f) * frame.width,
    frame.top + (0.07f + (s.y + if (s.id == 10) 0.035f else 0f) * 0.70f) * frame.height
)

@Composable
fun rememberTreeTexts(tree: TreeData, frame: Rect): TreeTexts {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    return remember(tree, frame.width, frame.height) {
        fun measure(text: String, sizePx: Float) = measurer.measure(
            text,
            TextStyle(
                fontFamily = FrankRuhlLibre,
                fontWeight = FontWeight.Bold,
                fontSize = with(density) { sizePx.toSp() }
            )
        )
        val r = sphereRadius(frame)
        TreeTexts(
            // Nom hébreu ajusté pour tenir dans le cercle (au plus 1,5 rayon de large)
            sphereNames = tree.sefirot.associate { s ->
                val first = measure(s.hebrew, r * 0.5f)
                val w = first.size.width.toFloat()
                s.id to if (w > r * 1.5f) measure(s.hebrew, r * 0.5f * r * 1.5f / w) else first
            },
            letters = tree.paths.associate { it.letter to measure(it.char, letterSize(frame)) }
        )
    }
}

private fun smooth(v: Float): Float {
    val c = v.coerceIn(0f, 1f)
    return c * c * (3 - 2 * c)
}

// Pinceau Android pour les traits lumineux (le halo vient de setShadowLayer)
private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    style = Paint.Style.STROKE
    strokeCap = Paint.Cap.ROUND
    strokeJoin = Paint.Join.ROUND
}

private fun DrawScope.glowStroke(
    path: android.graphics.Path, color: Color, alpha: Float, width: Float, glow: Color, blur: Float
) {
    val a = alpha.coerceIn(0f, 1f)
    glowPaint.color = color.copy(alpha = a).toArgb()
    glowPaint.strokeWidth = width
    if (blur > 0f) glowPaint.setShadowLayer(blur, 0f, 0f, glow.copy(alpha = a).toArgb())
    else glowPaint.clearShadowLayer()
    drawContext.canvas.nativeCanvas.drawPath(path, glowPaint)
}

/** Dessine l'Arbre de Vie « à canaux » dans [frame], selon [look]. */
fun DrawScope.drawTreeOfLife(tree: TreeData, frame: Rect, look: TreeLook, texts: TreeTexts) {
    val rc = sphereRadius(frame)
    val cw = channelWidth(frame)
    val pulse = look.pulse
    val breath = look.breath
    val centers = tree.sefirot.associate { it.id to sefiraCenter(it, frame) }

    // 1. Les canaux : deux traits dorés parallèles et un intérieur translucide, du bord des cercles
    tree.paths.forEach { p ->
        val progress = look.pathProgress(p.letter)
        if (progress <= 0f) return@forEach
        val a = centers.getValue(p.from)
        val b = centers.getValue(p.to)
        val d = b - a
        val length = d.getDistance()
        val u = d / length
        val n = Offset(-u.y, u.x) * (cw / 2)
        val start = a + u * (rc * 0.92f)
        val end = start + u * ((length - 2 * rc * 0.92f) * progress)
        val g = look.pathGlow(p.letter)
        val lit = g.coerceAtMost(1f)
        val extra = (g - 1f).coerceIn(0f, 1f)   // au-delà de 1 : le chemin brille plus que les autres

        drawPath(
            Path().apply {
                moveTo(start.x + n.x, start.y + n.y); lineTo(end.x + n.x, end.y + n.y)
                lineTo(end.x - n.x, end.y - n.y); lineTo(start.x - n.x, start.y - n.y); close()
            },
            color = GlowGold.copy(alpha = ((0.10f + 0.12f * (pulse + breath)) * (0.3f + 0.7f * lit) + 0.30f * extra).coerceAtMost(1f))
        )
        // Le tube s'illumine de l'intérieur (Mon ciel)
        val fill = look.pathFill(p.letter).coerceIn(0f, 1f)
        if (fill > 0f) {
            val core = android.graphics.Path().apply { moveTo(start.x, start.y); lineTo(end.x, end.y) }
            glowStroke(core, HaloGold, 0.35f + 0.55f * fill, cw * 0.8f, GlowGold, (6 + 10 * fill).dp.toPx())
        }
        val edges = android.graphics.Path().apply {
            moveTo(start.x + n.x, start.y + n.y); lineTo(end.x + n.x, end.y + n.y)
            moveTo(start.x - n.x, start.y - n.y); lineTo(end.x - n.x, end.y - n.y)
        }
        glowStroke(
            edges,
            lerp(ChannelGold, BoltWhite, 0.55f * extra),
            (0.75f + 0.25f * (pulse + breath)) * (0.32f + 0.68f * lit) + 0.25f * extra,
            1.8.dp.toPx() * (1f + 0.5f * extra),
            HaloGold,
            (6 + 12 * pulse + 14 * extra).dp.toPx() * lit
        )
    }

    // 2. L'éclair : Keter → Hokhmah → Binah → … → Malkhout
    if (look.boltAlpha > 0f && look.bolt > 0f) {
        val first = centers.getValue(1)
        val bolt = android.graphics.Path().apply { moveTo(first.x, first.y) }
        for (i in 1 until 10) {
            val seg = look.bolt - (i - 1)
            if (seg <= 0f) break
            val a = centers.getValue(i)
            val b = centers.getValue(i + 1)
            val q = seg.coerceAtMost(1f)
            bolt.lineTo(a.x + (b.x - a.x) * q, a.y + (b.y - a.y) * q)
        }
        glowStroke(bolt, BoltWhite, look.boltAlpha, 2.2.dp.toPx(), HaloGold, 14.dp.toPx())
    }

    // 3. Les sphères : halo, fond bleu nuit, contour doré, nom hébreu
    tree.sefirot.forEach { s ->
        val born = look.sphereBorn(s.id)
        if (born <= 0f) return@forEach
        val c = centers.getValue(s.id)
        val r = rc * (0.55f + 0.45f * born)
        val sg = look.sphereGlow(s.id)
        val slit = sg.coerceAtMost(1f)

        // Halo : il s'élargit et s'éclaire quand l'arbre rayonne ; il s'éclaire seulement quand il respire
        val haloAlpha = (0.45f * born * (1 + 0.9f * (pulse + breath)) * (0.12f + 0.88f * slit)).coerceAtMost(1f)
        val haloRadius = r * (1.9f + 0.5f * pulse)
        drawCircle(
            brush = Brush.radialGradient(
                0f to HaloGold.copy(alpha = haloAlpha),
                (0.6f / (1.9f + 0.5f * pulse)) to HaloGold.copy(alpha = haloAlpha),
                1f to HaloGold.copy(alpha = 0f),
                center = c, radius = haloRadius
            ),
            radius = haloRadius, center = c
        )
        drawCircle(
            brush = Brush.radialGradient(
                listOf(SphereTop, SphereBottom),
                center = Offset(c.x, c.y - r * 0.3f), radius = r
            ),
            radius = r, center = c, alpha = born
        )
        val rim = android.graphics.Path().apply { addCircle(c.x, c.y, r, android.graphics.Path.Direction.CW) }
        glowStroke(rim, SphereRim, born * (0.4f + 0.6f * slit), 2.2.dp.toPx(), GlowGold, 9.dp.toPx() * slit)
        drawCircle(SphereRim, radius = r * 0.86f, center = c, alpha = born * 0.6f * (0.4f + 0.6f * slit), style = Stroke(0.8.dp.toPx()))

        val textAlpha = smooth((born - 0.5f) / 0.5f) * (0.45f + 0.55f * slit)
        if (textAlpha > 0f) {
            val layout = texts.sphereNames.getValue(s.id)
            scale(r / rc, pivot = c) {
                drawText(
                    layout,
                    color = IvoryLight,   // noms en ivoire (24/11), les lettres des chemins restent en or
                    topLeft = Offset(
                        c.x - layout.size.width / 2f,
                        c.y + rc * 0.04f - layout.size.height / 2f
                    ),
                    alpha = textAlpha,
                    shadow = null   // sans halo : les noms restent nets (17/11)
                )
            }
        }
        if (s.id == 1 && look.keterSeed > 0f) {
            drawCircle(SeedWhite, radius = r * 0.25f, center = c, alpha = look.keterSeed.coerceIn(0f, 1f))
        }
    }

    // 4. Les lettres, au milieu des canaux, par-dessus les cercles
    val fs = letterSize(frame)
    tree.paths.forEach { p ->
        val la = look.letterAlpha(p.letter)
        if (la <= 0f) return@forEach
        val g = look.pathGlow(p.letter)
        val lit = g.coerceAtMost(1f)
        val a = centers.getValue(p.from)
        val mid = a + (centers.getValue(p.to) - a) * (LETTER_AT[p.letter] ?: 0.5f)
        val k = 0.7f + 0.3f * la
        val radius = fs * k * 0.66f
        drawCircle(SphereBottom, radius = radius, center = mid)
        drawCircle(ChannelGold, radius = radius, center = mid, alpha = la * (0.4f + 0.6f * lit), style = Stroke(1.2.dp.toPx()))
        val layout = texts.letters.getValue(p.letter)
        scale(k, pivot = mid) {
            drawText(
                layout,
                color = LetterGold,
                topLeft = Offset(
                    mid.x - layout.size.width / 2f,
                    mid.y + fs * 0.05f - layout.size.height / 2f
                ),
                alpha = (la * (0.88f + 0.12f * (pulse + breath)) * (0.4f + 0.6f * lit)).coerceIn(0f, 1f),
                shadow = Shadow(HaloGold, blurRadius = (3 + 9 * pulse).dp.toPx() * g)
            )
        }
    }
}

/**
 * Un point sur l'axe d'un chemin, entre les bords des deux sphères ([f] de 0 à 1) :
 * sert aux petites étoiles des chemins très méditées de Mon ciel.
 */
fun pathPoint(tree: TreeData, frame: Rect, letterId: Int, f: Float): Offset {
    val p = tree.paths.first { it.letter == letterId }
    val a = sefiraCenter(tree.sefirot.first { it.id == p.from }, frame)
    val b = sefiraCenter(tree.sefirot.first { it.id == p.to }, frame)
    val d = b - a
    val u = d / d.getDistance()
    val edge = sphereRadius(frame) * 0.92f
    val start = a + u * edge
    return start + u * ((d.getDistance() - 2 * edge) * f)
}

/** Centre du médaillon d'une lettre sur son chemin (le même qu'au dessin). */
fun letterCenter(tree: TreeData, frame: Rect, letterId: Int): Offset {
    val p = tree.paths.first { it.letter == letterId }
    val a = sefiraCenter(tree.sefirot.first { it.id == p.from }, frame)
    val b = sefiraCenter(tree.sefirot.first { it.id == p.to }, frame)
    return a + (b - a) * (LETTER_AT[letterId] ?: 0.5f)
}

/** L'animation de démarrage, temps par temps (en secondes), comme la maquette. */
object StartupTimeline {
    private const val STEP = 0.24f      // un nouveau chemin toutes les 0,24 s
    private const val FLASH = 0.5f       // force du rayonnement quand l'arbre est fini (1 = halos 1,25 fois plus grands, presque 2 fois plus clairs) ; 0,5 choisi le 18/11
    private const val PATHS_START = 4.6f
    private const val LETTER_FADE = 0.7f
    const val END = PATHS_START + 21 * STEP + 0.55f + LETTER_FADE   // ≈ 10,9 s : dernier chemin tracé
    const val SKIP_TO = END + 0.4f      // « PASSER » : le titre apparaît, puis l'invitation
    const val FINAL = END + 4.0f        // état final : arbre, titre et invitation déjà là

    fun starsAlpha(t: Float) = smooth(t / 1.2f)

    /** Respiration lente de l'arbre une fois dessiné, de 0 à 1 (≈ 6 s par cycle). */
    fun breath(t: Float) = if (t > END + 1.9f) {
        (1 + kotlin.math.sin((t - END - 1.9f) * 1.05f - Math.PI.toFloat() / 2)) / 2
    } else 0f
    fun titleAlpha(t: Float) = smooth((t - END - 0.5f) / 1.8f)
    fun hintAlpha(t: Float) = smooth((t - END - 2.6f) / 1.2f)
    fun skipAlpha(t: Float) = 1f - smooth((t - END - 2.6f) / 0.6f)

    /**
     * [breathDepth] : force de la respiration de l'arbre une fois dessiné
     * (bien visible quand l'arbre est en grand, discrète quand il est réduit au-dessus du menu).
     */
    fun look(t: Float, breathDepth: Float = 0.18f): TreeLook {
        val boltSegments = ((t - 2.4f) / 2.2f).coerceIn(0f, 1f) * 9
        // L'arbre rayonne un instant, puis respire doucement
        val flash = FLASH * smooth((t - END - 0.2f) / 0.6f) * (1 - smooth((t - END - 0.9f) / 1.0f))
        val breath = breathDepth * breath(t)
        return TreeLook(
            pathProgress = { l -> smooth((t - (PATHS_START + (l - 1) * STEP)) / 0.55f) },
            letterAlpha = { l -> smooth((t - (PATHS_START + (l - 1) * STEP) - 0.3f) / LETTER_FADE) },
            sphereBorn = { id ->
                if (id == 1) smooth((t - 1.2f) / 1.0f) else smooth((boltSegments - (id - 2)) / 0.6f)
            },
            bolt = boltSegments,
            boltAlpha = if (t > 2.4f) 1f - smooth((t - 5.2f) / 1.5f) else 0f,
            keterSeed = if (t < 2.6f) smooth((t - 1.2f) / 1.0f) * (1 - smooth((t - 2.0f) / 0.6f)) else 0f,
            pulse = flash,
            breath = breath
        )
    }
}
