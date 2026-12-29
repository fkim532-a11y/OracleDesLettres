package com.kim.oraclelettres.ui.prayers

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kim.oraclelettres.R
import com.kim.oraclelettres.data.model.Letter
import com.kim.oraclelettres.ui.components.PageHeader
import com.kim.oraclelettres.ui.components.StarryBackground
import com.kim.oraclelettres.ui.draw.PillButton
import com.kim.oraclelettres.ui.gallery.HaloLetter
import com.kim.oraclelettres.ui.theme.CormorantGaramond
import com.kim.oraclelettres.ui.theme.FrankRuhlLibre
import com.kim.oraclelettres.ui.theme.Gold
import com.kim.oraclelettres.ui.theme.GoldBrush
import com.kim.oraclelettres.ui.theme.GoldLight
import com.kim.oraclelettres.ui.theme.Ivory
import com.kim.oraclelettres.ui.theme.IvoryLight

/** Les prières : la prière de la lettre du jour en tête (si elle est tirée), puis les 22 lettres. */
@Composable
fun PrayersScreen(onBack: () -> Unit, onOpen: (Int) -> Unit, viewModel: PrayersViewModel = viewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refresh() }
    // Lettres en dp fixes : elles ne grossissent pas avec la taille de texte du téléphone
    val letterSize = with(LocalDensity.current) { 40.dp.toSp() }
    val dailySize = with(LocalDensity.current) { 56.dp.toSp() }

    StarryBackground {
        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                PageHeader(title = stringResource(R.string.menu_prayers), onBack = onBack)
            }
            state.daily?.let { daily ->
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .padding(top = 12.dp, bottom = 8.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onOpen(daily.id) }
                            .padding(12.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.prayers_daily).uppercase(),
                            textAlign = TextAlign.Center,
                            style = TextStyle(fontFamily = CormorantGaramond, fontSize = 14.sp, letterSpacing = 0.2.em, color = GoldLight)
                        )
                        HaloLetter(
                            text = daily.char,
                            style = TextStyle(brush = GoldBrush, fontFamily = FrankRuhlLibre, fontWeight = FontWeight.Bold, fontSize = dailySize),
                            group = daily.group,
                            blur = 14.dp,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                        Text(
                            text = daily.name.uppercase(),
                            style = TextStyle(fontFamily = CormorantGaramond, fontSize = 14.sp, letterSpacing = 0.3.em, color = Ivory)
                        )
                    }
                }
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Box(Modifier.size(width = 30.dp, height = 1.dp).background(Gold.copy(alpha = 0.6f)))
                    }
                }
            }
            items(state.letters, key = { it.id }) { letter ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onOpen(letter.id) }
                        .padding(vertical = 6.dp)
                ) {
                    Text(
                        text = letter.char,
                        style = TextStyle(brush = GoldBrush, fontFamily = FrankRuhlLibre, fontWeight = FontWeight.Bold, fontSize = letterSize)
                    )
                    Text(
                        text = letter.name.uppercase(),
                        maxLines = 1,
                        style = TextStyle(fontFamily = CormorantGaramond, fontSize = 11.sp, letterSpacing = 0.15.em, color = Ivory)
                    )
                }
            }
            item(span = { GridItemSpan(maxLineSpan) }) {
                Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars).padding(bottom = 16.dp))
            }
        }
    }
}

/** La page d'une prière : la lettre en or et son halo de groupe, le nom, la prière, « Méditer avec cette lettre ». */
@Composable
fun PrayerScreen(onBack: () -> Unit, onMeditate: (Int) -> Unit, viewModel: PrayerViewModel = viewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val letterSize = with(LocalDensity.current) { 110.dp.toSp() }

    StarryBackground {
        Column(Modifier.fillMaxSize()) {
            PageHeader(title = stringResource(R.string.prayer_title), onBack = onBack)
            state?.let { (letter, prayer) ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .navigationBarsPadding()
                        .padding(horizontal = 28.dp, vertical = 16.dp)
                ) {
                    HaloLetter(
                        text = letter.char,
                        style = TextStyle(brush = GoldBrush, fontFamily = FrankRuhlLibre, fontWeight = FontWeight.Bold, fontSize = letterSize),
                        group = letter.group,
                        blur = 18.dp
                    )
                    Text(
                        text = letter.name.uppercase(),
                        style = TextStyle(fontFamily = CormorantGaramond, fontSize = 17.sp, letterSpacing = 0.4.em, color = Ivory)
                    )
                    Box(Modifier.padding(vertical = 20.dp).size(width = 30.dp, height = 1.dp).background(Gold.copy(alpha = 0.6f)))
                    Text(
                        text = prayer,
                        textAlign = TextAlign.Center,
                        style = TextStyle(
                            fontFamily = CormorantGaramond,
                            fontStyle = FontStyle.Italic,
                            fontSize = 20.sp,
                            lineHeight = 29.sp,
                            color = IvoryLight
                        )
                    )
                    PillButton(
                        text = stringResource(R.string.meditate_with_letter),
                        onClick = { onMeditate(letter.id) },
                        modifier = Modifier.padding(top = 28.dp, bottom = 16.dp)
                    )
                    Spacer(Modifier.height(8.dp))
                }
            }
        }
    }
}
