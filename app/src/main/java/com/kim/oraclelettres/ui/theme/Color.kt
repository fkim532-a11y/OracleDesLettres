package com.kim.oraclelettres.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Fond de nuit (dégradé radial : centre → bords)
val NightCenter = Color(0xFF101233)
val NightMiddle = Color(0xFF090A20)
val NightEdge = Color(0xFF040510)

// Or, réservé à la lettre
val GoldLight = Color(0xFFEED48A)
val Gold = Color(0xFFC9A44C)
val GoldDark = Color(0xFF9C7426)
val GoldParticle = Color(0xFFF3D98B)

// Dégradé vertical de la lettre : « or poli », bandes claires et sombres comme un reflet de métal
// (choisi sur planche le 20/11 ; avant : GoldLight → Gold → GoldDark)
val GoldBrush = Brush.verticalGradient(
    0f to Color(0xFFFFF3C4),
    0.28f to Color(0xFFF0C95A),
    0.5f to Color(0xFFA9781E),
    0.62f to Color(0xFFE7B94A),
    0.8f to Color(0xFFFBE29A),
    1f to Color(0xFF9A6B17)
)

// Ivoire, pour les noms et les textes
val Ivory = Color(0xFFD9CFB6)
val IvoryLight = Color(0xFFEFE6D2)

// Couleurs des trois groupes, jeu « franches » choisi sur planche le 18/11
// (feu des mères, ciel des doubles, émeraude des simples) : anneaux, halos, libellés
val AccentMother = Color(0xFFE0623A)
val AccentDouble = Color(0xFF4C93F0)
val AccentSimple = Color(0xFF38B47C)
