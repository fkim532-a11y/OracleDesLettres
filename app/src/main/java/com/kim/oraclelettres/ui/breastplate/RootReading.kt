package com.kim.oraclelettres.ui.breastplate

import com.kim.oraclelettres.ui.share.ShareButton
import com.kim.oraclelettres.ui.share.ShareCards
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringArrayResource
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
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import com.kim.oraclelettres.ui.gallery.halo
import com.kim.oraclelettres.ui.theme.GoldLight
import com.kim.oraclelettres.data.model.DrawTheme
import com.kim.oraclelettres.data.model.Letter
import com.kim.oraclelettres.data.model.Root
import com.kim.oraclelettres.data.model.RootFinder
import com.kim.oraclelettres.data.model.RootMatch
import com.kim.oraclelettres.ui.draw.NoteBlock
import com.kim.oraclelettres.ui.draw.PillButton
import com.kim.oraclelettres.ui.draw.themeTitleAndText
import com.kim.oraclelettres.ui.letter.bodyStyle
import com.kim.oraclelettres.ui.theme.CormorantGaramond
import com.kim.oraclelettres.ui.theme.FrankRuhlLibre
import com.kim.oraclelettres.ui.theme.Gold
import com.kim.oraclelettres.ui.theme.GoldBrush
import com.kim.oraclelettres.ui.theme.Ivory
import com.kim.oraclelettres.ui.theme.IvoryLight
import com.kim.oraclelettres.ui.theme.NightCenter

/**
 * La lecture d'une racine tirée au pectoral : valeur, racine trouvée (ou cachée, ou message doux),
 * les trois lettres selon leur position, « Méditer avec… » et la note.
 * Sert après le tirage et dans le détail du journal.
 *
 * [seed] choisit le message doux (le même tirage garde toujours le même message).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ColumnScope.RootReading(
    letters: List<Letter>,
    theme: DrawTheme,
    roots: List<Root>,
    seed: Long,
    note: String?,
    onEditNote: () -> Unit,
    onMeditate: (Int) -> Unit,
    onLetterTap: ((Letter) -> Unit)?
) {
    if (letters.size != 3) return
    val match = RootFinder.find(roots, letters.map { it.id })

    // La valeur : la somme des 3 lettres
    Text(
        text = stringResource(
            R.string.root_value,
            letters.joinToString(" + ") { it.value.toString() },
            letters.sumOf { it.value }
        ),
        textAlign = TextAlign.Center,
        style = TextStyle(fontFamily = CormorantGaramond, fontSize = 18.sp, fontFeatureSettings = "lnum", color = Gold),
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
    )

    // La racine
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 16.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(NightCenter.copy(alpha = 0.55f))
            .border(1.dp, Gold.copy(alpha = 0.3f), RoundedCornerShape(16.dp))
            .padding(horizontal = 18.dp, vertical = 14.dp)
    ) {
        when (match) {
            is RootMatch.Exact -> {
                CardTitle("✦ " + stringResource(R.string.root_found))
                RootLine(match.root)
            }
            is RootMatch.Hidden -> {
                CardTitle(stringResource(R.string.root_hidden))
                match.roots.forEach { RootLine(it) }
            }
            RootMatch.None -> {
                val messages = stringArrayResource(R.array.root_none)
                Text(
                    text = messages[(seed % messages.size).toInt().let { if (it < 0) it + messages.size else it }],
                    textAlign = TextAlign.Center,
                    style = bodyStyle().copy(fontStyle = FontStyle.Italic, color = IvoryLight)
                )
            }
        }
    }

    // Chaque lettre selon sa position : la 1re ouverte, les deux autres repliées
    val positions = listOf(R.string.root_pos_1, R.string.root_pos_2, R.string.root_pos_3)
    letters.forEachIndexed { i, letter ->
        PositionBlock(
            number = i + 1,
            position = stringResource(positions[i]),
            letter = letter,
            theme = theme,
            startOpen = i == 0,
            onLetterTap = onLetterTap
        )
    }

    // Méditer avec chacune des lettres (une seule fois si elle se répète)
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth().padding(top = 24.dp)
    ) {
        letters.distinctBy { it.id }.forEach { l ->
            PillButton(text = stringResource(R.string.meditate_with_name, l.name), onClick = { onMeditate(l.id) })
        }
    }

    NoteBlock(note = note, onEdit = onEditNote)

    ShareButton { ShareCards.root(it, letters, roots, theme) }
}

@Composable
private fun CardTitle(text: String) {
    Text(
        text = text,
        textAlign = TextAlign.Center,
        style = TextStyle(fontFamily = CormorantGaramond, fontWeight = FontWeight.Medium, fontSize = 18.sp, color = Gold),
        modifier = Modifier.padding(bottom = 6.dp)
    )
}

/** Une racine : le mot (forme finale), son sens, un exemple, puis le message de l'oracle (07/12). */
@Composable
private fun RootLine(root: Root) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(vertical = 6.dp)) {
        Text(
            text = RootFinder.withFinalForm(root.root),
            style = TextStyle(brush = GoldBrush, fontFamily = FrankRuhlLibre, fontWeight = FontWeight.Bold, fontSize = 40.sp)
        )
        Text(
            text = Language.quote(root.meaning),
            textAlign = TextAlign.Center,
            style = TextStyle(fontFamily = CormorantGaramond, fontStyle = FontStyle.Italic, fontSize = 19.sp, color = IvoryLight)
        )
        Text(
            text = stringResource(R.string.root_example, root.example, root.exampleTranslit, root.exampleMeaning),
            textAlign = TextAlign.Center,
            style = TextStyle(fontFamily = CormorantGaramond, fontSize = 17.sp, color = Ivory.copy(alpha = 0.85f)),
            modifier = Modifier.padding(top = 2.dp)
        )
        if (root.message.isNotBlank()) {
            Text(
                text = root.message,
                textAlign = TextAlign.Center,
                style = bodyStyle().copy(color = IvoryLight),
                modifier = Modifier.padding(top = 12.dp)
            )
        }
    }
}

