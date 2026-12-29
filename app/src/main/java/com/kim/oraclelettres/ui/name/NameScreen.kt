package com.kim.oraclelettres.ui.name

import com.kim.oraclelettres.data.model.NameView
import com.kim.oraclelettres.ui.share.ShareButton
import com.kim.oraclelettres.ui.share.ShareCards
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kim.oraclelettres.R
import com.kim.oraclelettres.data.model.Letter
import com.kim.oraclelettres.data.model.NameTranscriber
import com.kim.oraclelettres.ui.components.LetterRevelation
import com.kim.oraclelettres.ui.components.StarryBackground
import com.kim.oraclelettres.ui.draw.NoteBlock
import com.kim.oraclelettres.ui.draw.NoteDialog
import com.kim.oraclelettres.ui.draw.PillButton
import com.kim.oraclelettres.ui.theme.CormorantGaramond
import com.kim.oraclelettres.ui.theme.FrankRuhlLibre
import com.kim.oraclelettres.ui.theme.Gold
import com.kim.oraclelettres.ui.theme.GoldBrush
import com.kim.oraclelettres.ui.theme.Ivory
import com.kim.oraclelettres.ui.theme.IvoryLight
import com.kim.oraclelettres.ui.theme.NightCenter
import com.kim.oraclelettres.ui.theme.NightEdge

/** Les champs de saisie : bords arrondis (22/11, le rectangle d'Android « n'était pas très joli »). */
private val FieldShape = RoundedCornerShape(16.dp)

