package com.kim.oraclelettres.ui.birth

import com.kim.oraclelettres.ui.share.ShareButton
import com.kim.oraclelettres.ui.share.ShareCards
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DisplayMode
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.OutlinedTextField
import com.kim.oraclelettres.ui.components.LetterRevelation
import com.kim.oraclelettres.ui.components.StarryBackground
import com.kim.oraclelettres.ui.draw.NoteBlock
import com.kim.oraclelettres.ui.draw.NoteDialog
import com.kim.oraclelettres.ui.draw.PillButton
import com.kim.oraclelettres.ui.theme.CormorantGaramond
import com.kim.oraclelettres.ui.theme.Gold
import com.kim.oraclelettres.ui.theme.Ivory
import com.kim.oraclelettres.ui.theme.IvoryLight
import com.kim.oraclelettres.ui.theme.NightCenter
import com.kim.oraclelettres.ui.theme.NightEdge
import java.time.LocalDate

/** Les champs de saisie : bords arrondis (22/11, le rectangle d'Android « n'était pas très joli »). */
private val FieldShape = RoundedCornerShape(16.dp)

private const val DAY_MS = 86_400_000L

/** « Mes lettres de naissance » : la date, la révélation de la lettre du mois, puis le portrait. */
@Composable
fun BirthScreen(
    onBack: () -> Unit,
    onMeditate: (letterId: Int) -> Unit,
    viewModel: BirthViewModel = viewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val letters by viewModel.letters.collectAsStateWithLifecycle()
    val data by viewModel.data.collectAsStateWithLifecycle()
    val other = viewModel.other   // la naissance d'un proche (20/11)
    // Titre : « Ma naissance », ou pour un proche « Les lettres de Marie » (« Une autre naissance » sans prénom)
    val title = when {
        !other -> stringResource(R.string.menu_birth)
        state.person.isNotBlank() && state.phase != BirthPhase.FORM -> stringResource(R.string.birth_of, state.person.trim())
        else -> stringResource(R.string.menu_other_birth)
    }
    var editingNote by rememberSaveable { mutableStateOf(false) }
    // La lettre dont on regarde la révélation (toucher une lettre du portrait)
    var revealed by rememberSaveable { mutableStateOf<Int?>(null) }

    val context = LocalContext.current
    // Accordée ou non, rien d'autre à faire : sans elle, le rappel ne s'affiche pas (les Réglages le signalent)
    val askPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }

    BackHandler(enabled = revealed != null) { revealed = null }
    BackHandler(enabled = revealed == null && state.phase == BirthPhase.FORM && state.portrait != null) { viewModel.cancelEdit() }

    StarryBackground {
        val portrait = state.portrait
        val monthLetter = portrait?.let { p -> letters.firstOrNull { it.id == p.month.letter } }

        if (state.phase == BirthPhase.FORM) {
            BirthForm(
                title = title,
                other = other,
                person = state.person,
                onPerson = viewModel::setPerson,
                date = state.date,
                afterSunset = state.afterSunset,
                onDate = viewModel::setDate,
                onSunset = viewModel::setAfterSunset,
                onConfirm = {
                    viewModel.confirm()
                    // Le rappel d'anniversaire est allumé par défaut : on demande la permission des notifications
                    // (pas pour un proche : sa date ne fait pas de rappel)
                    if (!other && Build.VERSION.SDK_INT >= 33 &&
                        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                    ) askPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                },
                onBack = onBack
            )
        }

        // La révélation de la lettre du mois
        AnimatedVisibility(
            visible = state.phase in setOf(BirthPhase.REVEAL, BirthPhase.PORTRAIT) && monthLetter != null,
            enter = fadeIn(tween(600)), exit = fadeOut(tween(600))
        ) {
            monthLetter?.let { LetterRevelation(letter = it, onOpenReading = viewModel::openPortrait) }
        }

        // Le portrait, par-dessus la révélation
        AnimatedVisibility(
            visible = state.phase == BirthPhase.PORTRAIT && portrait != null && data != null,
            enter = fadeIn(tween(900)), exit = fadeOut(tween(500))
        ) {
            val p = portrait ?: return@AnimatedVisibility
            val d = data ?: return@AnimatedVisibility
            val date = state.date ?: return@AnimatedVisibility
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(NightEdge.copy(alpha = 0.94f))
                    .statusBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 22.dp)
            ) {
                Header(title, onBack)
                Text(
                    text = stringResource(if (other) R.string.birth_edit_other else R.string.birth_edit),
                    style = TextStyle(fontFamily = CormorantGaramond, fontSize = 16.sp, color = Gold),
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = viewModel::edit)
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                )
                BirthCards(p, date, state.afterSunset, d, letters, onLetterTap = { revealed = it.id }, other = other, name = state.name)

                PillButton(
                    text = stringResource(if (other) R.string.birth_meditate_other else R.string.birth_meditate),
                    onClick = { onMeditate(p.month.letter) },
                    modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 24.dp)
                )
                if (state.drawId == 0L) {
                    PillButton(
                        text = stringResource(R.string.name_save),
                        onClick = viewModel::save,
                        modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 16.dp)
                    )
                } else {
                    Text(
                        text = "✓ " + stringResource(R.string.name_saved),
                        textAlign = TextAlign.Center,
                        style = TextStyle(fontFamily = CormorantGaramond, fontSize = 17.sp, color = Gold),
                        modifier = Modifier.fillMaxWidth().padding(top = 20.dp)
                    )
                    NoteBlock(note = state.note, onEdit = { editingNote = true })
                }
                ShareButton { ShareCards.birth(it, p, d, letters, person = if (other) state.person.trim() else null) }
                BirthSource(d)
                Spacer(Modifier.height(40.dp))
            }
        }

        if (editingNote) {
            NoteDialog(
                initial = state.note.orEmpty(),
                onSave = { viewModel.saveNote(it); editingNote = false },
                onDismiss = { editingNote = false }
            )
        }

        // La révélation d'une lettre touchée dans le portrait ; toucher l'écran ou retour la referme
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
private fun Header(title: String, onBack: () -> Unit) {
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
        // Taille fixe en dp et espacement serré, comme les autres en-têtes : « UNE AUTRE NAISSANCE »
        // et « LES LETTRES DE MARIE » tiennent sur une ligne (20/11) ; deux lignes pour un prénom long
        // (21/11 : « Marie Christine » perdait « CHRISTINE », coupé sur une deuxième ligne invisible)
        val titleSize = with(LocalDensity.current) { 18.dp.toSp() }
        Text(
            text = title.uppercase(),
            textAlign = TextAlign.Center,
            maxLines = 2,
            style = TextStyle(fontFamily = CormorantGaramond, fontWeight = FontWeight.Medium, fontSize = titleSize, letterSpacing = 0.16.em, color = IvoryLight),
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.padding(horizontal = 21.dp))
    }
}

