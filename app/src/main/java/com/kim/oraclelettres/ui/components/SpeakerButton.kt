package com.kim.oraclelettres.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.kim.oraclelettres.ui.theme.Gold

/** Un petit haut-parleur doré (barré quand la musique est coupée), dessiné sur Canvas (07/12, lettre du jour et pectoral). */
@Composable
fun SpeakerButton(muted: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(48.dp)
            .clickable(onClick = onClick)
    ) {
        Canvas(Modifier.size(24.dp)) {
            val w = size.width
            val h = size.height
            val stroke = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            // Le corps : un petit rectangle et son pavillon
            val body = Path().apply {
                moveTo(w * 0.10f, h * 0.38f)
                lineTo(w * 0.28f, h * 0.38f)
                lineTo(w * 0.50f, h * 0.18f)
                lineTo(w * 0.50f, h * 0.82f)
                lineTo(w * 0.28f, h * 0.62f)
                lineTo(w * 0.10f, h * 0.62f)
                close()
            }
            drawPath(body, Gold, style = stroke)
            if (muted) {
                drawLine(Gold, Offset(w * 0.64f, h * 0.36f), Offset(w * 0.92f, h * 0.64f), stroke.width, StrokeCap.Round)
                drawLine(Gold, Offset(w * 0.92f, h * 0.36f), Offset(w * 0.64f, h * 0.64f), stroke.width, StrokeCap.Round)
            } else {
                // Deux ondes
                drawArc(Gold, -45f, 90f, false, topLeft = Offset(w * 0.38f, h * 0.30f), size = Size(w * 0.28f, h * 0.40f), style = stroke)
                drawArc(Gold, -50f, 100f, false, topLeft = Offset(w * 0.36f, h * 0.14f), size = Size(w * 0.50f, h * 0.72f), style = stroke)
            }
        }
    }
}
