package com.kim.oraclelettres.ui.draw

import com.kim.oraclelettres.ui.share.ShareButton
import com.kim.oraclelettres.ui.share.ShareCards
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.runtime.remember
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.kim.oraclelettres.R
import com.kim.oraclelettres.data.model.LetterGroup
import com.kim.oraclelettres.ui.gallery.accent
import com.kim.oraclelettres.ui.gallery.HaloLetter
import com.kim.oraclelettres.data.model.DrawTheme
import com.kim.oraclelettres.data.model.Letter
import com.kim.oraclelettres.ui.letter.QuestionBlock
import com.kim.oraclelettres.ui.letter.Section
import com.kim.oraclelettres.ui.letter.SectionTitle
import com.kim.oraclelettres.ui.letter.bodyStyle
import com.kim.oraclelettres.ui.theme.CormorantGaramond
import com.kim.oraclelettres.ui.theme.FrankRuhlLibre
import com.kim.oraclelettres.ui.theme.Gold
import com.kim.oraclelettres.ui.theme.GoldBrush
import com.kim.oraclelettres.ui.theme.GoldLight
import com.kim.oraclelettres.ui.theme.GoldParticle
import com.kim.oraclelettres.ui.theme.IvoryLight
import com.kim.oraclelettres.ui.theme.Ivory
import com.kim.oraclelettres.ui.theme.NightCenter
import com.kim.oraclelettres.ui.theme.NightEdge

/** Les champs de saisie : bords arrondis (22/11, le rectangle d'Android « n'était pas très joli »). */
private val FieldShape = RoundedCornerShape(16.dp)

/** Petit signe discret de chaque thème (caractères simples, pas d'émoji). */
fun DrawTheme.icon() = when (this) {
    DrawTheme.GENERAL -> "✦"
    DrawTheme.LOVE -> "♡"
    DrawTheme.WORK -> "✎"
    DrawTheme.WELLBEING -> "❀"
    DrawTheme.SPIRITUAL -> "☾"
}

@Composable
fun DrawTheme.chipLabel() = stringResource(
    when (this) {
        DrawTheme.GENERAL -> R.string.chip_general
        DrawTheme.LOVE -> R.string.chip_love
        DrawTheme.WORK -> R.string.chip_work
        DrawTheme.WELLBEING -> R.string.chip_wellbeing
        DrawTheme.SPIRITUAL -> R.string.chip_spiritual
    }
)

/** Les pastilles de thème (le pectoral ; la lettre du jour a sa liste des thèmes). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ThemeChips(
    selected: DrawTheme,
    drawn: Set<DrawTheme>,   // thèmes déjà tirés aujourd'hui : un petit point doré
    onSelect: (DrawTheme) -> Unit,
    modifier: Modifier = Modifier
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),   // 20/11 : 8 → 6, et marges 12 → 10, pour « Général · Amour · Travail » sur une ligne
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        DrawTheme.entries.forEach { theme ->
            val isSelected = theme == selected
            Text(
                // Thème déjà tiré aujourd'hui : son symbole s'allume en or (la pastille garde sa taille)
                text = buildAnnotatedString {
                    if (theme in drawn) {
                        withStyle(SpanStyle(color = GoldLight, shadow = Shadow(GoldParticle, blurRadius = 14f))) {
                            append(theme.icon())
                        }
                    } else {
                        append(theme.icon())
                    }
                    append("  ${theme.chipLabel()}")
                },
                style = TextStyle(
                    fontFamily = CormorantGaramond,
                    fontWeight = FontWeight.Medium,
                    fontSize = 15.sp,
                    color = if (isSelected) IvoryLight else Ivory.copy(alpha = 0.85f)   // 07/12 : 0,6 trop sombre
                ),
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(if (isSelected) NightCenter.copy(alpha = 0.9f) else NightCenter.copy(alpha = 0.55f))
                    .border(1.dp, Gold.copy(alpha = if (isSelected) 1f else 0.5f), RoundedCornerShape(50))
                    .clickable { onSelect(theme) }
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            )
        }
    }
}

/**
 * La lecture, après la révélation : la lettre en petit, puis le symbolisme,
 * le message (ou le texte du thème choisi) et la question.
 */
@Composable
fun DrawReading(
    letter: Letter,
    theme: DrawTheme,
    note: String?,
    onSaveNote: (String) -> Unit,
    canDrawAnother: Boolean,
    onAnotherTheme: () -> Unit,
    onMeditate: () -> Unit,
    onRestartForTest: (() -> Unit)?   // version de test seulement
) {
    var editing by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(NightEdge.copy(alpha = 0.94f))   // un léger reflet de la révélation derrière
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 24.dp)
    ) {
        ReadingBody(letter, theme)

        // La note personnelle, gardée avec le tirage dans le journal
        NoteBlock(note = note, onEdit = { editing = true })

        ShareButton { ShareCards.daily(it, letter, theme) }

        PillButton(
            text = stringResource(R.string.meditate_with_letter),
            onClick = onMeditate,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(top = 20.dp)
        )

        // Un tirage par thème et par jour
        if (canDrawAnother) {
            PillButton(
                text = stringResource(R.string.draw_another_theme),
                onClick = onAnotherTheme,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(top = 20.dp)
            )
        }
        onRestartForTest?.let {
            Text(
                text = "Recommencer (essai)",
                style = TextStyle(fontFamily = CormorantGaramond, fontSize = 14.sp, color = Ivory.copy(alpha = 0.5f)),
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .clickable(onClick = it)
                    .padding(16.dp)
            )
        }
        Spacer(Modifier.height(40.dp))
    }

    if (editing) {
        NoteDialog(
            initial = note.orEmpty(),
            onSave = { onSaveNote(it); editing = false },
            onDismiss = { editing = false }
        )
    }
}

