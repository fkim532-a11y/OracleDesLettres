package com.kim.oraclelettres.ui.settings

import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.OutlinedTextField
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.AlertDialog
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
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
import com.kim.oraclelettres.ui.journal.FilterPill
import com.kim.oraclelettres.ui.birth.longDate
import com.kim.oraclelettres.ui.components.StarryBackground
import com.kim.oraclelettres.ui.letter.bodyStyle
import com.kim.oraclelettres.ui.meditation.ToggleRow
import com.kim.oraclelettres.ui.theme.CormorantGaramond
import com.kim.oraclelettres.ui.theme.Gold
import com.kim.oraclelettres.ui.theme.Ivory
import com.kim.oraclelettres.ui.theme.IvoryLight
import com.kim.oraclelettres.ui.theme.NightCenter
import com.kim.oraclelettres.ui.theme.NightEdge

/** Les champs de saisie : bords arrondis (22/11, le rectangle d'Android « n'était pas très joli »). */
private val FieldShape = RoundedCornerShape(16.dp)

/**
 * Réglages : la date de naissance, les rappels, le démarrage, la méditation.
 * La langue viendra avec la version anglaise (étape 11).
 */
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onBirth: (edit: Boolean) -> Unit,
    onWelcomeTest: (() -> Unit)? = null,   // version de test seulement
    viewModel: SettingsViewModel = viewModel()
) {
    val birth by viewModel.birth.collectAsStateWithLifecycle()
    val skipStartup by viewModel.skipStartup.collectAsStateWithLifecycle()
    val startupThunder by viewModel.startupThunder.collectAsStateWithLifecycle()
    val backgroundMusic by viewModel.backgroundMusic.collectAsStateWithLifecycle()
    val revealMusic by viewModel.revealMusic.collectAsStateWithLifecycle()
    val sound by viewModel.sound.collectAsStateWithLifecycle()
    val vibration by viewModel.vibration.collectAsStateWithLifecycle()
    val showTime by viewModel.showTime.collectAsStateWithLifecycle()
    val userName by viewModel.userName.collectAsStateWithLifecycle()
    val dailyReminder by viewModel.dailyReminder.collectAsStateWithLifecycle()
    val dailyReminderTime by viewModel.dailyReminderTime.collectAsStateWithLifecycle()
    var confirmClear by rememberSaveable { mutableStateOf(false) }
    val coherenceReminder by viewModel.coherenceReminder.collectAsStateWithLifecycle()
    val birthdayReminder by viewModel.birthdayReminder.collectAsStateWithLifecycle()
    val nextBirthday by viewModel.nextBirthday.collectAsStateWithLifecycle()
    val coherenceTimes by viewModel.coherenceTimes.collectAsStateWithLifecycle()
    // L'heure qu'on change : -1 aucune, 0 la lettre du jour, 1 à 3 la cohérence cardiaque
    var pickingTime by rememberSaveable { mutableIntStateOf(-1) }

    // Les notifications : permission demandée au moment où l'on allume un rappel (Android 13 et plus)
    val context = LocalContext.current
    var denied by rememberSaveable { mutableStateOf(false) }
    var asking by rememberSaveable { mutableStateOf("") }   // le rappel qui attend la permission
    val askPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        denied = !granted
        if (granted) {
            when (asking) {
                DAILY -> viewModel.setDailyReminder(true)
                COHERENCE -> viewModel.setCoherenceReminder(true)
                else -> viewModel.setBirthdayReminder(true)
            }
        }
    }
    fun enable(which: String, on: Boolean) {
        if (on && Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            asking = which
            askPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            denied = false
            when (which) {
                DAILY -> viewModel.setDailyReminder(on)
                COHERENCE -> viewModel.setCoherenceReminder(on)
                else -> viewModel.setBirthdayReminder(on)
            }
        }
    }
    val blocked = denied ||
        ((dailyReminder || coherenceReminder || (birthdayReminder && birth != null)) && !NotificationManagerCompat.from(context).areNotificationsEnabled())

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

            // Langue (étape 11, 21/11) : en premier, c'est le premier réglage à faire
            Section(stringResource(R.string.settings_language))
            if (Language.canSwitch) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 6.dp)) {
                    FilterPill(stringResource(R.string.language_french), Language.isFrench) {
                        if (!Language.isFrench) Language.set(context, "fr")
                    }
                    FilterPill(stringResource(R.string.language_english), !Language.isFrench) {
                        if (Language.isFrench) Language.set(context, "en")
                    }
                }
            } else {
                Note(stringResource(R.string.settings_language_auto))
            }

            // Votre prénom : il signe les partages
            Section(stringResource(R.string.settings_user_name))
            userName?.let { name ->
                OutlinedTextField(
                    shape = FieldShape,
                    value = name,
                    onValueChange = { viewModel.setUserName(it.take(40)) },
                    singleLine = true,
                    placeholder = { Text(stringResource(R.string.settings_user_name_hint), style = bodyStyle().copy(color = Ivory.copy(alpha = 0.45f))) },
                    textStyle = bodyStyle().copy(fontSize = 18.sp),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Gold,
                        unfocusedBorderColor = Gold.copy(alpha = 0.4f),
                        cursorColor = Gold
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                if (name.isNotBlank()) Note(stringResource(R.string.settings_user_name_note, name.trim()))
            }

            // Ma date de naissance
            Section(stringResource(R.string.settings_birth))
            val b = birth
            Text(
                text = when {
                    b == null -> stringResource(R.string.settings_birth_none)
                    b.second -> stringResource(R.string.settings_birth_evening, longDate(b.first))
                    else -> longDate(b.first)
                },
                style = bodyStyle().copy(fontSize = 18.sp, fontFeatureSettings = "lnum")
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
                if (b == null) {
                    LinkText(stringResource(R.string.settings_birth_give)) { onBirth(false) }
                } else {
                    LinkText(stringResource(R.string.settings_birth_edit)) { onBirth(true) }
                    LinkText(stringResource(R.string.settings_birth_clear)) { confirmClear = true }
                }
            }
            Note(stringResource(R.string.birth_private))

            // Rappels
            Section(stringResource(R.string.settings_reminders))
            ToggleRow(stringResource(R.string.settings_daily_reminder), dailyReminder) { enable(DAILY, it) }
            if (dailyReminder) {
                LinkText(stringResource(R.string.settings_at, hourText(dailyReminderTime))) { pickingTime = 0 }
            }
            ToggleRow(stringResource(R.string.settings_coherence_reminder), coherenceReminder) { enable(COHERENCE, it) }
            if (coherenceReminder) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    coherenceTimes.forEachIndexed { i, minutes ->
                        if (i > 0) Text("·", style = TextStyle(fontSize = 17.sp, color = Ivory.copy(alpha = 0.6f)))
                        LinkText((if (i == 0) stringResource(R.string.settings_at, "") else "") + hourText(minutes)) { pickingTime = i + 1 }
                    }
                }
            }
            Note(stringResource(R.string.rhythm_coherence_note))
            // L'anniversaire hébreu : seulement si la date est donnée
            if (birth != null) {
                ToggleRow(stringResource(R.string.settings_birthday_reminder), birthdayReminder) { enable(BIRTHDAY, it) }
                nextBirthday?.let { Note(stringResource(R.string.settings_birthday_next, longDate(it))) }
            }
            if (blocked) Note(stringResource(R.string.settings_notifications_blocked))

            // Démarrage
            Section(stringResource(R.string.settings_startup))
            ToggleRow(stringResource(R.string.settings_skip_startup), skipStartup) { viewModel.setSkipStartup(it) }
            Note(stringResource(R.string.settings_skip_startup_help))
            ToggleRow(stringResource(R.string.settings_startup_thunder), startupThunder) { viewModel.setStartupThunder(it) }
            Note(stringResource(R.string.settings_startup_thunder_help))
            ToggleRow(stringResource(R.string.settings_background_music), backgroundMusic) { viewModel.setBackgroundMusic(it) }
            Note(stringResource(R.string.settings_background_music_help))
            ToggleRow(stringResource(R.string.settings_reveal_music), revealMusic) { viewModel.setRevealMusic(it) }
            Note(stringResource(R.string.settings_reveal_music_help))

            // Méditation
            Section(stringResource(R.string.settings_meditation))
            ToggleRow(stringResource(R.string.meditate_sound), sound) { viewModel.setSound(it) }
            ToggleRow(stringResource(R.string.meditate_vibration), vibration) { viewModel.setVibration(it) }
            ToggleRow(stringResource(R.string.meditate_show_time), showTime) { viewModel.setShowTime(it) }

            onWelcomeTest?.let {
                Text(
                    text = "Revoir la bienvenue (essai)",
                    style = TextStyle(fontFamily = CormorantGaramond, fontSize = 14.sp, color = Ivory.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .clickable(onClick = it)
                        .padding(16.dp)
                )
            }
            Spacer(Modifier.height(40.dp))
        }
    }

    if (pickingTime >= 0) {
        val slot = pickingTime
        TimeDialog(
            minutes = if (slot == 0) dailyReminderTime else coherenceTimes[slot - 1],
            onPick = {
                if (slot == 0) viewModel.setDailyReminderTime(it) else viewModel.setCoherenceTime(slot - 1, it)
                pickingTime = -1
            },
            onDismiss = { pickingTime = -1 }
        )
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            containerColor = NightCenter,
            title = { Text(stringResource(R.string.settings_birth_clear_title), style = TextStyle(fontFamily = CormorantGaramond, fontSize = 22.sp, color = Gold)) },
            text = { Text(stringResource(R.string.settings_birth_clear_text), style = bodyStyle()) },
            confirmButton = {
                TextButton(onClick = { viewModel.clearBirth(); confirmClear = false }) {
                    Text(stringResource(R.string.settings_birth_clear_ok), style = TextStyle(fontFamily = CormorantGaramond, fontSize = 18.sp, color = Gold))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) {
                    Text(stringResource(R.string.note_cancel), style = TextStyle(fontFamily = CormorantGaramond, fontSize = 18.sp, color = Ivory))
                }
            }
        )
    }
}

