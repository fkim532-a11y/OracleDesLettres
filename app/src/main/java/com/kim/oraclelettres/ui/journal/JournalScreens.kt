package com.kim.oraclelettres.ui.journal

import com.kim.oraclelettres.ui.share.ShareButton
import com.kim.oraclelettres.ui.share.ShareCards
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kim.oraclelettres.R
import com.kim.oraclelettres.data.model.DrawTheme
import com.kim.oraclelettres.data.Language
import com.kim.oraclelettres.data.BirthEntry
import com.kim.oraclelettres.data.db.DrawEntity
import com.kim.oraclelettres.data.db.MeditationEntity
import com.kim.oraclelettres.data.model.RootFinder
import com.kim.oraclelettres.ui.breastplate.RootReading
import com.kim.oraclelettres.data.model.NameTranscriber
import com.kim.oraclelettres.ui.name.BiblicalCards
import com.kim.oraclelettres.ui.birth.BirthCards
import com.kim.oraclelettres.ui.birth.BirthSource
import com.kim.oraclelettres.ui.name.NameLetterReading
import com.kim.oraclelettres.ui.name.NameWord
import com.kim.oraclelettres.ui.letter.SectionTitle
import com.kim.oraclelettres.ui.letter.bodyStyle
import com.kim.oraclelettres.ui.meditation.label
import com.kim.oraclelettres.data.model.DrawType
import com.kim.oraclelettres.ui.components.StarryBackground
import com.kim.oraclelettres.ui.draw.NoteBlock
import com.kim.oraclelettres.ui.draw.NoteDialog
import com.kim.oraclelettres.ui.draw.ReadingBody
import com.kim.oraclelettres.ui.draw.chipLabel
import com.kim.oraclelettres.ui.draw.icon
import com.kim.oraclelettres.ui.theme.CormorantGaramond
import com.kim.oraclelettres.ui.theme.FrankRuhlLibre
import com.kim.oraclelettres.ui.theme.Gold
import com.kim.oraclelettres.ui.theme.GoldBrush
import com.kim.oraclelettres.ui.theme.GoldLight
import com.kim.oraclelettres.ui.theme.Ivory
import com.kim.oraclelettres.ui.theme.IvoryLight
import com.kim.oraclelettres.ui.theme.NightCenter
import java.time.Instant
import java.time.YearMonth
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

// --- Mise en forme commune -------------------------------------------------------------

/**
 * « mardi 17 novembre · 11 h 07 », en anglais « Tuesday, November 17 · 11:07 AM »
 * (l'année n'apparaît que si ce n'est pas l'année en cours).
 */
private fun formatMoment(timestamp: Long): String {
    val moment = Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault())
    val thisYear = moment.year == LocalDate.now().year
    val (dayPattern, hourPattern) =
        if (Language.isFrench) (if (thisYear) "EEEE d MMMM" else "EEEE d MMMM yyyy") to "H 'h' mm"
        else (if (thisYear) "EEEE, MMMM d" else "EEEE, MMMM d, yyyy") to "h:mm a"
    val day = moment.format(DateTimeFormatter.ofPattern(dayPattern, Language.locale))
    val hour = moment.format(DateTimeFormatter.ofPattern(hourPattern, Language.locale))
    return "$day · $hour"
}

@Composable
private fun DrawType.label() = stringResource(
    when (this) {
        DrawType.DAILY -> R.string.type_daily
        DrawType.ROOT -> R.string.type_root
        DrawType.NAME -> R.string.type_name
        DrawType.BIRTH -> R.string.type_birth
    }
)

/** « La lettre du jour · ♡ Amour » */
@Composable
private fun DrawEntity.kindLine() =
    // Le prénom et la naissance sont des portraits : pas de thème (CLAUDE.md)
    if (type == DrawType.BIRTH) BirthEntry.person(inputText)?.let { person ->
        // La naissance d'un proche (20/11)
        if (person.isBlank()) stringResource(R.string.menu_other_birth) else stringResource(R.string.journal_birth_of, person)
    } ?: type.label()
    else if (type == DrawType.NAME) type.label()
    else "${type.label()}  ·  ${theme.icon()} ${theme.chipLabel()}"

