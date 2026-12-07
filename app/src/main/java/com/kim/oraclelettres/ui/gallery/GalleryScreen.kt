package com.kim.oraclelettres.ui.gallery

import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kim.oraclelettres.R
import com.kim.oraclelettres.data.model.Letter
import com.kim.oraclelettres.data.model.LetterGroup
import com.kim.oraclelettres.ui.components.StarryBackground
import com.kim.oraclelettres.ui.theme.AccentDouble
import com.kim.oraclelettres.ui.theme.AccentMother
import com.kim.oraclelettres.ui.theme.AccentSimple
import com.kim.oraclelettres.ui.theme.CormorantGaramond
import com.kim.oraclelettres.ui.theme.FrankRuhlLibre
import com.kim.oraclelettres.ui.theme.Gold
import com.kim.oraclelettres.ui.theme.GoldBrush
import com.kim.oraclelettres.ui.theme.Ivory
import com.kim.oraclelettres.ui.theme.NightCenter
import com.kim.oraclelettres.ui.theme.NightEdge

/** Couleur d'un groupe : anneau de la galerie, halo de la lettre dans les lectures, libellé du groupe. */
fun LetterGroup.accent() = when (this) {
    LetterGroup.MOTHER -> AccentMother
    LetterGroup.DOUBLE -> AccentDouble
    LetterGroup.SIMPLE -> AccentSimple
}

/** Opacité du halo de couleur autour d'une lettre dorée (le seul chiffre à changer s'il est trop fort ou trop faible). */
const val GROUP_HALO_ALPHA = 0.75f

/** Le halo de la couleur du groupe autour d'une lettre dorée ; [blur] grandit avec la lettre. */
@Composable
fun LetterGroup.halo(blur: Dp) = Shadow(
    color = accent().copy(alpha = GROUP_HALO_ALPHA),
    blurRadius = with(LocalDensity.current) { blur.toPx() }
)

/**
 * Une lettre en or ([style] avec le dégradé GoldBrush) entourée du halo de son groupe.
 * Sur Android, l'ombre d'un texte en dégradé prend les couleurs du dégradé (le halo restait doré) :
 * on dessine donc dessous la même lettre, pleine, dans la couleur du groupe, avec le halo ; l'or la recouvre.
 */
@Composable
fun HaloLetter(text: String, style: TextStyle, group: LetterGroup, blur: Dp, modifier: Modifier = Modifier) {
    Box(modifier, contentAlignment = Alignment.Center) {
        Text(text = text, style = style.copy(brush = SolidColor(group.accent()), shadow = group.halo(blur)))   // merge() garderait le dégradé
        Text(text = text, style = style)
    }
}

@Composable
fun GalleryScreen(
    onBack: () -> Unit,
    onLetterClick: (Int) -> Unit,
    viewModel: GalleryViewModel = viewModel()
) {
    val letters by viewModel.letters.collectAsStateWithLifecycle()
    val filter by viewModel.filter.collectAsStateWithLifecycle()

    // Titre en dp fixe : il tient sur une ligne même avec un grand texte sur le téléphone
    val titleSize = with(LocalDensity.current) { 18.dp.toSp() }

    StarryBackground {
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    // La flèche de retour à gauche, le titre centré sur toute la largeur
                    Box(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 8.dp), contentAlignment = Alignment.Center) {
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
                            text = stringResource(R.string.gallery_title).uppercase(),
                            maxLines = 1,
                            style = TextStyle(
                                fontFamily = CormorantGaramond,
                                fontSize = titleSize,
                                letterSpacing = 0.16.em,   // 0,2 em avant la flèche : le titre la touchait
                                color = Ivory,
                                textAlign = TextAlign.Center
                            )
                        )
                    }
                    GroupFilter(selected = filter, onSelect = viewModel::setFilter)
                    Spacer(Modifier.height(8.dp))
                }
            }
            items(letters, key = { it.id }) { letter ->
                LetterMedallion(letter = letter, onClick = { onLetterClick(letter.id) })
            }
            item(span = { GridItemSpan(maxLineSpan) }) {
                Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
            }
        }
    }
}

@Composable
private fun GroupFilter(selected: LetterGroup?, onSelect: (LetterGroup?) -> Unit) {
    val options = listOf(
        null to stringResource(R.string.filter_all),
        LetterGroup.MOTHER to stringResource(R.string.filter_mother),
        LetterGroup.DOUBLE to stringResource(R.string.filter_double),
        LetterGroup.SIMPLE to stringResource(R.string.filter_simple)
    )
    // Marges serrées : avec les points de couleur, « Simples » passait à la ligne (texte à 145 % ;
    // encore le 20/11 : marges 9 → 7 dp, écarts 6 → 4 dp, et jamais de coupure dans un mot)
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        options.forEach { (group, label) ->
            val isSelected = group == selected
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(if (isSelected) Gold else NightCenter.copy(alpha = 0.7f))
                    .border(1.dp, Gold.copy(alpha = 0.4f), RoundedCornerShape(50))
                    .clickable { onSelect(group) }
                    .padding(horizontal = 7.dp, vertical = 5.dp)
            ) {
                // Un point de la couleur du groupe devant « Mères », « Doubles », « Simples »
                group?.let {
                    Box(
                        Modifier
                            .padding(end = 4.dp)
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(it.accent())
                    )
                }
                Text(
                text = label,
                maxLines = 1,
                softWrap = false,
                style = TextStyle(
                    fontFamily = CormorantGaramond,
                    fontWeight = FontWeight.Medium,
                    fontSize = 15.sp,
                    color = if (isSelected) NightEdge else Ivory
                )
                )
            }
        }
    }
}

@Composable
private fun LetterMedallion(letter: Letter, onClick: () -> Unit) {
    // Taille de la lettre fixée en dp : elle ne grossit pas avec la taille de texte du téléphone
    val letterSize = with(LocalDensity.current) { 62.dp.toSp() }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(CircleShape)
                .background(NightCenter.copy(alpha = 0.75f))
                // Une lueur de la couleur du groupe, du bord vers le centre, et l'anneau de cette couleur
                .background(Brush.radialGradient(listOf(Color.Transparent, Color.Transparent, letter.group.accent().copy(alpha = 0.30f))))
                .border(1.5.dp, letter.group.accent().copy(alpha = 0.8f), CircleShape)
        ) {
            if (letter.symbolRes != 0) {
                Image(
                    painter = painterResource(letter.symbolRes),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(14.dp)
                        .alpha(0.32f)
                )
            }
            Text(
                text = letter.char,
                style = TextStyle(
                    brush = GoldBrush,
                    fontFamily = FrankRuhlLibre,
                    fontWeight = FontWeight.Bold,
                    fontSize = letterSize
                )
            )
        }
        Text(
            text = letter.name.uppercase(),
            maxLines = 1,
            softWrap = false,
            style = TextStyle(
                fontFamily = CormorantGaramond,
                fontSize = 12.sp,
                letterSpacing = 0.2.em,
                color = Ivory.copy(alpha = 0.9f)
            ),
            modifier = Modifier.padding(top = 6.dp)
        )
    }
}
