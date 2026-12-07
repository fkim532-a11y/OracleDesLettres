package com.kim.oraclelettres.ui.about

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kim.oraclelettres.R
import com.kim.oraclelettres.ui.components.StarryBackground
import com.kim.oraclelettres.ui.letter.bodyStyle
import com.kim.oraclelettres.ui.theme.CormorantGaramond
import com.kim.oraclelettres.ui.theme.FrankRuhlLibre
import com.kim.oraclelettres.ui.theme.Gold
import com.kim.oraclelettres.ui.theme.GoldBrush
import com.kim.oraclelettres.ui.theme.Ivory
import com.kim.oraclelettres.ui.theme.IvoryLight
import com.kim.oraclelettres.ui.theme.NightCenter

/** À propos : l'application, les trois familles de lettres, les tirages, l'Arbre de Vie, la vie privée, les crédits. */
@Composable
fun AboutScreen(
    onBack: () -> Unit,
    viewModel: AboutViewModel = viewModel()
) {
    val texts by viewModel.texts.collectAsStateWithLifecycle()
    var showLicences by rememberSaveable { mutableStateOf(false) }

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
            val t = texts ?: return@Column

            Section(stringResource(R.string.about_app_title))
            Body(stringResource(R.string.about_app))

            Section(stringResource(R.string.about_letters_title))
            Body(stringResource(R.string.about_letters))
            Group("א מ ש", stringResource(R.string.about_group_mothers))
            Group("ב ג ד כ פ ר ת", stringResource(R.string.about_group_doubles))
            Group("ה ו ז ח ט י ל נ ס ע צ ק", stringResource(R.string.about_group_simples))

            Section(stringResource(R.string.about_draws_title))
            Body(stringResource(R.string.about_draws))
            Small(t.breastplateNote)
            Small(t.nameNote)
            Small(t.birthSource + "\n" + t.birthNote)

            Section(stringResource(R.string.about_tree_title))
            Body(t.treeNote)
            Small(t.treeSource)

            Section(stringResource(R.string.about_privacy_title))
            // La politique complète, en ligne (obligatoire pour Google Play) : ouverte dans le navigateur
            val uriHandler = LocalUriHandler.current
            val privacyUrl = stringResource(R.string.about_privacy_url)
            LinkPill(stringResource(R.string.about_privacy_link)) { uriHandler.openUri(privacyUrl) }

            Section(stringResource(R.string.about_credits_title))
            Body(stringResource(R.string.about_credits))
            LinkPill(stringResource(R.string.about_font_licences)) { showLicences = true }
            Small(stringResource(R.string.about_version, t.version))

            Spacer(Modifier.height(40.dp))
        }
    }

    val t = texts
    if (showLicences && t != null) {
        AlertDialog(
            onDismissRequest = { showLicences = false },
            containerColor = NightCenter,
            title = { Text(stringResource(R.string.about_font_licences), style = TextStyle(fontFamily = CormorantGaramond, fontSize = 22.sp, color = Gold)) },
            text = {
                Text(
                    text = t.fontLicences,
                    style = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 11.sp, lineHeight = 15.sp, color = Ivory),
                    modifier = Modifier.heightIn(max = 480.dp).verticalScroll(rememberScrollState())
                )
            },
            confirmButton = {
                TextButton(onClick = { showLicences = false }) {
                    Text(stringResource(R.string.about_close), style = TextStyle(fontFamily = CormorantGaramond, fontSize = 18.sp, color = Gold))
                }
            }
        )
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
            text = stringResource(R.string.menu_about).uppercase(),
            textAlign = TextAlign.Center,
            style = TextStyle(fontFamily = CormorantGaramond, fontWeight = FontWeight.Medium, fontSize = 18.sp, letterSpacing = 0.3.em, color = IvoryLight),
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.padding(horizontal = 21.dp))
    }
}

/** Un lien (22/11) : une pastille au contour doré avec « › », pour qu'on le distingue du texte. */
@Composable
private fun LinkPill(text: String, onClick: () -> Unit) {
    Text(
        text = "$text  ›",
        style = TextStyle(fontFamily = CormorantGaramond, fontSize = 17.sp, color = Gold),
        modifier = Modifier
            .padding(top = 8.dp)
            .clip(RoundedCornerShape(50))
            .border(1.dp, Gold, RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 5.dp)
    )
}

@Composable
private fun Section(text: String) {
    Text(
        text = text.uppercase(),
        style = TextStyle(fontFamily = CormorantGaramond, fontWeight = FontWeight.Medium, fontSize = 15.sp, letterSpacing = 0.25.em, color = Gold),
        modifier = Modifier.padding(top = 28.dp, bottom = 6.dp)
    )
}

/**
 * Une marque invisible « gauche à droite » après chaque mot hébreu : sinon, dans une phrase française,
 * « après ז, ג ou צ » s'affiche « après ג ,ז ou צ » (la virgule prend le sens de l'hébreu).
 */
private val HEBREW_RUN = Regex("[\u0590-\u05FF]+")
private fun bidiFix(text: String) = text.replace(HEBREW_RUN) { it.value + "\u200E" }

@Composable
private fun Body(text: String) {
    // « lnum » : chiffres alignés (sinon le 0 de « CC0 » ressemble à un o)
    Text(text = bidiFix(text), style = bodyStyle().copy(fontFeatureSettings = "lnum"), modifier = Modifier.padding(top = 2.dp))
}

@Composable
private fun Small(text: String) {
    Text(
        text = bidiFix(text),
        style = TextStyle(fontFamily = CormorantGaramond, fontStyle = FontStyle.Italic, fontSize = 15.sp, lineHeight = 20.sp, fontFeatureSettings = "lnum", color = Ivory.copy(alpha = 0.65f)),
        modifier = Modifier.fillMaxWidth().padding(top = 10.dp)
    )
}

/** Une famille de lettres : les lettres en or (police hébraïque), puis ce qui les relie. */
@Composable
private fun Group(letters: String, text: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth().padding(top = 14.dp)) {
        Text(
            text = letters,
            textAlign = TextAlign.Center,
            style = TextStyle(brush = GoldBrush, fontFamily = FrankRuhlLibre, fontWeight = FontWeight.Bold, fontSize = 26.sp)
        )
        Text(
            text = text,
            textAlign = TextAlign.Center,
            style = bodyStyle().copy(fontSize = 17.sp),
            modifier = Modifier.padding(top = 2.dp)
        )
    }
}