/** La flèche de retour, en haut à gauche. */
@Composable
private fun BackArrow(onBack: () -> Unit) {
    val label = stringResource(R.string.back)
    Text(
        text = "←",
        style = TextStyle(fontSize = 26.sp, color = Ivory),
        modifier = Modifier
            .semantics { contentDescription = label }
            .clickable(onClick = onBack)
            .padding(8.dp)
    )
}

/** L'étoile du favori : ☆ vide, ★ pleine et dorée. */
@Composable
private fun FavoriteStar(favorite: Boolean, onToggle: () -> Unit) {
    val label = stringResource(if (favorite) R.string.favorite_remove else R.string.favorite_add)
    Text(
        text = if (favorite) "★" else "☆",
        style = TextStyle(fontSize = 24.sp, color = if (favorite) GoldLight else Ivory.copy(alpha = 0.6f)),
        modifier = Modifier
            .semantics { contentDescription = label }
            .clickable(onClick = onToggle)
            .padding(8.dp)
    )
}

// --- La liste ----------------------------------------------------------------------------

@Composable
fun JournalScreen(
    onBack: () -> Unit,
    onOpen: (Long) -> Unit,
    onOpenMeditation: (Long) -> Unit,
    viewModel: JournalViewModel = viewModel()
) {
    val items by viewModel.items.collectAsStateWithLifecycle()
    val filter by viewModel.filter.collectAsStateWithLifecycle()
    val kind by viewModel.kind.collectAsStateWithLifecycle()
    val theme by viewModel.theme.collectAsStateWithLifecycle()
    // Les mois dont on a changé l'état (ouvert ↔ replié), « 2026-10,2026-09 » ; gardé en tournant l'écran
    var toggled by rememberSaveable { mutableStateOf("") }

    StarryBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                BackArrow(onBack)
                Text(
                    text = stringResource(R.string.journal_title).uppercase(),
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
                Spacer(Modifier.padding(horizontal = 21.dp))   // équilibre la flèche
            }

            // Filtre Tous / Favoris
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
            ) {
                FilterPill(stringResource(R.string.journal_all), filter == JournalFilter.ALL) {
                    viewModel.setFilter(JournalFilter.ALL)
                }
                FilterPill(stringResource(R.string.journal_favorites), filter == JournalFilter.FAVORITES) {
                    viewModel.setFilter(JournalFilter.FAVORITES)
                }
            }
            // La sorte d'entrée, puis le thème pour la lettre du jour et le pectoral (24/11) ;
            // toucher la pastille choisie revient à tout.
            PillRow {
                listOf(
                    JournalKind.DAILY to R.string.journal_kind_daily,
                    JournalKind.ROOT to R.string.journal_kind_root,
                    JournalKind.NAME to R.string.journal_kind_name,
                    JournalKind.BIRTH to R.string.journal_kind_birth,
                    JournalKind.MEDITATION to R.string.journal_kind_meditation
                ).forEach { (k, label) ->
                    FilterPill(stringResource(label), kind == k, small = true) { viewModel.toggleKind(k) }
                }
            }
            if (kind?.hasTheme == true) PillRow {
                listOf(
                    DrawTheme.GENERAL to R.string.chip_general,
                    DrawTheme.LOVE to R.string.chip_love,
                    DrawTheme.WORK to R.string.chip_work,
                    DrawTheme.WELLBEING to R.string.chip_wellbeing,
                    DrawTheme.SPIRITUAL to R.string.chip_spiritual
                ).forEach { (t, label) ->
                    FilterPill(stringResource(label), theme == t, small = true) { viewModel.toggleTheme(t) }
                }
            }

            val list = items
            when {
                list == null -> Unit   // la base n'a pas encore répondu
                list.isEmpty() -> Text(
                    text = stringResource(
                        when {
                            kind != null -> R.string.journal_no_match
                            filter == JournalFilter.ALL -> R.string.journal_empty
                            else -> R.string.journal_no_favorites
                        }
                    ),
                    textAlign = TextAlign.Center,
                    style = TextStyle(
                        fontFamily = CormorantGaramond,
                        fontStyle = FontStyle.Italic,
                        fontSize = 19.sp,
                        lineHeight = 27.sp,
                        color = Ivory.copy(alpha = 0.8f)
                    ),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 48.dp)
                )
                else -> LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 32.dp),
                    modifier = Modifier.fillMaxSize().navigationBarsPadding()
                ) {
                    // Rangé par mois (24/11) : le mois le plus récent ouvert, les autres repliés sur une ligne
                    val months = list.groupBy { monthOf(it.timestamp) }   // déjà du plus récent au plus ancien
                    val newest = months.keys.first()
                    months.forEach { (month, entries) ->
                        val open = (month == newest) != (month.toString() in toggled.split(','))
                        item(key = "mois-$month") {
                            MonthHeader(month, entries.size, open) {
                                val set = toggled.split(',').filter { it.isNotEmpty() }.toMutableSet()
                                if (!set.remove(month.toString())) set.add(month.toString())
                                toggled = set.joinToString(",")
                            }
                        }
                        if (open) items(entries, key = { it.key }) { entry ->
                            when (entry) {
                                is JournalItem -> JournalCard(
                                    item = entry,
                                    onOpen = { onOpen(entry.draw.id) },
                                    onToggleFavorite = { viewModel.toggleFavorite(entry.draw) }
                                )
                                is MeditationItem -> MeditationCard(entry, onOpen = { onOpenMeditation(entry.meditation.id) })
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun monthOf(timestamp: Long): YearMonth =
    YearMonth.from(Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()))

/** Le titre d'un mois : « NOVEMBRE 2026 · 42 entrées », et une flèche ; le toucher ouvre ou replie le mois. */
@Composable
private fun MonthHeader(month: YearMonth, count: Int, open: Boolean, onToggle: () -> Unit) {
    val name = month.month.getDisplayName(java.time.format.TextStyle.FULL_STANDALONE, Language.locale)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onToggle)
            .padding(horizontal = 4.dp, vertical = 8.dp)
    ) {
        Text(
            text = "${name.uppercase(Language.locale)} ${month.year}",
            style = TextStyle(fontFamily = CormorantGaramond, fontWeight = FontWeight.Medium, fontSize = 16.sp, letterSpacing = 0.2.em,
                fontFeatureSettings = "lnum", color = Gold)   // « 2026 » à la hauteur des capitales
        )
        Text(
            text = "  ·  " + pluralStringResource(R.plurals.journal_month_count, count, count),
            style = TextStyle(fontFamily = CormorantGaramond, fontSize = 15.sp, fontFeatureSettings = "lnum", color = Ivory.copy(alpha = 0.8f)),
            modifier = Modifier.weight(1f)
        )
        Text(
            text = if (open) "⌄" else "›",
            style = TextStyle(fontSize = 20.sp, color = Gold)
        )
    }
}

/** Des pastilles centrées, qui passent à la ligne si elles ne tiennent pas (glisser de côté ne se devinait pas). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PillRow(content: @Composable () -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 12.dp, end = 12.dp, bottom = 10.dp)
    ) { content() }
}

/** Une pastille de choix (aussi la langue, dans les Réglages). */
@Composable
fun FilterPill(text: String, selected: Boolean, small: Boolean = false, onClick: () -> Unit) {
    Text(
        text = text,
        style = TextStyle(
            fontFamily = CormorantGaramond,
            fontSize = if (small) 14.sp else 16.sp,   // petites : les filtres du journal (24/11)
            color = if (selected) NightCenter else Ivory
        ),
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) Gold else NightCenter.copy(alpha = 0.5f))
            .border(1.dp, Gold.copy(alpha = if (selected) 1f else 0.35f), RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = if (small) 11.dp else 16.dp, vertical = if (small) 3.dp else 5.dp)
    )
}

