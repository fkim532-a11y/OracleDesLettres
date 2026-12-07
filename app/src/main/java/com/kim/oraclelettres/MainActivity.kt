package com.kim.oraclelettres

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.lifecycle.lifecycleScope
import com.kim.oraclelettres.ui.components.StarryBackground
import com.kim.oraclelettres.navigation.AppNavigation
import com.kim.oraclelettres.notifications.Reminders
import kotlinx.coroutines.launch
import com.kim.oraclelettres.ui.theme.OracleLettresTheme

/** Largeur / hauteur la plus large d'un écran de l'appli : au-delà (tablette en largeur), une colonne. */
private const val PHONE_RATIO = 393f / 853f   // le téléphone de François, sur lequel tout est réglé

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Barres système transparentes, icônes claires : le ciel reste visible partout
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        // Les alarmes des rappels sont perdues si l'application a été arrêtée de force : on les remet
        lifecycleScope.launch { Reminders.syncAll(applicationContext) }
        // Ouverte depuis une notification : l'écran à ouvrir (une seule fois, pas après une recréation)
        val open = if (savedInstanceState == null) intent.getStringExtra(Reminders.EXTRA_OPEN) else null
        setContent {
            OracleLettresTheme {
                // Sur un grand écran tenu en largeur (tablette), l'appli garde les proportions d'un
                // téléphone : une colonne centrée, le ciel étoilé sur les côtés. Depuis Android 17,
                // le blocage en portrait est ignoré sur les écrans de 600 dp et plus (22/11).
                BoxWithConstraints(Modifier.fillMaxSize()) {
                    val columnWidth = minOf(maxWidth, maxHeight * PHONE_RATIO)
                    if (columnWidth < maxWidth) StarryBackground(Modifier.fillMaxSize())
                    Box(
                        Modifier.align(Alignment.Center).fillMaxHeight().width(columnWidth).clipToBounds()
                    ) {
                        AppNavigation(open = open)
                    }
                }
            }
        }
    }
}
