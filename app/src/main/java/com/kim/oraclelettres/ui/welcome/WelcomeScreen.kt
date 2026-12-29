package com.kim.oraclelettres.ui.welcome

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Text
import com.kim.oraclelettres.R
import com.kim.oraclelettres.data.SettingsRepository
import com.kim.oraclelettres.ui.components.StarryBackground
import com.kim.oraclelettres.ui.draw.PillButton
import com.kim.oraclelettres.ui.home.FooterIcon
import com.kim.oraclelettres.ui.home.drawFooterIcon
import com.kim.oraclelettres.ui.letter.bodyStyle
import com.kim.oraclelettres.ui.theme.CormorantGaramond
import com.kim.oraclelettres.ui.theme.FrankRuhlLibre
import com.kim.oraclelettres.ui.theme.Gold
import com.kim.oraclelettres.ui.theme.GoldBrush
import com.kim.oraclelettres.ui.theme.GoldLight
import com.kim.oraclelettres.ui.theme.GoldParticle
import com.kim.oraclelettres.ui.theme.Ivory
import com.kim.oraclelettres.ui.theme.IvoryLight
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

private const val PAGES = 4

/**
 * La bienvenue (07/12) : quatre pages à la toute première ouverture, avant l'Arbre de Vie.
 * Les lettres, tirer, méditer, puis les lettres de naissance et les réglages.
 * « Passer », « Plus tard » et « Commencer » mènent à l'accueil ; « Donner ma date » à la saisie.
 */
@Composable
fun WelcomeScreen(onFinish: () -> Unit, onBirth: () -> Unit) {
    val context = LocalContext.current
    val pager = rememberPagerState { PAGES }
    val scope = rememberCoroutineScope()
    // Date déjà donnée (une mise à jour) : pas de bouton pour la donner
    val birthGiven = remember(context) { SettingsRepository.birth(context).map { it != null } }   // une seule lecture
    val hasBirth by birthGiven.collectAsState(initial = null)

    // Le retour recule d'une page ; depuis la première, il mène à l'accueil
    BackHandler {
        if (pager.currentPage > 0) scope.launch { pager.animateScrollToPage(pager.currentPage - 1) } else onFinish()
    }

    // Le temps de la page 2 (5 s) ; la lumière derrière le mot, essayée le 07/12, a été retirée (« sapin de Noël »)
    val lightT by rememberInfiniteTransition(label = "lighting").animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(5000, easing = LinearEasing)),
        label = "t"
    )

    StarryBackground {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // « Passer », en haut à droite (pas sur la dernière page : ses boutons suffisent)
            Box(Modifier.fillMaxWidth().height(48.dp)) {
                if (pager.currentPage < PAGES - 1) {
                    Text(
                        text = stringResource(R.string.welcome_skip),
                        style = TextStyle(fontFamily = CormorantGaramond, fontSize = 17.sp, letterSpacing = 0.05.em, color = Ivory.copy(alpha = 0.75f)),
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .clickable(onClick = onFinish)
                            .padding(horizontal = 20.dp, vertical = 12.dp)
                    )
                }
            }

            HorizontalPager(state = pager, modifier = Modifier.weight(1f)) { page ->
                WelcomePage(page, lightT)
            }

            // Les petits points de la page
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(vertical = 10.dp)) {
                repeat(PAGES) { i ->
                    Box(
                        Modifier
                            .size(if (i == pager.currentPage) 9.dp else 7.dp)
                            .clip(CircleShape)
                            .background(if (i == pager.currentPage) GoldLight else Gold.copy(alpha = 0.35f))
                    )
                }
            }

            // Les boutons : « Suivant » ; à la dernière page, la date de naissance ou « Commencer »
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.height(104.dp)
            ) {
                when {
                    pager.currentPage < PAGES - 1 -> PillButton(
                        text = stringResource(R.string.welcome_next),
                        onClick = { scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } }
                    )
                    hasBirth == false -> {
                        PillButton(text = stringResource(R.string.welcome_birth_button), onClick = onBirth)
                        Text(
                            text = stringResource(R.string.welcome_later),
                            style = TextStyle(fontFamily = CormorantGaramond, fontSize = 17.sp, color = Ivory.copy(alpha = 0.75f)),
                            modifier = Modifier
                                .clickable(onClick = onFinish)
                                .padding(horizontal = 20.dp, vertical = 12.dp)
                        )
                    }
                    hasBirth == true -> PillButton(text = stringResource(R.string.welcome_start), onClick = onFinish)
                }
            }
        }
    }
}

