package com.kim.oraclelettres.ui.meditation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import com.kim.oraclelettres.data.model.MeditationAmbiance
import com.kim.oraclelettres.data.model.MeditationRhythm
import com.kim.oraclelettres.ui.components.StarryBackground
import com.kim.oraclelettres.ui.draw.PillButton
import com.kim.oraclelettres.ui.letter.SectionTitle
import com.kim.oraclelettres.ui.letter.bodyStyle
import com.kim.oraclelettres.ui.theme.CormorantGaramond
import com.kim.oraclelettres.ui.theme.FrankRuhlLibre
import com.kim.oraclelettres.ui.theme.Gold
import com.kim.oraclelettres.ui.theme.GoldBrush
import com.kim.oraclelettres.ui.theme.Ivory
import com.kim.oraclelettres.ui.theme.IvoryLight
import com.kim.oraclelettres.ui.theme.NightCenter
import com.kim.oraclelettres.ui.theme.NightEdge

/** La préparation de la méditation : lettre, durée, rythme, réglages, guide, puis « Commencer ». */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MeditationPrepScreen(
    onBack: () -> Unit,
    onStart: (letterId: Int, minutes: Int, rhythm: MeditationRhythm) -> Unit,
    viewModel: MeditationPrepViewModel = viewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val sound by viewModel.sound.collectAsStateWithLifecycle()
    val vibration by viewModel.vibration.collectAsStateWithLifecycle()
    val showTime by viewModel.showTime.collectAsStateWithLifecycle()
    val ambiance by viewModel.ambiance.collectAsStateWithLifecycle()
    var picking by rememberSaveable { mutableStateOf(false) }

    StarryBackground {
        val letter = state.letter ?: return@StarryBackground
        val letterSize = with(LocalDensity.current) { 110.dp.toSp() }
        val backLabel = stringResource(R.string.back)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
        ) {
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
                    text = stringResource(R.string.meditate_title).uppercase(),
                    textAlign = TextAlign.Center,
                    style = TextStyle(
                        fontFamily = CormorantGaramond,
                        fontWeight = FontWeight.Medium,
                        fontSize = 18.sp,
                        letterSpacing = 0.3.em,
                        color = IvoryLight
                    ),
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.padding(horizontal = 21.dp))
            }

            // La lettre : toucher la lettre ou « Changer de lettre » ouvre la grille des 22
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp)
                    .clickable { picking = true }
            ) {
                Text(
                    text = letter.char,
                    style = TextStyle(
                        brush = GoldBrush,
                        fontFamily = FrankRuhlLibre,
                        fontWeight = FontWeight.Bold,
                        fontSize = letterSize,
                        lineHeight = letterSize
                    )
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
                Text(
                    text = stringResource(R.string.meditate_change_letter),
                    style = TextStyle(fontFamily = CormorantGaramond, fontSize = 16.sp, color = Gold),
                    modifier = Modifier.padding(top = 6.dp, bottom = 4.dp)
                )
            }

            // Durée
            SectionTitle(stringResource(R.string.meditate_duration))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                MEDITATION_DURATIONS.forEach { m ->
                    Choice(
                        text = stringResource(R.string.meditate_minutes, m),
                        selected = state.minutes == m,
                        onClick = { viewModel.selectMinutes(m) }
                    )
                }
            }

            // Rythme
            SectionTitle(stringResource(R.string.meditate_rhythm))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                MeditationRhythm.entries.forEach { rhythm ->
                    RhythmRow(rhythm, selected = state.rhythm == rhythm) { viewModel.selectRhythm(rhythm) }
                }
            }
            if (state.rhythm == MeditationRhythm.COHERENCE) {
                Text(
                    text = stringResource(R.string.rhythm_coherence_note),
                    style = bodyStyle().copy(fontStyle = FontStyle.Italic, fontSize = 17.sp, lineHeight = 23.sp, fontFeatureSettings = "lnum"),
                    modifier = Modifier.padding(top = 10.dp)
                )
            }

            // Réglages (iront aussi dans l'écran Réglages, étape 9)
            SectionTitle(stringResource(R.string.meditate_options))
            ToggleRow(stringResource(R.string.meditate_sound), sound, viewModel::setSound)
            Text(
                text = stringResource(R.string.meditate_ambiance),
                style = bodyStyle().copy(fontSize = 18.sp),
                modifier = Modifier.padding(top = 6.dp, bottom = 6.dp)
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                MeditationAmbiance.entries.forEach { a ->
                    Choice(text = stringResource(a.label), selected = ambiance == a, onClick = { viewModel.setAmbiance(a) })
                }
            }
            Spacer(Modifier.height(8.dp))
            ToggleRow(stringResource(R.string.meditate_vibration), vibration, viewModel::setVibration)
            ToggleRow(stringResource(R.string.meditate_show_time), showTime, viewModel::setShowTime)

            // Le petit guide de la lettre
            SectionTitle(stringResource(R.string.section_meditation))
            Text(
                text = Language.quote(letter.meditation.intention),
                style = bodyStyle().copy(fontStyle = FontStyle.Italic, color = IvoryLight)
            )
            Spacer(Modifier.height(8.dp))
            Text(text = letter.meditation.guide, style = bodyStyle())

            PillButton(
                text = stringResource(R.string.meditate_start),
                onClick = { onStart(letter.id, state.minutes, state.rhythm) },
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(top = 32.dp)
            )
            Spacer(Modifier.height(40.dp))
        }

        if (picking) {
            LetterPickerDialog(
                letters = state.letters,
                selected = letter,
                onPick = { viewModel.selectLetter(it); picking = false },
                onDismiss = { picking = false }
            )
        }
    }
}