private const val DAILY = "daily"
private const val COHERENCE = "coherence"
private const val BIRTHDAY = "birthday"

/** « 9 h 00 » */
/** « 18 h 00 » ; en anglais « 6:00 PM ». */
fun hourText(minutes: Int): String {
    val h = minutes / 60
    val m = minutes % 60
    if (Language.isFrench) return "%d h %02d".format(h, m)
    return "%d:%02d %s".format(if (h % 12 == 0) 12 else h % 12, m, if (h < 12) "AM" else "PM")
}

/**
 * Le choix d'une heure (26/11) : l'heure en grand, une flèche au-dessus et au-dessous de chaque
 * nombre ; minutes de 5 en 5 ; appui long = défile vite. (Le cadran Material 3 ne plaisait pas.)
 */
@Composable
private fun TimeDialog(minutes: Int, onPick: (Int) -> Unit, onDismiss: () -> Unit) {
    var hour by rememberSaveable { mutableIntStateOf(minutes / 60) }
    var minute by rememberSaveable { mutableIntStateOf(minutes % 60) }
    val digits = TextStyle(
        fontFamily = CormorantGaramond, fontSize = 64.sp, color = Gold,
        fontFeatureSettings = "lnum"   // chiffres à la hauteur des capitales
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NightCenter,
        text = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
            ) {
                StepColumn(
                    text = "%02d".format(hour), style = digits,
                    onUp = { hour = (hour + 1) % 24 },
                    onDown = { hour = (hour + 23) % 24 }
                )
                Text(":", style = digits, modifier = Modifier.padding(horizontal = 14.dp))
                StepColumn(
                    text = "%02d".format(minute), style = digits,
                    onUp = { minute = (minute / 5 + 1) * 5 % 60 },
                    onDown = { minute = ((minute + 4) / 5 - 1 + 12) % 12 * 5 }
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onPick(hour * 60 + minute) }) {
                Text(stringResource(R.string.birth_ok), style = TextStyle(fontFamily = CormorantGaramond, fontSize = 18.sp, color = Gold))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.note_cancel), style = TextStyle(fontFamily = CormorantGaramond, fontSize = 18.sp, color = Ivory))
            }
        }
    )
}