// Couleur du cadre selon la sorte d'entrée (24/11, jeu « pierres douces » ; les couleurs des groupes
// de lettres — feu, ciel, émeraude — sont évitées pour ne pas les confondre)
private val DailyFrame = Color(0xFFE6C877)        // or
private val RootFrame = Color(0xFFB98BE6)         // améthyste, pour les pierres du pectoral
private val NameFrame = Color(0xFF5FC9C0)         // turquoise
private val BirthFrame = Color(0xFFE79AB4)        // rose
private val MeditationFrame = Color(0xFF8DB4F0)   // bleu ciel doux

private fun kindColor(type: DrawType) = when (type) {
    DrawType.DAILY -> DailyFrame
    DrawType.ROOT -> RootFrame
    DrawType.NAME -> NameFrame
    DrawType.BIRTH -> BirthFrame
}

/**
 * Le cadre d'une carte : un filet de la couleur de sa sorte, avec un léger halo autour (à poser avant clip).
 * Dessiné après la carte : dessous, le fond de la carte en couvrait la moitié et pâlissait la couleur.
 */
private fun Modifier.kindFrame(color: Color) = drawWithContent {
    drawContent()
    val r = 16.dp.toPx()
    val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        style = android.graphics.Paint.Style.STROKE
        strokeWidth = 1.4.dp.toPx()
        this.color = color.copy(alpha = 0.9f).toArgb()
        setShadowLayer(6.dp.toPx(), 0f, 0f, color.copy(alpha = 0.6f).toArgb())
    }
    val inset = paint.strokeWidth / 2
    drawContext.canvas.nativeCanvas.drawRoundRect(inset, inset, size.width - inset, size.height - inset, r, r, paint)
}

