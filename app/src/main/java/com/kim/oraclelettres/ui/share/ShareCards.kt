package com.kim.oraclelettres.ui.share

import android.content.Context
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import com.kim.oraclelettres.R
import com.kim.oraclelettres.data.Language
import com.kim.oraclelettres.data.NameRepository
import com.kim.oraclelettres.data.model.BirthCalculator
import com.kim.oraclelettres.data.model.BirthData
import com.kim.oraclelettres.data.model.BirthPortrait
import com.kim.oraclelettres.ui.birth.longDate
import com.kim.oraclelettres.ui.birth.hebrewDateFrench
import java.time.LocalDate
import com.kim.oraclelettres.data.model.DrawTheme
import com.kim.oraclelettres.data.model.Letter
import com.kim.oraclelettres.data.model.NameTranscriber
import com.kim.oraclelettres.data.model.NameView
import com.kim.oraclelettres.data.model.Root
import com.kim.oraclelettres.data.model.RootFinder
import com.kim.oraclelettres.data.model.RootMatch
import com.kim.oraclelettres.ui.draw.PillButton
import com.kim.oraclelettres.ui.gallery.accent
import com.kim.oraclelettres.ui.name.nameLetters
import kotlinx.coroutines.launch

/**
 * Les partages de chaque tirage : l'image (modèle B) et, dessous, la lecture en entier.
 * Seuls des textes déjà dans l'application, rien d'inventé.
 */
object ShareCards {

    private fun quoted(s: String) = Language.quote(s, nbsp = true)

    /** Une racine dans le texte partagé : le mot, son sens, et le message de l'oracle (07/12). */
    private fun rootText(r: Root) =
        "${RootFinder.withFinalForm(r.root)} ${quoted(r.meaning)}" + if (r.message.isNotBlank()) "\n${r.message}" else ""

    private fun letterLine(context: Context, l: Letter) =
        context.getString(R.string.share_letter_line, l.pictogram, l.value)

    /** « ה Hé, l'homme aux bras levés » */
    private fun letterTitle(l: Letter) = "${l.char} ${l.name}, ${l.pictogram.replaceFirstChar { it.lowercase() }}"

    /** Le titre et le texte du thème choisi (le message pour « Message général »). */
    private fun themeText(context: Context, l: Letter, theme: DrawTheme): Pair<String?, String> = when (theme) {
        DrawTheme.GENERAL -> null to l.message
        DrawTheme.LOVE -> context.getString(R.string.theme_love) to l.themes.love
        DrawTheme.WORK -> context.getString(R.string.theme_work) to l.themes.work
        DrawTheme.WELLBEING -> context.getString(R.string.theme_wellbeing) to l.themes.wellbeing
        DrawTheme.SPIRITUAL -> context.getString(R.string.theme_spiritual) to l.themes.spiritual
    }

    /** La lettre du jour : le symbolisme, puis le message ou le texte du thème, puis la question. */
    fun daily(context: Context, l: Letter, theme: DrawTheme): ShareCard {
        val (label, text) = themeText(context, l, theme)
        return ShareCard(
            hebrew = l.char, title = l.name.uppercase(), subtitle = letterLine(context, l),
            symbolRes = l.symbolRes, quote = l.question, caption = context.getString(R.string.share_daily),
            glow = l.group.accent().toArgb(),
            body = listOf(
                context.getString(R.string.share_daily) + Language.colon + letterTitle(l),
                l.symbolism, text, quoted(l.question)
            ).joinToString("\n\n"),
            signed = true, themeLabel = label
        )
    }

    /** Une lettre de la galerie : le symbolisme, le guide de méditation, la question (le message reste aux tirages). */
    fun letter(context: Context, l: Letter) = ShareCard(
        hebrew = l.char, title = l.name.uppercase(), subtitle = letterLine(context, l),
        symbolRes = l.symbolRes, quote = l.question, glow = l.group.accent().toArgb(),
        body = listOf(letterTitle(l), l.symbolism, l.meditation.guide, quoted(l.question)).joinToString("\n\n")
    )

    /** Le pectoral : la racine, son sens s'il y en a un, puis chaque lettre selon sa position. */
    fun root(context: Context, letters: List<Letter>, roots: List<Root>, theme: DrawTheme): ShareCard {
        val word = RootFinder.withFinalForm(letters.joinToString("") { it.char })
        val value = letters.sumOf { it.value }
        val match = RootFinder.find(roots, letters.map { it.id })
        val rootLine = when (match) {
            is RootMatch.Exact -> rootText(match.root)
            is RootMatch.Hidden -> context.getString(R.string.root_hidden) + "\n" +
                match.roots.joinToString("\n\n") { rootText(it) }
            RootMatch.None -> null
        }
        val positions = listOf(R.string.root_pos_1, R.string.root_pos_2, R.string.root_pos_3)
        val blocks = letters.mapIndexed { i, l ->
            "${i + 1}. ${context.getString(positions[i])} — ${l.char} ${l.name} (${l.keywords.joinToString(", ")})\n" +
                themeText(context, l, theme).second
        }
        return ShareCard(
            hebrew = word,
            title = letters.joinToString(" · ") { it.name.uppercase() },
            subtitle = context.getString(R.string.share_value, value),
            quote = (match as? RootMatch.Exact)?.root?.meaning,
            caption = context.getString(R.string.share_root),
            body = (listOf(context.getString(R.string.share_root) + " : $word, " + context.getString(R.string.share_value, value)) +
                listOfNotNull(rootLine) + blocks).joinToString("\n\n"),
            signed = true, themeLabel = themeText(context, letters.first(), theme).first
        )
    }

