package com.kim.oraclelettres.ui.draw

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kim.oraclelettres.data.LetterRepository
import com.kim.oraclelettres.ui.components.LetterRevelation
import com.kim.oraclelettres.ui.components.StarryBackground
import com.kim.oraclelettres.ui.theme.Ivory

/**
 * Écran d'essai (version de test seulement) : la révélation de chaque lettre, une par une,
 * pour juger lettres et symboles. À retirer avant la publication.
 */
@Composable
fun RevelationTestScreen() {
    val context = LocalContext.current
    val letters = remember { LetterRepository.getLetters(context) }
    var index by remember { mutableIntStateOf(0) }
    val letter = letters[index]

    StarryBackground {
        // key : chaque changement de lettre relance toute l'animation
        key(index) {
            LetterRevelation(letter = letter, onOpenReading = {})
        }
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 8.dp)
        ) {
            val style = TextStyle(fontSize = 30.sp, color = Ivory.copy(alpha = 0.7f))
            Text("‹", style = style, modifier = Modifier
                .clickable { index = (index + letters.size - 1) % letters.size }
                .padding(horizontal = 20.dp, vertical = 4.dp))
            Text("${index + 1} / ${letters.size}", style = TextStyle(fontSize = 14.sp, color = Ivory.copy(alpha = 0.6f)))
            Text("›", style = style, modifier = Modifier
                .clickable { index = (index + 1) % letters.size }
                .padding(horizontal = 20.dp, vertical = 4.dp))
        }
    }
}