/** Une carte du journal : date et favori, la lettre et son nom, la sorte de tirage, la note (2 lignes). */
@Composable
private fun JournalCard(item: JournalItem, onOpen: () -> Unit, onToggleFavorite: () -> Unit) {
    val draw = item.draw
    val letterSize = with(LocalDensity.current) { 46.dp.toSp() }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .kindFrame(kindColor(draw.type))
            .clip(RoundedCornerShape(16.dp))
            .background(NightCenter.copy(alpha = 0.55f))
            .clickable(onClick = onOpen)
            .padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = formatMoment(draw.timestamp),
                style = TextStyle(
                    fontFamily = CormorantGaramond,
                    fontSize = 15.sp,
                    fontFeatureSettings = "lnum",   // chiffres modernes : « 13 » et non « ı3 »
                    color = Ivory.copy(alpha = 0.7f)
                ),
                modifier = Modifier.weight(1f)
            )
            FavoriteStar(draw.favorite, onToggleFavorite)
        }
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(end = 12.dp)) {
            // Même place pour chaque lettre : les noms restent alignés d'une carte à l'autre
            val word = item.name?.let { NameTranscriber.display(it.units) }
            Text(
                // Naissance : deux lettres (mois, jour), séparées, pour ne pas lire un mot
                text = word ?: item.letters.joinToString(if (draw.type == DrawType.BIRTH) " " else "") { it.char }
                    .let { if (draw.type == DrawType.ROOT) RootFinder.withFinalForm(it) else it },
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(min = 52.dp),
                style = TextStyle(
                    brush = GoldBrush,
                    fontFamily = FrankRuhlLibre,
                    fontWeight = FontWeight.Bold,
                    // Un prénom est plus long : plus petit, pour laisser la place au texte
                    fontSize = if (word != null) letterSize * 0.62f else letterSize,
                    lineHeight = letterSize
                )
            )
            Column(modifier = Modifier.padding(start = 16.dp)) {
                Text(
                    // Pour un prénom : le prénom, et non le nom de chaque lettre
                    text = (if (draw.type == DrawType.NAME) draw.inputText.orEmpty() else item.letters.joinToString(" · ") { it.name }).uppercase(),
                    style = TextStyle(
                        fontFamily = CormorantGaramond,
                        fontSize = 16.sp,
                        letterSpacing = 0.3.em,
                        color = IvoryLight
                    )
                )
                Text(
                    text = draw.kindLine(),
                    style = TextStyle(fontFamily = CormorantGaramond, fontSize = 15.sp, color = Ivory.copy(alpha = 0.8f))
                )
            }
        }
        draw.note?.let { note ->
            Text(
                text = Language.quote(note),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                style = TextStyle(
                    fontFamily = CormorantGaramond,
                    fontStyle = FontStyle.Italic,
                    fontSize = 17.sp,
                    lineHeight = 23.sp,
                    color = Ivory
                ),
                modifier = Modifier.padding(top = 10.dp, end = 12.dp)
            )
        }
    }
}