/** Tirage 3 — « Mon prénom » : le prénom en lettres hébraïques, corrigeable, et sa lecture. */
@Composable
fun NameScreen(
    onBack: () -> Unit,
    viewModel: NameViewModel = viewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val letters by viewModel.letters.collectAsStateWithLifecycle()
    val focus = LocalFocusManager.current
    val clearLabel = stringResource(R.string.name_clear)
    var editingNote by rememberSaveable { mutableStateOf(false) }
    // La lettre dont on regarde la révélation (toucher une lettre de la lecture)
    var revealed by rememberSaveable { mutableStateOf<Int?>(null) }

    BackHandler(enabled = revealed != null) { revealed = null }

    val write = {
        focus.clearFocus()
        viewModel.transcribe()
    }

    StarryBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 22.dp)
        ) {
            Header(onBack)

            Text(
                text = stringResource(R.string.name_intro),
                textAlign = TextAlign.Center,
                style = TextStyle(fontFamily = CormorantGaramond, fontStyle = FontStyle.Italic, fontSize = 17.sp, lineHeight = 23.sp, color = Ivory.copy(alpha = 0.85f)),
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
            )
            OutlinedTextField(
                shape = FieldShape,
                value = state.input,
                onValueChange = viewModel::setInput,
                singleLine = true,
                placeholder = {
                    Text(
                        stringResource(R.string.name_hint),
                        style = TextStyle(fontFamily = CormorantGaramond, fontStyle = FontStyle.Italic, fontSize = 17.sp, color = Ivory.copy(alpha = 0.55f))
                    )
                },
                textStyle = TextStyle(fontFamily = CormorantGaramond, fontSize = 20.sp, color = IvoryLight),
                // La croix vide le champ
                trailingIcon = if (state.input.isNotEmpty()) {
                    {
                        Text(
                            text = "×",
                            style = TextStyle(fontSize = 26.sp, color = Ivory.copy(alpha = 0.7f)),
                            modifier = Modifier
                                .semantics { contentDescription = clearLabel }
                                .clip(CircleShape)
                                .clickable { viewModel.setInput("") }
                                .padding(horizontal = 10.dp, vertical = 2.dp)
                        )
                    }
                } else null,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { write() }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Gold,
                    unfocusedBorderColor = Gold.copy(alpha = 0.35f),
                    cursorColor = Gold
                ),
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp)
            )
            PillButton(
                text = stringResource(R.string.name_write),
                onClick = write,
                modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 12.dp)
            )

            if (state.name.isNotEmpty() && state.proposal.isEmpty()) {
                // Un autre alphabet, ou des chiffres : rien à lire
                Text(
                    text = stringResource(R.string.name_unknown_letters),
                    textAlign = TextAlign.Center,
                    style = TextStyle(fontFamily = CormorantGaramond, fontStyle = FontStyle.Italic, fontSize = 17.sp, lineHeight = 23.sp, color = Ivory.copy(alpha = 0.85f)),
                    modifier = Modifier.fillMaxWidth().padding(top = 18.dp)
                )
            } else if (state.name.isNotEmpty()) {
                val partCount = state.name.split(' ', '-').count { it.isNotBlank() }
                BiblicalCards(state.biblical, partCount)

                if (state.editing) {
                    EditableWord(state.units, state.selected, viewModel::select)
                    Text(
                        text = state.name.uppercase(),
                        textAlign = TextAlign.Center,
                        style = TextStyle(fontFamily = CormorantGaramond, fontSize = 17.sp, letterSpacing = 0.35.em, color = IvoryLight),
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                    )
                } else if (state.hasResult) {
                    NameWord(state.units, state.name)
                }

                // « La transcription n'est pas unique » et le clavier de correction
                Text(
                    text = stringResource(R.string.name_not_unique),
                    textAlign = TextAlign.Center,
                    style = TextStyle(fontFamily = CormorantGaramond, fontStyle = FontStyle.Italic, fontSize = 16.sp, lineHeight = 22.sp, color = Ivory.copy(alpha = 0.75f)),
                    modifier = Modifier.fillMaxWidth().padding(top = 14.dp)
                )
                Text(
                    text = stringResource(if (state.editing) R.string.name_edit_done else R.string.name_edit) + if (state.editing) "  ▾" else "  ▸",
                    style = TextStyle(fontFamily = CormorantGaramond, fontWeight = FontWeight.Medium, fontSize = 18.sp, color = Gold),
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = viewModel::toggleEditing)
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                )
                if (state.editing) {
                    HebrewKeyboard(
                        letters = letters,
                        hasSelection = state.selected != null,
                        onKey = viewModel::key,
                        onRemove = viewModel::remove,
                        onMove = viewModel::move,
                        onRestore = viewModel::restore
                    )
                }

                NameLetterReading(state.units, letters, onLetterTap = { revealed = it.id })

                if (state.hasResult) {
                    ShareButton { ShareCards.name(it, state.name, NameView(state.units, state.biblical), letters) }
                }

                // Le journal
                if (state.hasResult) {
                    if (state.drawId == 0L) {
                        PillButton(
                            text = stringResource(R.string.name_save),
                            onClick = viewModel::save,
                            modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 24.dp)
                        )
                    } else {
                        Text(
                            text = "✓ " + stringResource(R.string.name_saved),
                            textAlign = TextAlign.Center,
                            style = TextStyle(fontFamily = CormorantGaramond, fontSize = 17.sp, color = Gold),
                            modifier = Modifier.fillMaxWidth().padding(top = 24.dp)
                        )
                        NoteBlock(note = state.note, onEdit = { editingNote = true })
                    }
                }
            }
            Spacer(Modifier.height(48.dp))
        }

        if (editingNote) {
            NoteDialog(
                initial = state.note.orEmpty(),
                onSave = { viewModel.saveNote(it); editingNote = false },
                onDismiss = { editingNote = false }
            )
        }

        // La révélation d'une lettre, par-dessus ; toucher l'écran ou retour la referme
        revealed?.let { id ->
            letters.firstOrNull { it.id == id }?.let { letter ->
                Box(Modifier.fillMaxSize().background(NightEdge)) {
                    StarryBackground { LetterRevelation(letter = letter, onOpenReading = { revealed = null }) }
                }
            }
        }
    }
}

