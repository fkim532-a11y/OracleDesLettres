package com.kim.oraclelettres.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.kim.oraclelettres.R
import com.kim.oraclelettres.data.model.TreeData
import com.kim.oraclelettres.ui.theme.CormorantGaramond
import com.kim.oraclelettres.ui.theme.Gold
import com.kim.oraclelettres.ui.theme.Ivory

/** L'en-tête d'une page, comme celui de la galerie : la flèche de retour, le titre centré en capitales. */
@Composable
fun PageHeader(title: String, onBack: () -> Unit, modifier: Modifier = Modifier) {
    // Titre en dp fixe, comme la galerie : il tient sur une ligne même avec un grand texte
    val titleSize = with(LocalDensity.current) { 18.dp.toSp() }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        val backLabel = stringResource(R.string.back)
        Text(
            text = "←",
            style = TextStyle(fontSize = 26.sp, color = Ivory),
            modifier = Modifier
                .align(Alignment.CenterStart)
                .semantics { contentDescription = backLabel }
                .clickable(onClick = onBack)
                .padding(8.dp)
        )
        Text(
            text = title.uppercase(),
            maxLines = 1,
            style = TextStyle(
                fontFamily = CormorantGaramond,
                fontSize = titleSize,
                letterSpacing = 0.16.em,
                color = Ivory
            )
        )
    }
}

/**
 * L'Arbre de Vie en filigrane (liste des thèmes, Mes lettres) : seulement les traits, en or pâle,
 * sans noms ni lettres. Placé comme l'arbre du démarrage, un peu plus bas (sous l'en-tête).
 * Chaque chemin s'interrompt quand il passe dans une sphère (Lamed, Noun, Resh près de Tiferet).
 */
@Composable
fun FaintTree(tree: TreeData, modifier: Modifier = Modifier) {
    val color = Gold.copy(alpha = FAINT_TREE_ALPHA)
    Canvas(modifier) {
        val stroke = 1.2.dp.toPx()
        val r = size.width * 0.072f
        val centers = tree.sefirot.associate { s ->
            val y = s.y + if (s.id == MALKHUT_ID) 0.035f else 0f
            s.id to Offset((0.12f + 0.76f * s.x) * size.width, (0.14f + 0.64f * y) * size.height)
        }
        tree.paths.forEach { p ->
            val a = centers[p.from] ?: return@forEach
            val b = centers[p.to] ?: return@forEach
            val length = (b - a).getDistance()
            val dir = (b - a) / length
            // Les morceaux du chemin cachés par une sphère, en distance depuis a
            val hidden = centers.values.mapNotNull { c ->
                val along = (c - a).x * dir.x + (c - a).y * dir.y
                val off2 = (c - a).getDistanceSquared() - along * along
                if (off2 >= r * r) null else {
                    val half = kotlin.math.sqrt(r * r - off2)
                    (along - half) to (along + half)
                }
            }.sortedBy { it.first }
            var from = 0f
            for ((start, end) in hidden + (length to length)) {
                if (start > from) drawLine(color, a + dir * from, a + dir * minOf(start, length), stroke)
                from = maxOf(from, end)
                if (from >= length) break
            }
        }
        centers.values.forEach { drawCircle(color, r, it, style = Stroke(stroke)) }
    }
}

private const val FAINT_TREE_ALPHA = 0.32f   // lumière de l'arbre en filigrane (0,22 trop pâle, 0,42 se mêle au texte)
private const val MALKHUT_ID = 10   // un peu plus bas, comme dans l'arbre du démarrage
