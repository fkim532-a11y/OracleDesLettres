package com.kim.oraclelettres.ui.name

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.kim.oraclelettres.R
import com.kim.oraclelettres.data.Language
import com.kim.oraclelettres.ui.gallery.HaloLetter
import com.kim.oraclelettres.data.model.Letter
import com.kim.oraclelettres.data.model.NamePart
import com.kim.oraclelettres.data.model.NameTranscriber
import com.kim.oraclelettres.ui.theme.CormorantGaramond
import com.kim.oraclelettres.ui.theme.FrankRuhlLibre
import com.kim.oraclelettres.ui.theme.Gold
import com.kim.oraclelettres.ui.theme.GoldBrush
import com.kim.oraclelettres.ui.theme.Ivory
import com.kim.oraclelettres.ui.theme.IvoryLight
import com.kim.oraclelettres.ui.theme.NightCenter

/** Les lettres d'un prénom (sans les espaces), avec leur fiche. */
fun nameLetters(units: List<String>, letters: List<Letter>): List<Letter> =
    NameTranscriber.idsOf(units).filter { it != 0 }.mapNotNull { id -> letters.firstOrNull { it.id == id } }

/** « Votre prénom vient de l'hébreu : Yohanan, « Dieu fait grâce » » (une carte par partie biblique). */
@Composable
fun ColumnScope.BiblicalCards(biblical: List<NamePart>, partCount: Int) {
    biblical.forEach { part ->
        val entry = part.entry ?: return@forEach
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(NightCenter.copy(alpha = 0.55f))
                .border(1.dp, Gold.copy(alpha = 0.3f), RoundedCornerShape(16.dp))
                .padding(horizontal = 18.dp, vertical = 12.dp)
        ) {
            Text(
                text = if (partCount > 1) stringResource(R.string.name_biblical_part, part.input)
                else stringResource(R.string.name_biblical),
                textAlign = TextAlign.Center,
                style = TextStyle(fontFamily = CormorantGaramond, fontSize = 17.sp, color = Ivory)
            )
            entry.translit?.let {
                Text(
                    text = it,
                    style = TextStyle(fontFamily = CormorantGaramond, fontWeight = FontWeight.Medium, fontSize = 24.sp, color = Gold),
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
            entry.meaning?.let {
                Text(
                    text = Language.quote(it),
                    textAlign = TextAlign.Center,
                    style = TextStyle(fontFamily = CormorantGaramond, fontStyle = FontStyle.Italic, fontSize = 18.sp, color = IvoryLight)
                )
            }
        }
    }
}

/** Le prénom en hébreu, en grand (la taille baisse pour les longs prénoms), et le prénom en dessous. */
@Composable
fun ColumnScope.NameWord(units: List<String>, name: String) {
    val count = units.size.coerceAtLeast(1)
    val size = with(LocalDensity.current) { (330f / count).coerceIn(34f, 64f).dp.toSp() }
    Text(
        text = NameTranscriber.display(units),
        textAlign = TextAlign.Center,
        style = TextStyle(brush = GoldBrush, fontFamily = FrankRuhlLibre, fontWeight = FontWeight.Bold, fontSize = size, lineHeight = size * 1.15f),
        modifier = Modifier.fillMaxWidth().padding(top = 16.dp)
    )
    Text(
        text = name.uppercase(),
        textAlign = TextAlign.Center,
        style = TextStyle(fontFamily = CormorantGaramond, fontSize = 17.sp, letterSpacing = 0.35.em, color = IvoryLight),
        modifier = Modifier.fillMaxWidth().padding(top = 2.dp)
    )
}

/** La lecture lettre par lettre (lettre, nom, valeur, mots-clés), puis la valeur du prénom. */
@Composable
fun ColumnScope.NameLetterReading(units: List<String>, letters: List<Letter>, onLetterTap: ((Letter) -> Unit)?) {
    val word = nameLetters(units, letters)
    if (word.isEmpty()) return

    Text(
        text = stringResource(R.string.name_reading),
        style = TextStyle(fontFamily = CormorantGaramond, fontWeight = FontWeight.Medium, fontSize = 19.sp, letterSpacing = 0.03.em, color = Gold),
        modifier = Modifier.padding(top = 24.dp, bottom = 4.dp)
    )
    word.forEach { letter ->
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .let { if (onLetterTap != null) it.clickable { onLetterTap(letter) } else it }
                .padding(vertical = 6.dp)
        ) {
            HaloLetter(
                text = letter.char,
                style = TextStyle(brush = GoldBrush, fontFamily = FrankRuhlLibre, fontWeight = FontWeight.Bold, fontSize = 32.sp),
                group = letter.group,
                blur = 7.dp,
                modifier = Modifier.widthIn(min = 48.dp)
            )
            Column(Modifier.padding(start = 12.dp)) {
                Text(
                    text = "${letter.name}  ·  ${letter.value}",
                    style = TextStyle(fontFamily = CormorantGaramond, fontWeight = FontWeight.Medium, fontSize = 18.sp, fontFeatureSettings = "lnum", color = IvoryLight)
                )
                Text(
                    text = letter.keywords.joinToString(", "),
                    style = TextStyle(fontFamily = CormorantGaramond, fontStyle = FontStyle.Italic, fontSize = 17.sp, color = Ivory.copy(alpha = 0.85f))
                )
            }
        }
    }

    // La valeur : la somme de toutes les lettres
    Text(
        text = stringResource(R.string.name_value, word.sumOf { it.value }),
        textAlign = TextAlign.Center,
        style = TextStyle(fontFamily = CormorantGaramond, fontSize = 20.sp, fontFeatureSettings = "lnum", color = Gold),
        modifier = Modifier.fillMaxWidth().padding(top = 16.dp)
    )
}
