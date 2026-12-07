package com.kim.oraclelettres.ui.birth

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import com.kim.oraclelettres.data.model.BirthCalculator
import com.kim.oraclelettres.data.model.BirthData
import com.kim.oraclelettres.data.model.BirthPortrait
import com.kim.oraclelettres.data.model.HebrewDate
import com.kim.oraclelettres.data.model.Letter
import com.kim.oraclelettres.data.model.NameTranscriber
import com.kim.oraclelettres.data.model.NameTranscription
import com.kim.oraclelettres.ui.letter.bodyStyle
import com.kim.oraclelettres.ui.theme.CormorantGaramond
import com.kim.oraclelettres.ui.theme.FrankRuhlLibre
import com.kim.oraclelettres.ui.theme.Gold
import com.kim.oraclelettres.ui.theme.GoldBrush
import com.kim.oraclelettres.ui.theme.Ivory
import com.kim.oraclelettres.ui.theme.IvoryLight
import com.kim.oraclelettres.ui.theme.NightCenter
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/** « 1er janvier 2000 », « 3 mars 2027 » ; en anglais « January 1, 2000 ». */
fun longDate(date: LocalDate): String {
    if (!Language.isFrench) return date.format(DateTimeFormatter.ofPattern("MMMM d, yyyy", Locale.ENGLISH))
    val rest = date.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.FRENCH))
    return (if (date.dayOfMonth == 1) "1er" else date.dayOfMonth.toString()) + " " + rest
}

/** « כ״ג בטבת ה׳תש״ס » : le jour en lettres, « en » (ב) et le mois, l'année. */
fun hebrewDateText(h: HebrewDate, data: BirthData): String =
    "${BirthCalculator.hebrewNumber(h.day)} ב${BirthCalculator.monthNames(h.month, h.year, data).first} ${BirthCalculator.hebrewYear(h.year)}"

/** « 23 Tevet 5760 » */
fun hebrewDateFrench(h: HebrewDate, data: BirthData): String =
    "${h.day} ${BirthCalculator.monthNames(h.month, h.year, data).second} ${h.year}"

/** « La parole » → « la parole » (pour « Votre don : la parole »). */
private fun lowerFirst(s: String) = s.replaceFirstChar { it.lowercase() }

/**
 * Le portrait de naissance : la lettre du mois, la lettre du jour, la date hébraïque, le prochain anniversaire.
 * Sert à l'écran « Ma naissance » et au détail du journal.
 */
@Composable
fun ColumnScope.BirthCards(
    portrait: BirthPortrait,
    birth: LocalDate,
    afterSunset: Boolean,
    data: BirthData,
    letters: List<Letter>,
    onLetterTap: ((Letter) -> Unit)?,
    other: Boolean = false,  // la naissance d'une autre personne : « ton mois », « ton don »…
    name: NameTranscription? = null   // son prénom en lettres hébraïques, s'il est donné (21/11)
) {
    val monthLetter = letters.firstOrNull { it.id == portrait.month.letter }
    val dayLetter = letters.firstOrNull { it.id == portrait.day.letter }
    val monthName = BirthCalculator.monthNames(portrait.hebrew.month, portrait.hebrew.year, data)

    // 1. La lettre du mois, mise en avant
    BirthCard {
        CardLabel(stringResource(if (other) R.string.birth_month_title_other else R.string.birth_month_title))
        if (monthLetter != null) BigLetter(monthLetter, 84, onLetterTap)
        Line("${monthName.second} · ${monthName.first} · ${portrait.month.period}")
        Line(stringResource(R.string.birth_sign, portrait.month.sign))
        Highlight(stringResource(if (other) R.string.birth_gift_other else R.string.birth_gift, lowerFirst(portrait.month.gift)))
        Body(portrait.month.giftText)
    }

    // 2. La lettre du jour
    BirthCard {
        CardLabel(stringResource(if (other) R.string.birth_day_title_other else R.string.birth_day_title))
        if (dayLetter != null) BigLetter(dayLetter, 64, onLetterTap)
        Line("${portrait.day.name} · ${portrait.day.hebrewDay}")
        Highlight(stringResource(if (other) R.string.birth_path_other else R.string.birth_path, portrait.day.path[0], portrait.day.path[1]))
        Body(portrait.day.pathText)
    }

    // 2 bis. Une autre personne : son prénom en lettres hébraïques (la date seule donne les lettres de naissance)
    if (name != null && name.letters.isNotEmpty()) {
        val nameLetters = name.letters.mapNotNull { id -> letters.firstOrNull { it.id == id } }
        BirthCard {
            CardLabel(stringResource(R.string.birth_name_title_other))
            name.parts.filter { it.entry?.biblical == true }.forEach { part ->
                Line(stringResource(R.string.name_biblical_part, part.input))
                part.entry?.translit?.let { Highlight(it) }
                part.entry?.meaning?.let { Small(Language.quote(it)) }
            }
            val size = with(LocalDensity.current) { 44.dp.toSp() }
            Text(
                text = name.hebrew,
                textAlign = TextAlign.Center,
                style = TextStyle(brush = GoldBrush, fontFamily = FrankRuhlLibre, fontWeight = FontWeight.Bold, fontSize = size, lineHeight = size * 1.15f),
                modifier = Modifier.padding(top = 8.dp)
            )
            Line(nameLetters.joinToString(" · ") { it.name })
            Highlight(stringResource(R.string.birth_name_value_other, nameLetters.sumOf { it.value }))
        }
    }

    // 3. La date de naissance hébraïque, en lettres
    BirthCard {
        CardLabel(stringResource(if (other) R.string.birth_date_title_other else R.string.birth_date_title))
        Text(
            text = hebrewDateText(portrait.hebrew, data),
            textAlign = TextAlign.Center,
            style = TextStyle(brush = GoldBrush, fontFamily = FrankRuhlLibre, fontWeight = FontWeight.Bold, fontSize = 34.sp),
            modifier = Modifier.padding(top = 4.dp)
        )
        Line(hebrewDateFrench(portrait.hebrew, data))
        Small(
            if (afterSunset) stringResource(R.string.birth_civil_evening, longDate(birth))
            else stringResource(R.string.birth_civil, longDate(birth))
        )
    }

    // 4. Le prochain anniversaire hébreu
    BirthCard {
        CardLabel(stringResource(if (other) R.string.birth_anniversary_title_other else R.string.birth_anniversary_title))
        Highlight(
            if (portrait.nextAnniversary == LocalDate.now()) stringResource(if (other) R.string.birth_anniversary_today_other else R.string.birth_anniversary_today)
            else stringResource(if (other) R.string.birth_anniversary_next_other else R.string.birth_anniversary_next, longDate(portrait.nextAnniversary))
        )
        Small(hebrewDateFrench(portrait.nextAnniversaryHebrew, data))
    }
}