/** « Méditation · 3 min · Doux » */
@Composable
private fun MeditationEntity.kindLine() =
    stringResource(R.string.journal_meditation_kind, durationMinutes, stringResource(rhythm.label))

/** La carte d'une méditation : comme celle d'un tirage, sans étoile de favori. */
@Composable
private fun MeditationCard(item: MeditationItem, onOpen: () -> Unit) {
    val m = item.meditation
    val letterSize = with(LocalDensity.current) { 46.dp.toSp() }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .kindFrame(MeditationFrame)
            .clip(RoundedCornerShape(16.dp))
            .background(NightCenter.copy(alpha = 0.55f))
            .clickable(onClick = onOpen)
            .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 14.dp)
    ) {
        Text(
            text = formatMoment(m.timestamp),
            style = TextStyle(
                fontFamily = CormorantGaramond,
                fontSize = 15.sp,
                fontFeatureSettings = "lnum",
                color = Ivory.copy(alpha = 0.7f)
            ),
            modifier = Modifier.padding(bottom = 10.dp)
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = item.letter.char,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(min = 52.dp),
                style = TextStyle(
                    brush = GoldBrush,
                    fontFamily = FrankRuhlLibre,
                    fontWeight = FontWeight.Bold,
                    fontSize = letterSize,
                    lineHeight = letterSize
                )
            )
            Column(modifier = Modifier.padding(start = 16.dp)) {
                Text(
                    text = item.letter.name.uppercase(),
                    style = TextStyle(
                        fontFamily = CormorantGaramond,
                        fontSize = 16.sp,
                        letterSpacing = 0.3.em,
                        color = IvoryLight
                    )
                )
                Text(
                    text = m.kindLine(),
                    style = TextStyle(
                        fontFamily = CormorantGaramond,
                        fontSize = 15.sp,
                        fontFeatureSettings = "lnum",
                        color = Ivory.copy(alpha = 0.8f)
                    )
                )
            }
        }
        m.note?.let { note ->
            Text(
                text = Language.quote(note),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                style = TextStyle(
                    fontFamily = CormorantGaramond,
                    fontStyle = FontStyle.Italic,
                    fontSize = 17.sp,
                    lineHeight = 23.sp,
                    color = Ivory
                ),
                modifier = Modifier.padding(top = 10.dp)
            )
        }
    }
}

// --- Le détail ---------------------------------------------------------------------------