    /** Le prénom : le mot hébreu, sa valeur, son origine hébraïque ; dessous, chaque lettre et ses mots-clés. */
    fun name(context: Context, input: String, view: NameView, letters: List<Letter>): ShareCard {
        val entries = view.biblical.mapNotNull { it.entry }
        val word = nameLetters(view.units, letters)
        val value = context.getString(R.string.share_value, word.sumOf { it.value })
        val hebrew = NameTranscriber.display(view.units)
        return ShareCard(
            hebrew = hebrew,
            title = input.trim().uppercase(),
            subtitle = (entries.mapNotNull { it.translit } + value).joinToString(" · "),
            quote = entries.mapNotNull { it.meaning }.joinToString(" · ").ifEmpty { null },
            caption = context.getString(R.string.share_name),
            body = (listOf(context.getString(R.string.share_name) + " : ${input.trim()} — $hebrew") +
                entries.map { e -> listOfNotNull(e.translit, e.meaning?.let { quoted(it) }).joinToString(", ") } +
                listOf(word.joinToString("\n") { "${it.char} ${it.name} (${it.value}) : ${it.keywords.joinToString(", ")}" }) +
                listOf(value.replaceFirstChar { it.uppercase() })).joinToString("\n\n")
        )
    }

    /**
     * La naissance : les deux lettres (le mois à droite), le jour et le mois hébreux sans l'année,
     * pour ne pas donner la date de naissance ; dessous, le don et le chemin avec leurs textes.
     */
    /** [person] : le prénom d'un proche (vide s'il n'est pas donné) ; null pour sa propre naissance. */
    fun birth(context: Context, p: BirthPortrait, data: BirthData, letters: List<Letter>, person: String? = null): ShareCard {
        val caption = when {
            person == null -> context.getString(R.string.share_birth)
            person.isBlank() -> context.getString(R.string.share_birth_other)
            else -> context.getString(R.string.share_birth_of, person)
        }
        val month = letters.firstOrNull { it.id == p.month.letter }
        val day = letters.firstOrNull { it.id == p.day.letter }
        val monthName = BirthCalculator.monthNames(p.hebrew.month, p.hebrew.year, data)
        // Une autre personne avec un prénom : ce prénom en lettres hébraïques (21/11)
        val name = person?.takeIf { it.isNotBlank() }?.let { NameRepository.transcribe(context, it) }?.takeIf { it.letters.isNotEmpty() }
        val nameLines = name?.let { t ->
            val value = t.letters.mapNotNull { id -> letters.firstOrNull { it.id == id } }.sumOf { it.value }
            (listOf(context.getString(R.string.share_birth_name, t.hebrew, value)) +
                t.parts.filter { it.entry?.biblical == true }.mapNotNull { part ->
                    part.entry?.translit?.let { context.getString(R.string.name_biblical_part, part.input) + " " + it }
                }).joinToString("\n")
        }
        // Le prochain anniversaire hébreu, « votre » ou « ton » (jour et mois, sans l'année de naissance) (21/11)
        val other = person != null
        val anniversary =
            (if (p.nextAnniversary == LocalDate.now())
                context.getString(if (other) R.string.birth_anniversary_today_other else R.string.birth_anniversary_today)
            else context.getString(if (other) R.string.birth_anniversary_next_other else R.string.birth_anniversary_next, longDate(p.nextAnniversary))) +
                " (" + hebrewDateFrench(p.nextAnniversaryHebrew, data) + ")"
        return ShareCard(
            // Seulement la lettre du mois sur l'image (20/11 : les deux lettres « gâchaient » l'image) ;
            // la lettre du jour reste dans le texte, dessous
            hebrew = month?.char.orEmpty(),
            title = month?.name?.uppercase().orEmpty(),
            subtitle = monthName.second,
            // Sous la lettre : le jour et le mois hébreux ; pour une autre personne, son prénom en hébreu (21/11)
            hebrewLine = name?.hebrew ?: "${BirthCalculator.hebrewNumber(p.hebrew.day)} ב${monthName.first}",
            symbolRes = month?.symbolRes ?: 0,
            glow = month?.group?.accent()?.toArgb(),
            caption = caption,
            body = listOf(
                (listOfNotNull(
                    caption + Language.colon +
                        listOfNotNull(month?.let { "${it.char} ${it.name} (${monthName.second})" }, day?.let { "${it.char} ${it.name} (${p.day.name})" }).joinToString(" · "),
                    nameLines,
                    anniversary
                )).joinToString("\n"),
                context.getString(if (person != null) R.string.birth_gift_other else R.string.birth_gift, p.month.gift.replaceFirstChar { it.lowercase() }) + "\n" + p.month.giftText,
                context.getString(if (person != null) R.string.birth_path_other else R.string.birth_path, p.day.path[0], p.day.path[1]) + "\n" + p.day.pathText
            ).joinToString("\n\n")
        )
    }
}

/** Le bouton « Partager », centré ; [card] est construite au moment du toucher. */
@Composable
fun ColumnScope.ShareButton(card: (Context) -> ShareCard?) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    PillButton(
        text = stringResource(R.string.share),
        onClick = { card(context)?.let { scope.launch { ShareImage.share(context, it) } } },
        modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 16.dp)
    )
}
