package com.kim.oraclelettres.ui.myletters

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.kim.oraclelettres.R
import com.kim.oraclelettres.data.TreeRepository
import com.kim.oraclelettres.data.model.TreeData
import com.kim.oraclelettres.ui.components.FaintTree
import com.kim.oraclelettres.ui.components.PageHeader
import com.kim.oraclelettres.ui.components.StarryBackground
import com.kim.oraclelettres.ui.theme.CormorantGaramond
import com.kim.oraclelettres.ui.theme.Ivory
import com.kim.oraclelettres.ui.theme.IvoryLight
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Mes lettres (20/11) : « Mon prénom » et « Ma naissance » regroupés en une entrée du menu,
 * dans le style de la liste des thèmes (en-tête, arbre en filigrane, noms en capitales).
 */
@Composable
fun MyLettersScreen(onBack: () -> Unit, onName: () -> Unit, onBirth: () -> Unit, onOtherBirth: () -> Unit) {
    val context = LocalContext.current
    val tree by produceState<TreeData?>(null) {
        value = withContext(Dispatchers.IO) { TreeRepository.getTree(context) }
    }
    StarryBackground {
        Box(Modifier.fillMaxSize()) {
            tree?.let { FaintTree(it, Modifier.fillMaxSize()) }
            PageHeader(
                title = stringResource(R.string.menu_my_letters),
                onBack = onBack,
                modifier = Modifier.align(Alignment.TopCenter)
            )
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Entry(stringResource(R.string.menu_name), stringResource(R.string.my_letters_name_hint), onName)
                Entry(stringResource(R.string.menu_birth), stringResource(R.string.my_letters_birth_hint), onBirth)
                Entry(stringResource(R.string.menu_other_birth), stringResource(R.string.my_letters_other_hint), onOtherBirth)
            }
        }
    }
}

@Composable
private fun Entry(title: String, hint: String, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 18.dp)
    ) {
        Text(
            text = title.uppercase(),
            maxLines = 1,
            // Comme la liste des thèmes : « UNE AUTRE NAISSANCE » tient sur une ligne (à 17 sp et 0,3 em, il était coupé)
            style = TextStyle(fontFamily = CormorantGaramond, fontSize = 15.sp, letterSpacing = 0.2.em, color = IvoryLight)
        )
        Text(
            text = hint,
            textAlign = TextAlign.Center,
            style = TextStyle(
                fontFamily = CormorantGaramond,
                fontStyle = FontStyle.Italic,
                fontSize = 15.sp,
                color = Ivory.copy(alpha = 0.75f)
            ),
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}
