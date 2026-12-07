package com.kim.oraclelettres.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.kim.oraclelettres.R
import com.kim.oraclelettres.ui.home.drawSparkle
import com.kim.oraclelettres.ui.theme.NightCenter
import com.kim.oraclelettres.ui.theme.NightEdge
import com.kim.oraclelettres.ui.theme.NightMiddle
import kotlin.math.PI
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

private const val STAR_COUNT = 170

/** Les premières étoiles de la liste brillent par moments en petite étoile à quatre branches (24/11). */
private const val BRIGHT_COUNT = 14

/** Opacité de la nébuleuse sur le ciel (planche du 18/11 : 55 % trop lumineux). */
private const val NEBULA_ALPHA = 0.40f

/** Halo des étoiles qui brillent : blanc à peine doré. */
private val StarGlow = Color(0xFFFFF1D0)

// Une étoile : position (0..1), rayon (dp), phase et vitesse du scintillement
private class Star(val x: Float, val y: Float, val radius: Float, val phase: Float, val speed: Float)

/**
 * Ciel de nuit presque noir, avec des étoiles qui scintillent doucement
 * (reprend la maquette validée essai_tirage_aleph.html).
 */
@Composable
fun StarryBackground(
    modifier: Modifier = Modifier,
    starsAlpha: () -> Float = { 1f },   // pour faire apparaître les étoiles (démarrage)
    content: @Composable BoxScope.() -> Unit = {}
) {
    val nebula = ImageBitmap.imageResource(R.drawable.nebula)
    val stars = remember {
        List(STAR_COUNT) {
            Star(
                x = Random.nextFloat(),
                y = Random.nextFloat(),
                radius = if (it < BRIGHT_COUNT) Random.nextFloat() * 0.6f + 1.2f else Random.nextFloat() * 1.2f + 0.25f,
                phase = Random.nextFloat() * 2f * PI.toFloat(),
                speed = if (it < BRIGHT_COUNT) Random.nextFloat() * 0.5f + 0.35f else Random.nextFloat() * 1.4f + 0.4f
            )
        }
    }

    // Temps écoulé en secondes, mis à jour à chaque image
    val time by produceState(0f) {
        val start = withFrameNanos { it }
        while (true) {
            withFrameNanos { now -> value = (now - start) / 1_000_000_000f }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Dégradé radial, centré un peu au-dessus du milieu
            val center = Offset(size.width * 0.5f, size.height * 0.35f)
            val radius = hypot(max(center.x, size.width - center.x), max(center.y, size.height - center.y))
            drawRect(
                brush = Brush.radialGradient(
                    0f to NightCenter,
                    0.5f to NightMiddle,
                    1f to NightEdge,
                    center = center,
                    radius = radius
                )
            )

            // La nébuleuse « voile » (image fabriquée par outils/preparer_nebuleuse.py), recadrée pour couvrir l'écran
            val scale = max(size.width / nebula.width, size.height / nebula.height)
            val w = (nebula.width * scale).roundToInt()
            val h = (nebula.height * scale).roundToInt()
            drawImage(
                image = nebula,
                dstOffset = IntOffset((size.width.roundToInt() - w) / 2, (size.height.roundToInt() - h) / 2),
                dstSize = IntSize(w, h),
                alpha = NEBULA_ALPHA
            )

            // Étoiles qui scintillent
            val shown = starsAlpha().coerceIn(0f, 1f)
            // (24/11 : plus de contraste, on les voyait à peine scintiller)
            if (shown > 0f) stars.forEachIndexed { i, star ->
                var c = Offset(star.x * size.width, star.y * size.height)
                val angle = time * star.speed + star.phase
                val wave = sin(angle)
                if (i < BRIGHT_COUNT) {
                    // À chaque éclat, une nouvelle place tirée au hasard : on change de place au creux
                    // de la sinusoïde, quand l'étoile est éteinte, pour ne pas la voir sauter
                    val cycle = floor((angle + PI.toFloat() / 2f) / (2f * PI.toFloat())).toInt()
                    val place = Random(i * 100_003 + cycle)
                    c = Offset(place.nextFloat() * size.width, place.nextFloat() * size.height)
                    // Un éclat bref de temps en temps : pointe de la sinusoïde, élevée à la puissance 6
                    val flash = ((wave + 1f) / 2f).pow(6)
                    val r = star.radius.dp.toPx()
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(StarGlow.copy(alpha = shown * 0.45f * flash), Color.Transparent),
                            center = c, radius = r * 7f
                        ),
                        radius = r * 7f, center = c
                    )
                    drawCircle(Color.White.copy(alpha = shown * (0.35f + 0.65f * flash)), radius = r * 0.8f, center = c)
                    if (flash > 0.05f) drawSparkle(c, r * (2f + 4f * flash), Color.White.copy(alpha = shown * flash), thin = 0.14f)
                } else {
                    val alpha = shown * max(0.06f, 0.4f + 0.55f * wave)
                    drawCircle(color = Color.White.copy(alpha = alpha), radius = star.radius.dp.toPx(), center = c)
                }
            }
        }
        content()
    }
}
