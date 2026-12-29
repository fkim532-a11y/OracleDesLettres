package com.kim.oraclelettres.ui.draw

import android.content.Context
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.VibrationEffect
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.kim.oraclelettres.R
import com.kim.oraclelettres.ui.components.Vibration
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt

/*
 * L'éclair qui traverse le ciel quand la grille d'Ahitophel s'ouvre (08/12/2026, essai HTML validé par François).
 * Deux éclairs tirés au hasard (images de François, fond rendu transparent par `outils/preparer_eclairs.py`) :
 *  - DESCENDS : `lightning_3`, découvert de haut en bas sans coupure (bord fondu sous la pointe), puis la frappe ;
 *    les images 1 et 2 (le même éclair à mi-course) ont été écartées : on voyait la coupure entre les images ;
 *  - STRIKES : `lightning_4`, qui frappe d'un coup.
 * À la frappe : le ciel blanchit un instant, l'éclair vacille deux fois puis s'efface ; les lettres s'allument
 * pendant qu'il s'efface (voir DrawScreen). Le tonnerre et la secousse accompagnent la frappe.
 */

enum class BoltKind(val strikeMs: Int) {
    DESCENDS(320),    // durée de la descente (0,45 s à l'essai, « un peu plus rapide »)
    STRIKES(120);

    /** Fin de l'animation, depuis le début. */
    val endMs get() = strikeMs + 1150
}

/** Le craquement est à 0,1 s dans `eclair_tonnerre.ogg` ; il part 0,2 s avant la frappe (essai du 08/12). */
fun thunderDelayMs(kind: BoltKind) = max(0, kind.strikeMs - 300)

/** Les lettres commencent à s'allumer quand l'éclair a presque fini de s'effacer (0,15 s après la frappe : « beaucoup trop rapide », 08/12). */
fun lettersDelayMs(kind: BoltKind) = kind.strikeMs + 900

/**
 * Joue un son une fois, muet en silencieux et en vibreur. Le lecteur est gardé dans [playing] jusqu'à la fin du son :
 * sans référence, Android pouvait le ramasser en pleine lecture et couper le son (vu le 08/12 au premier éclair,
 * quand le chargement des images d'éclair déclenche le ménage de la mémoire).
 */
private val playing = mutableSetOf<MediaPlayer>()

fun playOnce(context: Context, resId: Int) {
    val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    if (audio.ringerMode != AudioManager.RINGER_MODE_NORMAL) return
    val player = MediaPlayer.create(context.applicationContext, resId) ?: return
    playing += player
    player.setOnCompletionListener {
        playing -= it
        it.release()
    }
    player.start()
}

/**
 * Le craquement du tonnerre et son grondement (5 s) : `tonnerre.ogg` du démarrage, coupé à son pic
 * (`ffmpeg -ss 1.5 -t 5 -af "afade=t=in:d=0.03,afade=t=out:st=2.6:d=2.4,volume=6dB,alimiter=limit=0.94:attack=2:release=60"` ;
 * +6 dB et 1,8 s de plus le 08/12). Muet en silencieux et en vibreur, comme le tintement.
 */
fun playThunder(context: Context) = playOnce(context, R.raw.eclair_tonnerre)

/** La secousse brève de la frappe (toujours, comme celle du toucher dans le noir). */
fun strikePulse(context: Context) = Vibration.play(context, VibrationEffect.createOneShot(70, 220))

private fun ramp(t: Float, a: Float, b: Float) = ((t - a) / (b - a)).coerceIn(0f, 1f)
private fun easeOut(x: Float) = 1f - (1f - x).pow(3)

/** Éclat de l'éclair après la frappe (u = ms depuis la frappe) : deux vacillements, puis il s'efface. */
private fun flicker(u: Float): Float {
    val keys = floatArrayOf(0f, 1f, 70f, 0.3f, 120f, 1f, 200f, 0.45f, 250f, 0.95f, 330f, 0.8f)
    if (u <= 0f) return 0f
    var i = 2
    while (i < keys.size) {
        if (u < keys[i]) {
            val a = keys[i - 2]; val va = keys[i - 1]; val b = keys[i]; val vb = keys[i + 1]
            return va + (vb - va) * (u - a) / (b - a)
        }
        i += 2
    }
    return 0.8f * (1f - easeOut(ramp(u, 330f, 1100f)))
}

/**
 * Dessine l'éclair au temps [timeMs] depuis son début. L'image (9:16) remplit la hauteur de l'écran,
 * centrée, les côtés coupés si l'écran est plus étroit.
 */
@Composable
fun GridLightning(kind: BoltKind, timeMs: () -> Float, modifier: Modifier = Modifier) {
    val image: ImageBitmap = ImageBitmap.imageResource(
        if (kind == BoltKind.DESCENDS) R.drawable.lightning_3 else R.drawable.lightning_4
    )
    // Couche à part : le masque de la descente (DstIn) ne doit effacer que l'éclair, pas le ciel
    Canvas(modifier.graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }) {
        val t = timeMs()
        val strike = kind.strikeMs.toFloat()
        val u = t - strike

        // Le ciel blanchit à la frappe, puis un second éclat plus faible
        val flash = if (u < 0f) 0f
        else 0.30f * (1f - ramp(u, 0f, 110f)) + if (u > 120f && u < 200f) 0.12f * (1f - ramp(u, 120f, 200f)) else 0f
        if (flash > 0f) drawRect(
            Brush.radialGradient(
                listOf(Color(0xFFDFE6FF), Color(0xFF9FB0FF), Color(0xFF5060C0)),
                center = Offset(size.width / 2, size.height * 0.2f),
                radius = size.height * 0.9f
            ),
            alpha = flash
        )

        val alpha = when {
            u >= 0f -> flicker(u)
            kind == BoltKind.DESCENDS -> 0.9f
            else -> 0.6f * ramp(t, strike - 60f, strike)
        }
        if (alpha <= 0f) return@Canvas

        val scale = max(size.width / image.width, size.height / image.height)
        val w = (image.width * scale).roundToInt()
        val h = (image.height * scale).roundToInt()
        drawImage(
            image,
            dstOffset = IntOffset(((size.width - w) / 2).roundToInt(), ((size.height - h) / 2).roundToInt()),
            dstSize = IntSize(w, h),
            alpha = alpha
        )

        // La descente : seule la partie au-dessus de la pointe est visible, avec un bord fondu de 9 % de la hauteur
        val tip = ramp(t, 0f, strike).pow(1.5f) * 1.12f          // accélère en descendant
        val edge = (tip - 0.09f).coerceAtLeast(0f)
        if (kind == BoltKind.DESCENDS && u < 0f && edge < 1f) {
            // le dégradé va de la pointe moins 9 % (opaque) à la pointe (transparent), en coordonnées réelles
            drawRect(
                Brush.verticalGradient(
                    listOf(Color.Black, Color.Transparent),
                    startY = edge * size.height, endY = tip * size.height
                ),
                blendMode = BlendMode.DstIn
            )
        }
    }
}