/** Un nombre entre ses deux flèches. */
@Composable
private fun StepColumn(text: String, style: TextStyle, onUp: () -> Unit, onDown: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        StepArrow(up = true, label = stringResource(R.string.time_increase), onStep = onUp)
        Text(text, style = style, modifier = Modifier.padding(vertical = 6.dp))
        StepArrow(up = false, label = stringResource(R.string.time_decrease), onStep = onDown)
    }
}

/** Une flèche dans une pastille à contour doré : un pas au toucher, puis vite tant qu'on appuie. */
@Composable
private fun StepArrow(up: Boolean, label: String, onStep: () -> Unit) {
    val step by rememberUpdatedState(onStep)
    val scope = rememberCoroutineScope()
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(width = 68.dp, height = 46.dp)
            .clip(RoundedCornerShape(50))
            .border(1.dp, Gold.copy(alpha = 0.55f), RoundedCornerShape(50))
            .semantics { contentDescription = label }
            .pointerInput(Unit) {
                detectTapGestures(onPress = {
                    step()
                    val repeat = scope.launch {
                        delay(450)
                        while (true) { step(); delay(110) }
                    }
                    tryAwaitRelease()
                    repeat.cancel()
                })
            }
    ) {
        Canvas(Modifier.size(width = 22.dp, height = 12.dp)) {
            val w = size.width
            val h = size.height
            val path = Path().apply {
                if (up) { moveTo(0f, h); lineTo(w / 2, 0f); lineTo(w, h) }
                else { moveTo(0f, 0f); lineTo(w / 2, h); lineTo(w, 0f) }
            }
            drawPath(path, Gold, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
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
            text = stringResource(R.string.menu_settings).uppercase(),
            textAlign = TextAlign.Center,
            style = TextStyle(fontFamily = CormorantGaramond, fontWeight = FontWeight.Medium, fontSize = 18.sp, letterSpacing = 0.3.em, color = IvoryLight),
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.padding(horizontal = 21.dp))
    }
}

/** Titre d'une partie : petites capitales dorées. */
@Composable
private fun Section(text: String) {
    Text(
        text = text.uppercase(),
        style = TextStyle(fontFamily = CormorantGaramond, fontWeight = FontWeight.Medium, fontSize = 15.sp, letterSpacing = 0.25.em, color = Gold),
        modifier = Modifier.padding(top = 28.dp, bottom = 8.dp)
    )
}

@Composable
private fun LinkText(text: String, onClick: () -> Unit) {
    Text(
        text = text,
        style = TextStyle(fontFamily = CormorantGaramond, fontSize = 17.sp, fontFeatureSettings = "lnum", color = Gold),
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 6.dp)
    )
}

@Composable
private fun Note(text: String) {
    Text(
        text = text,
        style = TextStyle(fontFamily = CormorantGaramond, fontStyle = FontStyle.Italic, fontSize = 15.sp, lineHeight = 20.sp, fontFeatureSettings = "lnum", color = Ivory.copy(alpha = 0.65f)),
        modifier = Modifier.fillMaxWidth().padding(top = 2.dp)
    )
}
