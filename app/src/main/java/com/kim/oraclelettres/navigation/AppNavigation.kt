package com.kim.oraclelettres.navigation

import android.content.pm.ApplicationInfo
import androidx.compose.runtime.Composable
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import com.kim.oraclelettres.data.SettingsRepository
import com.kim.oraclelettres.ui.components.StarryBackground
import com.kim.oraclelettres.ui.welcome.WelcomeScreen
import kotlinx.coroutines.launch
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.kim.oraclelettres.notifications.Reminders
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.kim.oraclelettres.ui.draw.DrawScreen
import com.kim.oraclelettres.ui.draw.RevelationTestScreen
import com.kim.oraclelettres.ui.gallery.GalleryScreen
import com.kim.oraclelettres.data.model.MeditationRhythm
import com.kim.oraclelettres.ui.home.HomeScreen
import com.kim.oraclelettres.ui.meditation.MeditationPrepScreen
import com.kim.oraclelettres.ui.meditation.MeditationSessionScreen
import com.kim.oraclelettres.ui.journal.JournalDetailScreen
import com.kim.oraclelettres.ui.journal.JournalScreen
import com.kim.oraclelettres.ui.journal.MeditationDetailScreen
import com.kim.oraclelettres.ui.sky.SkyScreen
import com.kim.oraclelettres.ui.breastplate.BreastplateScreen
import com.kim.oraclelettres.ui.letter.LetterDetailScreen
import com.kim.oraclelettres.ui.name.NameScreen
import com.kim.oraclelettres.ui.myletters.MyLettersScreen
import com.kim.oraclelettres.ui.prayers.PrayerScreen
import com.kim.oraclelettres.ui.prayers.PrayersScreen
import com.kim.oraclelettres.ui.birth.BirthScreen
import com.kim.oraclelettres.ui.settings.SettingsScreen
import com.kim.oraclelettres.ui.about.AboutScreen
import com.kim.oraclelettres.ui.components.BackgroundMusicEffect

object Routes {
    const val HOME = "home"
    const val WELCOME = "welcome"   // 07/12 : à la toute première ouverture, avant l'Arbre de Vie
    const val DRAW = "draw"
    const val GALLERY = "gallery"
    const val LETTER = "letter/{letterId}"
    const val REVELATION_TEST = "revelation_test"   // version de test seulement
    const val MEDITATE = "meditate?letterId={letterId}&coherence={coherence}"
    const val MEDITATION_SESSION = "meditation/{letterId}/{minutes}/{rhythm}"
    const val JOURNAL = "journal"
    const val BREASTPLATE = "breastplate"
    const val NAME = "name"
    const val MY_LETTERS = "my_letters"
    const val PRAYERS = "prayers"
    const val PRAYER = "prayer/{letterId}"
    const val BIRTH = "birth?edit={edit}&other={other}"
    const val SETTINGS = "settings"
    const val ABOUT = "about"
    const val SKY = "sky?light={light}"
    const val JOURNAL_DETAIL = "journal/{drawId}"
    const val MEDITATION_DETAIL = "journal/meditation/{meditationId}"
    fun letter(id: Int) = "letter/$id"
    fun prayer(id: Int) = "prayer/$id"
    fun journalDetail(id: Long) = "journal/$id"
    fun meditationDetail(id: Long) = "journal/meditation/$id"
    fun birth(edit: Boolean = false, other: Boolean = false) = "birth?edit=$edit&other=$other"
    fun sky(light: Int = 0) = "sky?light=$light"
    fun meditate(letterId: Int = 0, coherence: Boolean = false) = "meditate?letterId=$letterId&coherence=$coherence"
    fun meditationSession(letterId: Int, minutes: Int, rhythm: MeditationRhythm) = "meditation/$letterId/$minutes/${rhythm.name}"
}