/** La saisie : la date (sélecteur Material 3, saisie au clavier d'abord) et « après le coucher du soleil ». */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BirthForm(
    title: String,
    other: Boolean,
    person: String,
    onPerson: (String) -> Unit,
    date: LocalDate?,
    afterSunset: Boolean,
    onDate: (LocalDate) -> Unit,
    onSunset: (Boolean) -> Unit,
    onConfirm: () -> Unit,
    onBack: () -> Unit
) {
    var picking by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 22.dp)
    ) {
        Header(title, onBack)
        Text(
            text = stringResource(if (other) R.string.birth_intro_other else R.string.birth_intro),
            textAlign = TextAlign.Center,
            style = TextStyle(fontFamily = CormorantGaramond, fontStyle = FontStyle.Italic, fontSize = 17.sp, lineHeight = 23.sp, color = Ivory.copy(alpha = 0.85f)),
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
        )

        // Un proche : son prénom, facultatif (titre du portrait, journal, partage)
        if (other) {
            OutlinedTextField(
                shape = FieldShape,
                value = person,
                onValueChange = onPerson,
                singleLine = true,
                placeholder = {
                    Text(
                        stringResource(R.string.birth_person_hint),
                        style = TextStyle(fontFamily = CormorantGaramond, fontStyle = FontStyle.Italic, fontSize = 17.sp, color = Ivory.copy(alpha = 0.55f))
                    )
                },
                textStyle = TextStyle(fontFamily = CormorantGaramond, fontSize = 20.sp, color = IvoryLight),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Gold,
                    unfocusedBorderColor = Gold.copy(alpha = 0.35f),
                    cursorColor = Gold
                ),
                modifier = Modifier.fillMaxWidth().padding(top = 20.dp)
            )
            // Le prénom ne change pas les lettres de naissance (21/11 : « Marie » et « Marie Christine » donnaient le même portrait)
            Text(
                text = stringResource(R.string.birth_person_help),
                textAlign = TextAlign.Center,
                style = TextStyle(fontFamily = CormorantGaramond, fontStyle = FontStyle.Italic, fontSize = 15.sp, lineHeight = 20.sp, color = Ivory.copy(alpha = 0.65f)),
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
            )
        }

        // La date : un champ qui ouvre le sélecteur
        Text(
            text = date?.let { longDate(it) } ?: stringResource(if (other) R.string.birth_choose_date_other else R.string.birth_choose_date),
            textAlign = TextAlign.Center,
            style = TextStyle(
                fontFamily = CormorantGaramond,
                fontStyle = if (date == null) FontStyle.Italic else FontStyle.Normal,
                fontSize = 20.sp,
                fontFeatureSettings = "lnum",
                color = if (date == null) Ivory.copy(alpha = 0.6f) else IvoryLight
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 20.dp)
                .clip(FieldShape)
                .background(NightCenter.copy(alpha = 0.55f))
                .border(1.dp, Gold.copy(alpha = 0.4f), FieldShape)
                .clickable { picking = true }
                .padding(vertical = 16.dp)
        )

        // Après le coucher du soleil : le jour hébreu avait déjà commencé
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp)
                .clip(FieldShape)
                .clickable { onSunset(!afterSunset) }
        ) {
            Checkbox(
                checked = afterSunset,
                onCheckedChange = onSunset,
                colors = CheckboxDefaults.colors(checkedColor = Gold, uncheckedColor = Gold.copy(alpha = 0.6f), checkmarkColor = NightEdge)
            )
            Text(
                text = stringResource(if (other) R.string.birth_after_sunset_other else R.string.birth_after_sunset),
                style = TextStyle(fontFamily = CormorantGaramond, fontSize = 18.sp, color = IvoryLight)
            )
        }
        Text(
            text = stringResource(R.string.birth_sunset_help),
            style = TextStyle(fontFamily = CormorantGaramond, fontStyle = FontStyle.Italic, fontSize = 15.sp, lineHeight = 20.sp, color = Ivory.copy(alpha = 0.7f)),
            modifier = Modifier.padding(start = 12.dp, end = 12.dp)
        )
        Text(
            text = stringResource(if (other) R.string.birth_private_other else R.string.birth_private),
            textAlign = TextAlign.Center,
            style = TextStyle(fontFamily = CormorantGaramond, fontStyle = FontStyle.Italic, fontSize = 15.sp, color = Ivory.copy(alpha = 0.6f)),
            modifier = Modifier.fillMaxWidth().padding(top = 20.dp)
        )
        if (date != null) {
            PillButton(
                text = stringResource(if (other) R.string.birth_discover_other else R.string.birth_discover),
                onClick = onConfirm,
                modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 20.dp)
            )
        }
        Spacer(Modifier.height(40.dp))
    }

    if (picking) {
        val today = LocalDate.now()
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = date?.let { it.toEpochDay() * DAY_MS },
            yearRange = 1900..today.year,
            initialDisplayMode = DisplayMode.Input,      // plus simple qu'un calendrier pour remonter des décennies
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis / DAY_MS <= today.toEpochDay()
            }
        )
        DatePickerDialog(
            onDismissRequest = { picking = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { onDate(LocalDate.ofEpochDay(Math.floorDiv(it, DAY_MS))) }
                        picking = false
                    },
                    enabled = pickerState.selectedDateMillis != null
                ) { Text(stringResource(R.string.birth_ok)) }
            },
            dismissButton = {
                TextButton(onClick = { picking = false }) { Text(stringResource(R.string.note_cancel)) }
            }
        ) {
            DatePicker(
                state = pickerState,
                title = {
                    Text(
                        text = stringResource(if (other) R.string.birth_picker_title_other else R.string.birth_picker_title),
                        style = TextStyle(fontFamily = CormorantGaramond, fontSize = 20.sp, color = Gold),
                        modifier = Modifier.padding(start = 24.dp, end = 12.dp, top = 16.dp)
                    )
                },
                headline = null,
                showModeToggle = true
            )
        }
    }
}