@Composable
fun JournalDetailScreen(
    onBack: () -> Unit,
    onMeditate: (letterId: Int) -> Unit,
    viewModel: JournalDetailViewModel = viewModel()
) {
    val item by viewModel.item.collectAsStateWithLifecycle()
    val roots by viewModel.roots.collectAsStateWithLifecycle()
    var editing by rememberSaveable { mutableStateOf(false) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }

    StarryBackground {
        val current = item ?: return@StarryBackground
        val draw = current.draw
        val letter = current.letters.firstOrNull() ?: return@StarryBackground

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
                BackArrow(onBack)
                Spacer(Modifier.weight(1f))
                FavoriteStar(draw.favorite, viewModel::toggleFavorite)
            }
            Text(
                text = formatMoment(draw.timestamp),
                textAlign = TextAlign.Center,
                style = TextStyle(
                    fontFamily = CormorantGaramond,
                    fontSize = 16.sp,
                    fontFeatureSettings = "lnum",
                    color = Ivory.copy(alpha = 0.8f)
                ),
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                text = draw.kindLine(),
                textAlign = TextAlign.Center,
                style = TextStyle(fontFamily = CormorantGaramond, fontSize = 16.sp, color = Gold),
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
            )

            // La lecture de ce jour-là, la même qu'au tirage
            if (draw.type == DrawType.ROOT) {
                // Le pectoral : la question, la racine en grand (de droite à gauche), puis sa lecture
                draw.inputText?.let { q ->
                    Text(
                        text = Language.quote(q),
                        textAlign = TextAlign.Center,
                        style = TextStyle(fontFamily = CormorantGaramond, fontStyle = FontStyle.Italic, fontSize = 18.sp, color = Ivory),
                        modifier = Modifier.fillMaxWidth().padding(top = 10.dp)
                    )
                }
                val rootSize = with(LocalDensity.current) { 64.dp.toSp() }
                Text(
                    text = RootFinder.withFinalForm(current.letters.joinToString("") { it.char }),
                    textAlign = TextAlign.Center,
                    style = TextStyle(brush = GoldBrush, fontFamily = FrankRuhlLibre, fontWeight = FontWeight.Bold, fontSize = rootSize, lineHeight = rootSize),
                    modifier = Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 8.dp)
                )
                RootReading(
                    letters = current.letters,
                    theme = draw.theme,
                    roots = roots,
                    seed = draw.id,
                    note = draw.note,
                    onEditNote = { editing = true },
                    onMeditate = onMeditate,
                    onLetterTap = null
                )
            } else if (draw.type == DrawType.BIRTH && current.birth != null) {
                // Le portrait de naissance, recalculé à partir de la date gardée
                val b = current.birth
                BirthCards(b.portrait, b.date, b.afterSunset, b.data, current.letters, onLetterTap = null, other = BirthEntry.person(draw.inputText) != null, name = b.name)
                NoteBlock(note = draw.note, onEdit = { editing = true })
                ShareButton { ShareCards.birth(it, b.portrait, b.data, current.letters, person = BirthEntry.person(draw.inputText)) }
                BirthSource(b.data)
            } else if (draw.type == DrawType.NAME && current.name != null) {
                // Le prénom : son origine, le prénom en hébreu, la lecture lettre par lettre
                val name = current.name
                BiblicalCards(name.biblical, draw.inputText.orEmpty().split(' ', '-').count { it.isNotBlank() })
                NameWord(name.units, draw.inputText.orEmpty())
                NameLetterReading(name.units, current.letters, onLetterTap = null)
                NoteBlock(note = draw.note, onEdit = { editing = true })
                ShareButton { ShareCards.name(it, draw.inputText.orEmpty(), name, current.letters) }
            } else {
                ReadingBody(letter, draw.theme)
                NoteBlock(note = draw.note, onEdit = { editing = true })
                if (draw.type == DrawType.DAILY) ShareButton { ShareCards.daily(it, letter, draw.theme) }
            }

            Text(
                text = stringResource(R.string.journal_delete),
                style = TextStyle(fontFamily = CormorantGaramond, fontSize = 16.sp, color = Ivory.copy(alpha = 0.55f)),
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(top = 36.dp)
                    .clickable { confirmDelete = true }
                    .padding(12.dp)
            )
            Spacer(Modifier.height(32.dp))
        }

        if (editing) {
            NoteDialog(
                initial = draw.note.orEmpty(),
                onSave = { viewModel.saveNote(it); editing = false },
                onDismiss = { editing = false }
            )
        }
        if (confirmDelete) {
            AlertDialog(
                onDismissRequest = { confirmDelete = false },
                title = {
                    Text(
                        stringResource(R.string.journal_delete_title),
                        style = TextStyle(fontFamily = CormorantGaramond, fontSize = 22.sp, color = Gold)
                    )
                },
                text = {
                    Text(
                        stringResource(R.string.journal_delete_text),
                        style = TextStyle(fontFamily = CormorantGaramond, fontSize = 18.sp, color = IvoryLight)
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        confirmDelete = false
                        viewModel.delete(onDone = onBack)
                    }) { Text(stringResource(R.string.journal_delete_confirm)) }
                },
                dismissButton = {
                    TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.note_cancel)) }
                },
                containerColor = NightCenter
            )
        }
    }
}