/** Une page : l'illustration, le titre, le texte. */
@Composable
private fun WelcomePage(page: Int, t: Float) {
    val (title, text) = when (page) {
        0 -> R.string.welcome_1_title to R.string.welcome_1_text
        1 -> R.string.welcome_2_title to R.string.welcome_2_text
        2 -> R.string.welcome_3_title to R.string.welcome_3_text
        else -> R.string.welcome_4_title to R.string.welcome_4_text
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 28.dp)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth().height(170.dp)) {
            when (page) {
                0 -> GoldLetter("א")
                1 -> LettersLighting(t)
                2 -> BreathingLetter()
                else -> Canvas(Modifier.size(72.dp)) { drawFooterIcon(FooterIcon.GEAR) }
            }
        }
        Text(
            text = stringResource(title).uppercase(),
            textAlign = TextAlign.Center,
            style = TextStyle(
                fontFamily = CormorantGaramond,
                fontWeight = FontWeight.Medium,
                fontSize = 20.sp,
                letterSpacing = 0.2.em,
                color = GoldLight
            )
        )
        Spacer(Modifier.height(14.dp))
        Text(text = stringResource(text), textAlign = TextAlign.Center, style = bodyStyle().copy(color = IvoryLight, fontSize = 18.sp, lineHeight = 25.sp))
        if (page == PAGES - 1) {
            // Les réglages, avec « Réglages » en évidence
            val settings = stringResource(R.string.welcome_4_settings)
            val word = stringResource(R.string.menu_settings)
            val at = settings.indexOf(word)
            Spacer(Modifier.height(16.dp))
            Text(
                text = buildAnnotatedString {
                    if (at < 0) append(settings) else {
                        append(settings.substring(0, at))
                        withStyle(SpanStyle(color = GoldLight, fontWeight = FontWeight.SemiBold)) { append(word) }
                        append(settings.substring(at + word.length))
                    }
                },
                textAlign = TextAlign.Center,
                style = bodyStyle().copy(color = Ivory.copy(alpha = 0.85f), fontSize = 17.sp, lineHeight = 24.sp)
            )
        }
        Spacer(Modifier.height(16.dp))
    }
}

/** Une lettre en or, avec un halo doux. */
@Composable
private fun GoldLetter(char: String, glow: Float = 0.6f, modifier: Modifier = Modifier) {
    Text(
        text = char,
        style = TextStyle(
            brush = GoldBrush,
            fontFamily = FrankRuhlLibre,
            fontWeight = FontWeight.Bold,
            fontSize = 100.sp,
            shadow = Shadow(GoldParticle.copy(alpha = 0.25f + 0.5f * glow), blurRadius = 20f + 50f * glow)
        ),
        modifier = modifier
    )
}

/**
 * Page 2 : les trois lettres de אור, « la lumière », s'allument l'une après l'autre (de droite à gauche).
 * 07/12 : un rayon de lumière descend du ciel sur le mot, et un reflet glisse le long des lettres.
 */
@Composable
private fun LettersLighting(t: Float) {
    // Le reflet : de droite à gauche pendant que les lettres s'allument (0 → 1)
    val sweep = ((t - 0.06f) / 0.55f).coerceIn(0f, 1f)

    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        // calque à part pour que le reflet ne se pose que sur les lettres (SrcAtop) ;
                        // la marge garde le halo entier (un calque trop juste le coupait en rectangle)
                        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                        .drawWithContent {
                            drawContent()
                            if (sweep in 0.001f..0.999f) {
                                val band = 34.dp.toPx()
                                val x = size.width * (1f - sweep)   // de droite à gauche
                                drawRect(
                                    brush = Brush.horizontalGradient(
                                        0f to Color.Transparent,
                                        0.5f to Color(0xFFFFF4D0).copy(alpha = 0.85f),
                                        1f to Color.Transparent,
                                        startX = x - band, endX = x + band
                                    ),
                                    blendMode = BlendMode.SrcAtop
                                )
                            }
                        }
                        .padding(horizontal = 30.dp, vertical = 24.dp)
                ) {
                    listOf("א", "ו", "ר").forEachIndexed { i, c ->
                        // chaque lettre s'allume à son tour, toutes restent allumées, puis s'éteignent ensemble
                        val on = ((t - 0.08f - i * 0.2f) / 0.12f).coerceIn(0f, 1f) * ((0.95f - t) / 0.1f).coerceIn(0f, 1f)
                        Text(
                            text = c,
                            // la transparence sur le dégradé, pas sur un calque : un calque coupait le halo en rectangle
                            style = TextStyle(
                                brush = GoldBrush,
                                alpha = 0.4f + 0.6f * on,
                                fontFamily = FrankRuhlLibre,
                                fontWeight = FontWeight.Bold,
                                fontSize = 64.sp,
                                // 07/12 : plus lumineuses (allumées : halo plus fort ; éteintes : encore visibles)
                                shadow = Shadow(GoldParticle.copy(alpha = 0.35f + 0.65f * on), blurRadius = 20f + 60f * on)
                            )
                        )
                    }
                }
            }
            // La légende : le mot et son sens
            Text(
                text = stringResource(R.string.welcome_2_caption),
                style = TextStyle(fontFamily = CormorantGaramond, fontStyle = FontStyle.Italic, fontSize = 17.sp, color = Ivory.copy(alpha = 0.8f)),
                modifier = Modifier.offset(y = (-18).dp)   // remontée sous le mot (la marge du reflet l'éloignait)
            )
        }
    }
}

/** Page 3 : Hé, la lettre du souffle, grandit et rapetisse comme une respiration douce. */
@Composable
private fun BreathingLetter() {
    val b by rememberInfiniteTransition(label = "breath").animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(4000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "b"
    )
    GoldLetter("ה", glow = b, modifier = Modifier.graphicsLayer { val s = 0.85f + 0.3f * b; scaleX = s; scaleY = s })
}