/** « 1. L'origine — Shin » : mots-clés, puis le texte du thème (ou le message), repliable. */
@Composable
private fun PositionBlock(
    number: Int,
    position: String,
    letter: Letter,
    theme: DrawTheme,
    startOpen: Boolean,
    onLetterTap: ((Letter) -> Unit)?
) {
    var open by rememberSaveable(letter.id, number) { mutableStateOf(startOpen) }
    val (_, text) = themeTitleAndText(letter, theme)
    Column(modifier = Modifier.fillMaxWidth().padding(top = 18.dp)) {
        Text(
            text = "$number. $position — ${letter.name}  " + if (open) "▾" else "▸",
            style = TextStyle(
                fontFamily = CormorantGaramond,
                fontWeight = FontWeight.Medium,
                fontSize = 19.sp,
                letterSpacing = 0.03.em,
                color = Gold
            ),
            modifier = Modifier.clickable { open = !open }.padding(vertical = 4.dp)
        )
        // La lettre en or, avec le halo de son groupe, puis ses mots-clés
        val halo = letter.group.halo(6.dp)
        Text(
            text = buildAnnotatedString {
                withStyle(SpanStyle(color = GoldLight, fontFamily = FrankRuhlLibre, fontWeight = FontWeight.Bold, fontStyle = FontStyle.Normal, fontSize = 22.sp, shadow = halo)) {
                    append(letter.char)
                }
                append("   ·   " + letter.keywords.joinToString(", "))
            },
            style = TextStyle(fontFamily = CormorantGaramond, fontStyle = FontStyle.Italic, fontSize = 17.sp, color = Ivory.copy(alpha = 0.85f)),
            modifier = if (onLetterTap != null) Modifier.clickable { onLetterTap(letter) } else Modifier
        )
        if (open) {
            Text(text = text, style = bodyStyle(), modifier = Modifier.padding(top = 6.dp))
        }
    }
}
