package com.kim.oraclelettres.ui.letter

import com.kim.oraclelettres.ui.share.ShareButton
import com.kim.oraclelettres.ui.share.ShareCards
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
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
import com.kim.oraclelettres.data.Language
import com.kim.oraclelettres.data.model.Letter
import com.kim.oraclelettres.data.model.LetterGroup
import com.kim.oraclelettres.ui.components.StarryBackground
import com.kim.oraclelettres.ui.draw.PillButton
import com.kim.oraclelettres.ui.gallery.accent
import com.kim.oraclelettres.ui.gallery.HaloLetter
import com.kim.oraclelettres.ui.theme.CormorantGaramond
import com.kim.oraclelettres.ui.theme.FrankRuhlLibre
import com.kim.oraclelettres.ui.theme.Gold
import com.kim.oraclelettres.ui.theme.GoldBrush
import com.kim.oraclelettres.ui.theme.Ivory
import com.kim.oraclelettres.ui.theme.IvoryLight

@Composable
fun LetterDetailScreen(
    onBack: () -> Unit,
    onMeditate: (Int) -> Unit,
    viewModel: LetterDetailViewModel = viewModel()
) {
    val letter by viewModel.letter.collectAsStateWithLifecycle()

    StarryBackground {
        letter?.let { LetterDetailContent(it, onBack, onMeditate) }
    }
}

@Composable
private fun LetterDetailContent(letter: Letter, onBack: () -> Unit, onMeditate: (Int) -> Unit) {
    val backLabel = stringResource(R.string.back)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding() // avant le défilement : le texte ne passe pas sous l'heure
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 24.dp)
    ) {
        // Retour
        Text(
            text = "←",
            style = TextStyle(fontSize = 26.sp, color = Ivory),
            modifier = Modifier
                .padding(top = 8.dp)
                .semantics { contentDescription = backLabel }
                .clickable(onClick = onBack)
                .padding(8.dp)
        )

        LetterHeader(letter)

        // Fiche « connaissance » : le message et les thèmes restent réservés aux tirages
        Section(stringResource(R.string.section_symbolism), letter.symbolism)
        QuestionBlock(letter.question)

        // Méditation : l'intention, puis le petit guide
        SectionTitle(stringResource(R.string.section_meditation))
        Text(
            text = Language.quote(letter.meditation.intention),
            style = bodyStyle().copy(fontStyle = FontStyle.Italic, color = IvoryLight)
        )
        Spacer(Modifier.height(8.dp))
        Text(text = letter.meditation.guide, style = bodyStyle())
        PillButton(
            text = stringResource(R.string.meditate_with_letter),
            onClick = { onMeditate(letter.id) },
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(top = 28.dp)
        )
        ShareButton { ShareCards.letter(it, letter) }
        Spacer(Modifier.height(40.dp))
    }
}

/** En haut de la fiche : la lettre dorée, son nom, son symbole, puis groupe, valeur, image d'origine et mots-clés. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LetterHeader(letter: Letter) {
    // Taille de la lettre fixée en dp : elle ne dépend pas de la taille de texte du téléphone
    val letterSize = with(LocalDensity.current) { 150.dp.toSp() }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth()
    ) {
        HaloLetter(
            text = letter.char,
            style = TextStyle(
                brush = GoldBrush,
                fontFamily = FrankRuhlLibre,
                fontWeight = FontWeight.Bold,
                fontSize = letterSize,
                lineHeight = letterSize
            ),
            group = letter.group,
            blur = 16.dp
        )
        Text(
            text = letter.name.uppercase(),
            style = TextStyle(
                fontFamily = CormorantGaramond,
                fontSize = 18.sp,
                letterSpacing = 0.45.em,
                color = Ivory.copy(alpha = 0.9f)
            ),
            modifier = Modifier.padding(top = 12.dp)
        )

        if (letter.symbolRes != 0) {
            BoxWithConstraints(Modifier.fillMaxWidth().padding(top = 20.dp)) {
                Image(
                    painter = painterResource(letter.symbolRes),
                    contentDescription = letter.pictogram,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .width(maxWidth * letter.symbolWidth.coerceIn(0.3f, 1f))
                        .alpha(0.78f)
                )
            }
        }

        // Groupe · valeur · image d'origine
        val groupLabel = when (letter.group) {
            LetterGroup.MOTHER -> stringResource(R.string.group_mother)
            LetterGroup.DOUBLE -> stringResource(R.string.group_double)
            LetterGroup.SIMPLE -> stringResource(R.string.group_simple)
        }
        Text(
            text = "$groupLabel  ·  ${stringResource(R.string.letter_value, letter.value)}  ·  ${letter.pictogram}",
            textAlign = TextAlign.Center,
            style = TextStyle(
                fontFamily = CormorantGaramond,
                fontSize = 16.sp,
                fontFeatureSettings = "lnum", // chiffres modernes : « 1 » et non « ı »
                color = letter.group.accent().copy(alpha = 0.95f)
            ),
            modifier = Modifier.padding(top = 20.dp)
        )

        // Mots-clés
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp)
        ) {
            letter.keywords.forEach { keyword ->
                Text(
                    text = keyword,
                    style = TextStyle(fontFamily = CormorantGaramond, fontSize = 15.sp, color = Ivory),
                    modifier = Modifier
                        .border(1.dp, Gold.copy(alpha = 0.35f), RoundedCornerShape(50))
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
fun bodyStyle() = TextStyle(
    fontFamily = CormorantGaramond,
    fontSize = 19.sp,
    lineHeight = 27.sp,
    color = Ivory
)

@Composable
fun SectionTitle(title: String) {
    Text(
        text = title.uppercase(),
        style = TextStyle(
            fontFamily = CormorantGaramond,
            fontWeight = FontWeight.Medium,
            fontSize = 14.sp,
            letterSpacing = 0.25.em,
            color = Gold
        ),
        modifier = Modifier.padding(top = 32.dp, bottom = 8.dp)
    )
}

@Composable
fun Section(title: String, text: String) {
    SectionTitle(title)
    Text(text = text, style = bodyStyle())
}

/** La question, mise à part entre deux filets dorés (au-dessus et au-dessous). */
@Composable
fun QuestionBlock(question: String) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth().padding(top = 32.dp)
    ) {
        HorizontalDivider(Modifier.width(60.dp), color = Gold.copy(alpha = 0.5f))
        Text(
            text = Language.quote(question),
            textAlign = TextAlign.Center,
            style = bodyStyle().copy(fontStyle = FontStyle.Italic, color = IvoryLight, fontSize = 21.sp, lineHeight = 29.sp),
            modifier = Modifier.padding(vertical = 14.dp)
        )
        HorizontalDivider(Modifier.width(60.dp), color = Gold.copy(alpha = 0.5f))
    }
}