@Composable
fun AppNavigation(open: String? = null) {
    val navController = rememberNavController()
    // Ouverte depuis une notification : l'écran demandé, par-dessus l'accueil (le retour y ramène)
    var pendingOpen by rememberSaveable { mutableStateOf(open) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    // Premier écran : la bienvenue tant qu'elle n'a pas été vue, sinon l'accueil (lu une seule fois)
    var start by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) {
        if (start == null) start = if (SettingsRepository.welcomeSeen(context)) Routes.HOME else Routes.WELCOME
    }
    // Vrai seulement pour la version de test installée depuis Android Studio
    val isDebug = (LocalContext.current.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0

    // La musique de fond suit l'écran affiché (coupée pendant les tirages)
    BackgroundMusicEffect(navController)

    val startDestination = start ?: run {
        StarryBackground()   // le ciel seul, le temps de lire le réglage
        return
    }

    // Fin de la bienvenue : elle ne reviendra plus ; puis l'accueil (et son Arbre de Vie) ou la date de naissance
    fun leaveWelcome(to: String) {
        scope.launch {
            SettingsRepository.setWelcomeSeen(context, true)
            navController.navigate(to) { popUpTo(Routes.WELCOME) { inclusive = true } }
        }
    }
    // Venue de la bienvenue, la naissance est le premier écran : le retour mène à l'accueil
    // Retour protégé (07/12) : deux appuis rapides sur ← retiraient aussi l'accueil et laissaient
    // le ciel vide. On ne revient en arrière que si l'écran affiché est stable et a un écran derrière lui.
    val goBack: () -> Unit = {
        val current = navController.currentBackStackEntry
        if (current?.lifecycle?.currentState == Lifecycle.State.RESUMED && navController.previousBackStackEntry != null) {
            navController.popBackStack()
        }
    }
    val birthBackToHome = { navController.navigate(Routes.HOME) { popUpTo(Routes.BIRTH) { inclusive = true } } }

    NavHost(navController = navController, startDestination = startDestination) {
        composable(Routes.WELCOME) {
            WelcomeScreen(
                onFinish = { leaveWelcome(Routes.HOME) },
                onBirth = { leaveWelcome(Routes.birth()) }
            )
        }
        composable(Routes.HOME) {
            HomeScreen(
                onDailyLetter = { navController.navigate(Routes.DRAW) },
                onGallery = { navController.navigate(Routes.GALLERY) },
                onJournal = { navController.navigate(Routes.JOURNAL) },
                onMeditate = { navController.navigate(Routes.meditate()) },
                onSky = { navController.navigate(Routes.sky()) },
                onBreastplate = { navController.navigate(Routes.BREASTPLATE) },
                onPrayers = { navController.navigate(Routes.PRAYERS) },
                onMyLetters = { navController.navigate(Routes.MY_LETTERS) },
                onSettings = { navController.navigate(Routes.SETTINGS) },
                onAbout = { navController.navigate(Routes.ABOUT) },
                onRevelationTest = if (isDebug) {
                    { navController.navigate(Routes.REVELATION_TEST) }
                } else null
            )
        }
        composable(Routes.REVELATION_TEST) {
            RevelationTestScreen()
        }
        composable(Routes.DRAW) {
            DrawScreen(
                onBack = goBack,
                onMeditate = { id -> navController.navigate(Routes.meditate(id)) }
            )
        }
        composable(
            route = Routes.MEDITATE,
            arguments = listOf(
                navArgument("letterId") { type = NavType.IntType; defaultValue = 0 },
                navArgument("coherence") { type = NavType.BoolType; defaultValue = false }
            )
        ) {
            MeditationPrepScreen(
                onBack = goBack,
                onStart = { id, minutes, rhythm -> navController.navigate(Routes.meditationSession(id, minutes, rhythm)) }
            )
        }
        composable(
            route = Routes.MEDITATION_SESSION,
            arguments = listOf(
                navArgument("letterId") { type = NavType.IntType },
                navArgument("minutes") { type = NavType.IntType },
                navArgument("rhythm") { type = NavType.StringType }
            )
        ) {
            MeditationSessionScreen(
                onBack = goBack,
                // Le ciel s'ouvre par-dessus l'accueil : en revenant, on retrouve l'accueil
                onSky = { id -> navController.navigate(Routes.sky(id)) { popUpTo(Routes.HOME) } }
            )
        }
        composable(
            route = Routes.SKY,
            arguments = listOf(navArgument("light") { type = NavType.IntType; defaultValue = 0 })
        ) {
            SkyScreen(
                onBack = goBack,
                onMeditate = { id -> navController.navigate(Routes.meditate(id)) },
                isDebug = isDebug
            )
        }
        composable(Routes.BREASTPLATE) {
            BreastplateScreen(
                onBack = goBack,
                onMeditate = { id -> navController.navigate(Routes.meditate(id)) }
            )
        }
        composable(Routes.MY_LETTERS) {
            MyLettersScreen(
                onBack = goBack,
                onName = { navController.navigate(Routes.NAME) },
                onBirth = { navController.navigate(Routes.birth()) },
                onOtherBirth = { navController.navigate(Routes.birth(other = true)) }
            )
        }
        composable(Routes.PRAYERS) {
            PrayersScreen(
                onBack = goBack,
                onOpen = { id -> navController.navigate(Routes.prayer(id)) }
            )
        }
        composable(
            route = Routes.PRAYER,
            arguments = listOf(navArgument("letterId") { type = NavType.IntType })
        ) {
            PrayerScreen(
                onBack = goBack,
                onMeditate = { id -> navController.navigate(Routes.meditate(id)) }
            )
        }
        composable(Routes.NAME) {
            NameScreen(onBack = goBack)
        }
        composable(
            route = Routes.BIRTH,
            arguments = listOf(
                navArgument("edit") { type = NavType.BoolType; defaultValue = false },
                navArgument("other") { type = NavType.BoolType; defaultValue = false }
            )
        ) {
            val isRoot = navController.previousBackStackEntry == null
            BackHandler(enabled = isRoot, onBack = birthBackToHome)
            BirthScreen(
                onBack = { if (isRoot) birthBackToHome() else goBack() },
                onMeditate = { id -> navController.navigate(Routes.meditate(id)) }
            )
        }
        composable(Routes.SETTINGS) {
            SettingsScreen(
                onBack = goBack,
                onBirth = { edit -> navController.navigate(Routes.birth(edit)) },
                // Version de test : rejouer la bienvenue comme à la première ouverture
                onWelcomeTest = if (isDebug) {
                    {
                        scope.launch {
                            SettingsRepository.setWelcomeSeen(context, false)
                            navController.navigate(Routes.WELCOME) { popUpTo(navController.graph.id) { inclusive = true } }
                        }
                    }
                } else null
            )
        }
        composable(Routes.ABOUT) {
            AboutScreen(onBack = goBack)
        }
        composable(Routes.JOURNAL) {
            JournalScreen(
                onBack = goBack,
                onOpen = { id -> navController.navigate(Routes.journalDetail(id)) },
                onOpenMeditation = { id -> navController.navigate(Routes.meditationDetail(id)) }
            )
        }
        composable(
            route = Routes.MEDITATION_DETAIL,
            arguments = listOf(navArgument("meditationId") { type = NavType.LongType })
        ) {
            MeditationDetailScreen(onBack = goBack)
        }
        composable(
            route = Routes.JOURNAL_DETAIL,
            arguments = listOf(navArgument("drawId") { type = NavType.LongType })
        ) {
            JournalDetailScreen(
                onBack = goBack,
                onMeditate = { id -> navController.navigate(Routes.meditate(id)) }
            )
        }
        composable(Routes.GALLERY) {
            GalleryScreen(onBack = goBack, onLetterClick = { id -> navController.navigate(Routes.letter(id)) })
        }
        composable(
            route = Routes.LETTER,
            arguments = listOf(navArgument("letterId") { type = NavType.IntType })
        ) {
            LetterDetailScreen(
                onBack = goBack,
                onMeditate = { id -> navController.navigate(Routes.meditate(id)) }
            )
        }
    }

    // Après le NavHost, jamais avant (29/12) : naviguer avant que ses écrans existent fermait l'appli
    LaunchedEffect(pendingOpen) {
        when (pendingOpen) {
            Reminders.OPEN_DRAW -> navController.navigate(Routes.DRAW)
            Reminders.OPEN_COHERENCE -> navController.navigate(Routes.meditate(coherence = true))
            // « meditate:16 » (anniversaire hébreu) : la préparation avec cette lettre
            else -> pendingOpen?.takeIf { it.startsWith(Reminders.OPEN_MEDITATE) }
                ?.removePrefix(Reminders.OPEN_MEDITATE)?.toIntOrNull()
                ?.let { navController.navigate(Routes.meditate(it)) }
        }
        pendingOpen = null
    }
}