@Composable
private fun Choice(text: String, selected: Boolean, onClick: () -> Unit) {
    Text(
        text = text,
        style = TextStyle(
            fontFamily = CormorantGaramond,
            fontSize = 17.sp,
            fontFeatureSettings = "lnum",
            color = if (selected) NightEdge else Ivory
        ),
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) Gold else NightCenter.copy(alpha = 0.5f))
            .border(1.dp, Gold.copy(alpha = if (selected) 1f else 0.35f), RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 6.dp)
    )
}

/** Un rythme : son nom et ses temps, dans un cadre doré quand il est choisi. */
@Composable
private fun RhythmRow(rhythm: MeditationRhythm, selected: Boolean, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(NightCenter.copy(alpha = if (selected) 0.85f else 0.4f))
            .border(1.dp, Gold.copy(alpha = if (selected) 0.8f else 0.2f), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Text(
            text = stringResource(rhythm.label),
            style = TextStyle(
                fontFamily = CormorantGaramond,
                fontWeight = FontWeight.Medium,
                fontSize = 18.sp,
                color = if (selected) IvoryLight else Ivory.copy(alpha = 0.8f)
            )
        )
        Text(
            text = stringResource(rhythm.detail),
            style = TextStyle(
                fontFamily = CormorantGaramond,
                fontSize = 15.sp,
                fontFeatureSettings = "lnum",
                color = if (selected) Gold else Ivory.copy(alpha = 0.6f)
            )
        )
    }
}

/** Une ligne avec un interrupteur doré (sert aussi aux réglages). */
@Composable
fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onChange(!checked) }
            .padding(vertical = 2.dp)
    ) {
        Text(text = label, style = bodyStyle().copy(fontSize = 18.sp), modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = NightEdge,
                checkedTrackColor = Gold,
                uncheckedThumbColor = Ivory.copy(alpha = 0.7f),
                uncheckedTrackColor = NightCenter,
                uncheckedBorderColor = Gold.copy(alpha = 0.4f)
            )
        )
    }
}

/** La grille des 22 lettres, pour méditer avec celle de son choix. */
@Composable
private fun LetterPickerDialog(
    letters: List<Letter>,
    selected: Letter,
    onPick: (Letter) -> Unit,
    onDismiss: () -> Unit
) {
    val size = with(LocalDensity.current) { 30.dp.toSp() }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(R.string.meditate_pick_letter),
                style = TextStyle(fontFamily = CormorantGaramond, fontSize = 22.sp, color = Gold)
            )
        },
        text = {
            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.heightIn(max = 460.dp)
            ) {
                items(letters, key = { it.id }) { l ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .border(
                                1.dp,
                                Gold.copy(alpha = if (l.id == selected.id) 0.9f else 0.2f),
                                RoundedCornerShape(12.dp)
                            )
                            .clickable { onPick(l) }
                            .padding(vertical = 6.dp)
                    ) {
                        Text(
                            text = l.char,
                            style = TextStyle(
                                brush = GoldBrush,
                                fontFamily = FrankRuhlLibre,
                                fontWeight = FontWeight.Bold,
                                fontSize = size,
                                lineHeight = size
                            )
                        )
                        Text(
                            text = l.name,
                            maxLines = 1,
                            style = TextStyle(fontFamily = CormorantGaramond, fontSize = 12.sp, color = Ivory)
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.note_cancel)) }
        },
        containerColor = NightCenter
    )
}