// --- Le détail d'une méditation ----------------------------------------------------------

@Composable
fun MeditationDetailScreen(
    onBack: () -> Unit,
    viewModel: MeditationDetailViewModel = viewModel()
) {
    val item by viewModel.item.collectAsStateWithLifecycle()
    var editing by rememberSaveable { mutableStateOf(false) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }

    StarryBackground {
        val current = item ?: return@StarryBackground
        val m = current.meditation
        val letter = current.letter
        val letterSize = with(LocalDensity.current) { 96.dp.toSp() }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
                BackArrow(onBack)
            }
            Text(
                text = formatMoment(m.timestamp),
                textAlign = TextAlign.Center,
                style = TextStyle(
                    fontFamily = CormorantGaramond,
                    fontSize = 16.sp,
                    fontFeatureSettings = "lnum",
                    color = Ivory.copy(alpha = 0.8f)
                ),
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                text = m.kindLine(),
                textAlign = TextAlign.Center,
                style = TextStyle(fontFamily = CormorantGaramond, fontSize = 16.sp, fontFeatureSettings = "lnum", color = Gold),
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
            )
            Text(
                text = letter.char,
                textAlign = TextAlign.Center,
                style = TextStyle(
                    brush = GoldBrush,
                    fontFamily = FrankRuhlLibre,
                    fontWeight = FontWeight.Bold,
                    fontSize = letterSize,
                    lineHeight = letterSize
                ),
                modifier = Modifier.fillMaxWidth().padding(top = 24.dp)
            )
            Text(
                text = letter.name.uppercase(),
                textAlign = TextAlign.Center,
                style = TextStyle(
                    fontFamily = CormorantGaramond,
                    fontSize = 16.sp,
                    letterSpacing = 0.45.em,
                    color = Ivory.copy(alpha = 0.9f)
                ),
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
            )

            SectionTitle(stringResource(R.string.section_meditation))
            Text(
                text = Language.quote(letter.meditation.intention),
                style = bodyStyle().copy(fontStyle = FontStyle.Italic, color = IvoryLight)
            )
            NoteBlock(note = m.note, onEdit = { editing = true })

            Text(
                text = stringResource(R.string.journal_delete_meditation),
                style = TextStyle(fontFamily = CormorantGaramond, fontSize = 16.sp, color = Ivory.copy(alpha = 0.55f)),
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(top = 36.dp)
                    .clickable { confirmDelete = true }
                    .padding(12.dp)
            )
            Spacer(Modifier.height(32.dp))
        }

        if (editing) {
            NoteDialog(
                initial = m.note.orEmpty(),
                onSave = { viewModel.saveNote(it); editing = false },
                onDismiss = { editing = false }
            )
        }
        if (confirmDelete) {
            AlertDialog(
                onDismissRequest = { confirmDelete = false },
                title = {
                    Text(
                        stringResource(R.string.journal_delete_meditation_title),
                        style = TextStyle(fontFamily = CormorantGaramond, fontSize = 22.sp, color = Gold)
                    )
                },
                text = {
                    Text(
                        stringResource(R.string.journal_delete_meditation_text),
                        style = TextStyle(fontFamily = CormorantGaramond, fontSize = 18.sp, color = IvoryLight)
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        confirmDelete = false
                        viewModel.delete(onDone = onBack)
                    }) { Text(stringResource(R.string.journal_delete_confirm)) }
                },
                dismissButton = {
                    TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.note_cancel)) }
                },
                containerColor = NightCenter
            )
        }
    }
}