/** La source, en petit, sous le portrait. */
@Composable
fun ColumnScope.BirthSource(data: BirthData) {
    Text(
        text = data.source + "\n" + data.note,
        textAlign = TextAlign.Center,
        style = TextStyle(fontFamily = CormorantGaramond, fontStyle = FontStyle.Italic, fontSize = 14.sp, lineHeight = 19.sp, color = Ivory.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth().padding(top = 28.dp)
    )
}

@Composable
private fun ColumnScope.BirthCard(content: @Composable ColumnScope.() -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 16.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(NightCenter.copy(alpha = 0.55f))
            .border(1.dp, Gold.copy(alpha = 0.3f), RoundedCornerShape(18.dp))
            .padding(horizontal = 18.dp, vertical = 16.dp),
        content = content
    )
}

@Composable
private fun CardLabel(text: String) {
    Text(
        text = text.uppercase(),
        textAlign = TextAlign.Center,
        style = TextStyle(fontFamily = CormorantGaramond, fontWeight = FontWeight.Medium, fontSize = 15.sp, letterSpacing = 0.25.em, color = Gold)
    )
}

/** La lettre en grand, son nom dessous ; la toucher ouvre sa révélation. */
@Composable
private fun BigLetter(letter: Letter, sizeDp: Int, onTap: ((Letter) -> Unit)?) {
    val size = with(LocalDensity.current) { sizeDp.dp.toSp() }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .padding(top = 6.dp)
            .clip(RoundedCornerShape(16.dp))
            .let { if (onTap != null) it.clickable { onTap(letter) } else it }
            .padding(horizontal = 16.dp)
    ) {
        HaloLetter(
            text = letter.char,
            style = TextStyle(brush = GoldBrush, fontFamily = FrankRuhlLibre, fontWeight = FontWeight.Bold, fontSize = size, lineHeight = size * 1.1f),
            group = letter.group,
            blur = (sizeDp / 8).dp
        )
        Text(
            text = letter.name.uppercase(),
            style = TextStyle(fontFamily = CormorantGaramond, fontSize = 17.sp, letterSpacing = 0.35.em, color = IvoryLight)
        )
    }
}

@Composable
private fun Line(text: String) {
    Text(
        text = text,
        textAlign = TextAlign.Center,
        style = TextStyle(fontFamily = CormorantGaramond, fontSize = 18.sp, fontFeatureSettings = "lnum", color = IvoryLight),
        modifier = Modifier.padding(top = 4.dp)
    )
}

@Composable
private fun Highlight(text: String) {
    Text(
        text = text,
        textAlign = TextAlign.Center,
        style = TextStyle(fontFamily = CormorantGaramond, fontWeight = FontWeight.Medium, fontSize = 20.sp, fontFeatureSettings = "lnum", color = Gold),
        modifier = Modifier.padding(top = 10.dp)
    )
}

@Composable
private fun Body(text: String) {
    Text(text = text, style = bodyStyle(), modifier = Modifier.padding(top = 8.dp))
}

@Composable
private fun Small(text: String) {
    Text(
        text = text,
        textAlign = TextAlign.Center,
        style = TextStyle(fontFamily = CormorantGaramond, fontStyle = FontStyle.Italic, fontSize = 16.sp, fontFeatureSettings = "lnum", color = Ivory.copy(alpha = 0.75f)),
        modifier = Modifier.padding(top = 4.dp)
    )
}