/** Petite fenêtre pour écrire ou modifier la note. */
@Composable
fun NoteDialog(initial: String, onSave: (String) -> Unit, onDismiss: () -> Unit) {
    var text by rememberSaveable { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(R.string.section_my_note),
                style = TextStyle(fontFamily = CormorantGaramond, fontSize = 22.sp, color = Gold)
            )
        },
        text = {
            OutlinedTextField(
                shape = FieldShape,
                value = text,
                onValueChange = { text = it },
                minLines = 4,
                textStyle = TextStyle(fontFamily = CormorantGaramond, fontSize = 18.sp, color = IvoryLight),
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(onClick = { onSave(text) }) { Text(stringResource(R.string.note_save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.note_cancel)) }
        },
        containerColor = NightCenter
    )
}


/** Titre et texte à lire selon le thème : le message général, ou le texte du thème. */
@Composable
fun themeTitleAndText(letter: Letter, theme: DrawTheme): Pair<String, String> =
    when (theme) {
        DrawTheme.GENERAL -> stringResource(R.string.section_message) to letter.message
        DrawTheme.LOVE -> stringResource(R.string.theme_love) to letter.themes.love
        DrawTheme.WORK -> stringResource(R.string.theme_work) to letter.themes.work
        DrawTheme.WELLBEING -> stringResource(R.string.theme_wellbeing) to letter.themes.wellbeing
        DrawTheme.SPIRITUAL -> stringResource(R.string.theme_spiritual) to letter.themes.spiritual
    }

/** La lecture d'un tirage : la lettre en petit, le symbolisme, le message ou le thème, la question. */
@Composable
fun ColumnScope.ReadingBody(letter: Letter, theme: DrawTheme) {
    val (title, text) = themeTitleAndText(letter, theme)
    // Taille de la lettre fixée en dp : elle ne dépend pas de la taille de texte du téléphone
    val letterSize = with(LocalDensity.current) { 90.dp.toSp() }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth().padding(top = 24.dp)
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
            blur = 12.dp
        )
        Text(
            text = letter.name.uppercase(),
            style = TextStyle(
                fontFamily = CormorantGaramond,
                fontSize = 16.sp,
                letterSpacing = 0.45.em,
                color = Ivory.copy(alpha = 0.9f)
            ),
            modifier = Modifier.padding(top = 8.dp)
        )
        // « LETTRE MÈRE », « LETTRE DOUBLE » ou « LETTRE SIMPLE », dans la couleur du groupe
        Text(
            text = stringResource(
                when (letter.group) {
                    LetterGroup.MOTHER -> R.string.group_mother
                    LetterGroup.DOUBLE -> R.string.group_double
                    LetterGroup.SIMPLE -> R.string.group_simple
                }
            ).uppercase(),
            style = TextStyle(
                fontFamily = CormorantGaramond,
                fontWeight = FontWeight.Medium,
                fontSize = 12.sp,
                letterSpacing = 0.3.em,
                color = letter.group.accent()
            ),
            modifier = Modifier.padding(top = 4.dp)
        )
        Text(
            text = "${stringResource(R.string.letter_value, letter.value)}  ·  ${letter.pictogram}",
            style = TextStyle(
                fontFamily = CormorantGaramond,
                fontSize = 15.sp,
                fontFeatureSettings = "lnum",
                color = Ivory.copy(alpha = 0.7f)
            ),
            modifier = Modifier.padding(top = 6.dp)
        )
    }

    FoldedSection(stringResource(R.string.section_symbolism), letter.symbolism, key = letter.id)
    Section(title, text)
    QuestionBlock(letter.question)
}

/** Fin d'une phrase : ponctuation, espace, puis une majuscule ou un guillemet ouvrant. */
private val SentenceEnd = Regex("""(?<=[.!?…»])\s+(?=[A-ZÀ-ÝŒ«“])""")

/**
 * Le symbolisme replié à ses deux premières phrases (23/11 : il pesait trop avant le message) ;
 * « Lire la suite › » le déplie. Un texte de deux phrases ou moins s'affiche en entier.
 */
@Composable
private fun ColumnScope.FoldedSection(title: String, text: String, key: Int) {
    val sentences = remember(text) { text.split(SentenceEnd) }
    var open by rememberSaveable(key) { mutableStateOf(false) }
    SectionTitle(title)
    if (open || sentences.size <= 2) {
        Text(text = text, style = bodyStyle(), modifier = Modifier.animateContentSize())
    } else {
        val more = stringResource(R.string.read_more)
        Text(
            text = buildAnnotatedString {
                append(sentences.take(2).joinToString(" "))
                append("  ")
                withStyle(SpanStyle(color = Gold, fontStyle = FontStyle.Italic)) { append(more) }
            },
            style = bodyStyle(),
            modifier = Modifier.clickable { open = true }
        )
    }
}

/** La note personnelle : affichée avec « Modifier la note », ou le bouton « Ajouter une note ». */
@Composable
fun ColumnScope.NoteBlock(note: String?, onEdit: () -> Unit) {
    if (note != null) {
        SectionTitle(stringResource(R.string.section_my_note))
        Text(text = note, style = bodyStyle().copy(fontStyle = FontStyle.Italic))
        Text(
            text = stringResource(R.string.note_edit),
            style = TextStyle(fontFamily = CormorantGaramond, fontSize = 16.sp, color = Gold),
            modifier = Modifier
                .clickable(onClick = onEdit)
                .padding(vertical = 10.dp)
        )
    } else {
        PillButton(
            text = stringResource(R.string.note_add),
            onClick = onEdit,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(top = 28.dp)
        )
    }
}