@Composable
private fun Header(onBack: () -> Unit) {
    val backLabel = stringResource(R.string.back)
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
        Text(
            text = "←",
            style = TextStyle(fontSize = 26.sp, color = Ivory),
            modifier = Modifier
                .semantics { contentDescription = backLabel }
                .clickable(onClick = onBack)
                .padding(8.dp)
        )
        Text(
            text = stringResource(R.string.menu_name).uppercase(),
            textAlign = TextAlign.Center,
            style = TextStyle(fontFamily = CormorantGaramond, fontWeight = FontWeight.Medium, fontSize = 18.sp, letterSpacing = 0.3.em, color = IvoryLight),
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.padding(horizontal = 21.dp))
    }
}

/** Le prénom en cases, de droite à gauche : toucher une case la choisit (anneau doré). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditableWord(units: List<String>, selected: Int?, onSelect: (Int) -> Unit) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth().padding(top = 16.dp)
        ) {
            units.forEachIndexed { i, u ->
                if (u == NameTranscriber.SPACE) {
                    Spacer(Modifier.width(18.dp))
                } else {
                    val isSel = i == selected
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(NightCenter.copy(alpha = if (isSel) 0.9f else 0.55f))
                            .border(if (isSel) 2.dp else 1.dp, Gold.copy(alpha = if (isSel) 1f else 0.35f), RoundedCornerShape(12.dp))
                            .clickable { onSelect(i) }
                    ) {
                        Text(
                            text = NameTranscriber.shown(units, i),
                            style = TextStyle(brush = GoldBrush, fontFamily = FrankRuhlLibre, fontWeight = FontWeight.Bold, fontSize = 28.sp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Le clavier des 22 lettres (de droite à gauche, d'Aleph à Tav).
 * Sans lettre choisie, une touche ajoute à la fin du prénom ; avec une lettre choisie, elle la remplace.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HebrewKeyboard(
    letters: List<Letter>,
    hasSelection: Boolean,
    onKey: (Int) -> Unit,
    onRemove: () -> Unit,
    onMove: (Int) -> Unit,
    onRestore: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(NightCenter.copy(alpha = 0.55f))
            .border(1.dp, Gold.copy(alpha = 0.3f), RoundedCornerShape(16.dp))
            .padding(10.dp)
    ) {
        Text(
            text = stringResource(if (hasSelection) R.string.name_kb_replace else R.string.name_kb_add),
            textAlign = TextAlign.Center,
            style = TextStyle(fontFamily = CormorantGaramond, fontStyle = FontStyle.Italic, fontSize = 15.sp, color = Ivory.copy(alpha = 0.75f)),
            modifier = Modifier.padding(bottom = 8.dp)
        )
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                letters.forEach { letter ->
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .border(1.dp, Gold.copy(alpha = 0.45f), CircleShape)
                            .semantics { contentDescription = letter.name }
                            .clickable { onKey(letter.id) }
                    ) {
                        Text(
                            text = letter.char,
                            style = TextStyle(brush = GoldBrush, fontFamily = FrankRuhlLibre, fontWeight = FontWeight.Bold, fontSize = 22.sp)
                        )
                    }
                }
            }
        }
        // Retirer, déplacer, rétablir
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp)
        ) {
            KeyAction(stringResource(R.string.name_kb_remove), onRemove)
            if (hasSelection) {
                // Le prénom s'écrit de droite à gauche : « vers la gauche » = vers la fin du prénom
                KeyAction("◂", { onMove(+1) }, stringResource(R.string.name_kb_left))
                KeyAction("▸", { onMove(-1) }, stringResource(R.string.name_kb_right))
            }
            KeyAction(stringResource(R.string.name_kb_restore), onRestore)
        }
    }
}

@Composable
private fun KeyAction(text: String, onClick: () -> Unit, description: String? = null) {
    Text(
        text = text,
        style = TextStyle(fontFamily = CormorantGaramond, fontSize = 17.sp, color = Ivory),
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .border(1.dp, Gold.copy(alpha = 0.4f), RoundedCornerShape(50))
            .let { m -> if (description != null) m.semantics { contentDescription = description } else m }
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 6.dp)
    )
}
