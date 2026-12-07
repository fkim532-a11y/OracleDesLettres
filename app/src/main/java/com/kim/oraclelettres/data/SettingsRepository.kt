package com.kim.oraclelettres.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.kim.oraclelettres.data.model.MeditationAmbiance
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.LocalDate

private val Context.dataStore by preferencesDataStore(name = "settings")

/** Les préférences gardées sur le téléphone (DataStore). */
object SettingsRepository {

    // Date (AAAA-MM-JJ) du dernier démarrage joué en entier
    private val LAST_FULL_STARTUP = stringPreferencesKey("last_full_startup")

    // Méditation : cloche au début et à la fin, vibration à chaque phase, temps restant affiché
    private val MEDITATION_SOUND = booleanPreferencesKey("meditation_sound")
    private val MEDITATION_VIBRATION = booleanPreferencesKey("meditation_vibration")
    private val MEDITATION_SHOW_TIME = booleanPreferencesKey("meditation_show_time")
    private val MEDITATION_AMBIANCE = stringPreferencesKey("meditation_ambiance")

    // Mon ciel : l'introduction a déjà été lue
    private val SKY_INTRO_SEEN = booleanPreferencesKey("sky_intro_seen")

    // Ma naissance : la date (AAAA-MM-JJ) et « né après le coucher du soleil », gardées seulement sur le téléphone
    private val BIRTH_DATE = stringPreferencesKey("birth_date")
    private val BIRTH_AFTER_SUNSET = booleanPreferencesKey("birth_after_sunset")

    /** La date de naissance et la case « après le coucher du soleil » ; null si elle n'est pas donnée. */
    fun birth(context: Context): Flow<Pair<LocalDate, Boolean>?> =
        context.dataStore.data.map { prefs ->
            prefs[BIRTH_DATE]?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
                ?.let { it to (prefs[BIRTH_AFTER_SUNSET] ?: false) }
        }

    suspend fun setBirth(context: Context, date: LocalDate, afterSunset: Boolean) {
        context.dataStore.edit {
            it[BIRTH_DATE] = date.toString()
            it[BIRTH_AFTER_SUNSET] = afterSunset
        }
    }

    /** « Effacer ma date » (réglages) : les portraits gardés dans le journal restent. */
    suspend fun clearBirth(context: Context) {
        context.dataStore.edit {
            it.remove(BIRTH_DATE)
            it.remove(BIRTH_AFTER_SUNSET)
        }
    }

    // Le pectoral : un premier tirage a déjà été fait (l'introduction se replie ensuite)
    private val BREASTPLATE_DRAWN_ONCE = booleanPreferencesKey("breastplate_drawn_once")

    suspend fun breastplateDrawnOnce(context: Context): Boolean =
        context.dataStore.data.first()[BREASTPLATE_DRAWN_ONCE] ?: false

    suspend fun setBreastplateDrawnOnce(context: Context) {
        context.dataStore.edit { it[BREASTPLATE_DRAWN_ONCE] = true }
    }

    // Mon ciel : le message des 22 chemins allumés a été montré
    private val SKY_COMPLETE_SEEN = booleanPreferencesKey("sky_complete_seen")

    suspend fun skyCompleteSeen(context: Context): Boolean =
        context.dataStore.data.first()[SKY_COMPLETE_SEEN] ?: false

    suspend fun setSkyCompleteSeen(context: Context) {
        context.dataStore.edit { it[SKY_COMPLETE_SEEN] = true }
    }

    suspend fun skyIntroSeen(context: Context): Boolean =
        context.dataStore.data.first()[SKY_INTRO_SEEN] ?: false

    suspend fun setSkyIntroSeen(context: Context) {
        context.dataStore.edit { it[SKY_INTRO_SEEN] = true }
    }

    fun meditationSound(context: Context): Flow<Boolean> =
        context.dataStore.data.map { it[MEDITATION_SOUND] ?: true }

    fun meditationVibration(context: Context): Flow<Boolean> =
        // Allumée par défaut (22/11, à la demande de François)
        context.dataStore.data.map { it[MEDITATION_VIBRATION] ?: true }

    fun meditationShowTime(context: Context): Flow<Boolean> =
        context.dataStore.data.map { it[MEDITATION_SHOW_TIME] ?: true }

    /** Fond sonore : Silence par défaut. */
    fun meditationAmbiance(context: Context): Flow<MeditationAmbiance> =
        context.dataStore.data.map { prefs ->
            MeditationAmbiance.entries.firstOrNull { it.name == prefs[MEDITATION_AMBIANCE] } ?: MeditationAmbiance.SILENCE
        }

    suspend fun setMeditationAmbiance(context: Context, ambiance: MeditationAmbiance) {
        context.dataStore.edit { it[MEDITATION_AMBIANCE] = ambiance.name }
    }

    suspend fun setMeditationSound(context: Context, on: Boolean) {
        context.dataStore.edit { it[MEDITATION_SOUND] = on }
    }

    suspend fun setMeditationVibration(context: Context, on: Boolean) {
        context.dataStore.edit { it[MEDITATION_VIBRATION] = on }
    }

    suspend fun setMeditationShowTime(context: Context, on: Boolean) {
        context.dataStore.edit { it[MEDITATION_SHOW_TIME] = on }
    }

    // Rappel de la lettre du jour : allumé ou non, et l'heure (minutes depuis minuit, 9 h par défaut)
    private val DAILY_REMINDER = booleanPreferencesKey("daily_reminder")
    private val DAILY_REMINDER_TIME = intPreferencesKey("daily_reminder_time")

    fun dailyReminder(context: Context): Flow<Boolean> =
        context.dataStore.data.map { it[DAILY_REMINDER] ?: false }

    fun dailyReminderTime(context: Context): Flow<Int> =
        context.dataStore.data.map { it[DAILY_REMINDER_TIME] ?: (9 * 60) }

    suspend fun setDailyReminder(context: Context, on: Boolean) {
        context.dataStore.edit { it[DAILY_REMINDER] = on }
    }

    suspend fun setDailyReminderTime(context: Context, minutes: Int) {
        context.dataStore.edit { it[DAILY_REMINDER_TIME] = minutes }
    }

    // Rappels de cohérence cardiaque : allumés ou non, et trois heures (8 h, 12 h, 18 h par défaut)
    private val COHERENCE_REMINDER = booleanPreferencesKey("coherence_reminder")
    private val COHERENCE_TIMES = listOf("coherence_time_1", "coherence_time_2", "coherence_time_3").map { intPreferencesKey(it) }
    val COHERENCE_DEFAULTS = listOf(8 * 60, 12 * 60, 18 * 60)

    fun coherenceReminder(context: Context): Flow<Boolean> =
        context.dataStore.data.map { it[COHERENCE_REMINDER] ?: false }

    fun coherenceTimes(context: Context): Flow<List<Int>> =
        context.dataStore.data.map { prefs -> COHERENCE_TIMES.mapIndexed { i, key -> prefs[key] ?: COHERENCE_DEFAULTS[i] } }

    suspend fun setCoherenceReminder(context: Context, on: Boolean) {
        context.dataStore.edit { it[COHERENCE_REMINDER] = on }
    }

    suspend fun setCoherenceTime(context: Context, slot: Int, minutes: Int) {
        context.dataStore.edit { it[COHERENCE_TIMES[slot]] = minutes }
    }

    // Rappel de l'anniversaire hébreu : allumé par défaut (il ne sert que si la date est donnée)
    private val BIRTHDAY_REMINDER = booleanPreferencesKey("birthday_reminder")

    fun birthdayReminder(context: Context): Flow<Boolean> =
        context.dataStore.data.map { it[BIRTHDAY_REMINDER] ?: true }

    suspend fun setBirthdayReminder(context: Context, on: Boolean) {
        context.dataStore.edit { it[BIRTHDAY_REMINDER] = on }
    }

    // Le prénom de l'utilisateur, pour signer ses partages (« Tirage de François ») ; vide = « Mon tirage »
    private val USER_NAME = stringPreferencesKey("user_name")

    fun userName(context: Context): Flow<String> =
        context.dataStore.data.map { it[USER_NAME] ?: "" }

    suspend fun setUserName(context: Context, name: String) {
        context.dataStore.edit { it[USER_NAME] = name }
    }

    // Démarrage : toujours passer l'animation (réglage)
    private val SKIP_STARTUP = booleanPreferencesKey("skip_startup")

    fun skipStartup(context: Context): Flow<Boolean> =
        context.dataStore.data.map { it[SKIP_STARTUP] ?: false }

    suspend fun setSkipStartup(context: Context, on: Boolean) {
        context.dataStore.edit { it[SKIP_STARTUP] = on }
    }

    // Démarrage : le tonnerre pendant que l'arbre se construit (22/11, allumé par défaut)
    private val STARTUP_THUNDER = booleanPreferencesKey("startup_thunder")

    fun startupThunder(context: Context): Flow<Boolean> =
        context.dataStore.data.map { it[STARTUP_THUNDER] ?: true }

    suspend fun setStartupThunder(context: Context, on: Boolean) {
        context.dataStore.edit { it[STARTUP_THUNDER] = on }
    }

    // Musique de fond après le tonnerre, coupée pendant les tirages (26/11, éteinte par défaut : elle peut gêner)
    private val BACKGROUND_MUSIC = booleanPreferencesKey("background_music")

    fun backgroundMusic(context: Context): Flow<Boolean> =
        context.dataStore.data.map { it[BACKGROUND_MUSIC] ?: false }

    suspend fun setBackgroundMusic(context: Context, on: Boolean) {
        context.dataStore.edit { it[BACKGROUND_MUSIC] = on }
    }

    // Musique des tirages : « Sacred Echoes » après le tintement de la lettre du jour et pendant le pectoral (07/12, allumée par défaut)
    private val REVEAL_MUSIC = booleanPreferencesKey("reveal_music")

    fun revealMusic(context: Context): Flow<Boolean> =
        context.dataStore.data.map { it[REVEAL_MUSIC] ?: true }

    suspend fun setRevealMusic(context: Context, on: Boolean) {
        context.dataStore.edit { it[REVEAL_MUSIC] = on }
    }

    // Bienvenue (07/12) : quatre pages à la toute première ouverture, avant l'Arbre de Vie
    private val WELCOME_SEEN = booleanPreferencesKey("welcome_seen")

    suspend fun welcomeSeen(context: Context): Boolean =
        context.dataStore.data.first()[WELCOME_SEEN] ?: false

    suspend fun setWelcomeSeen(context: Context, seen: Boolean) {
        context.dataStore.edit { it[WELCOME_SEEN] = seen }
    }

    suspend fun lastFullStartup(context: Context): String? =
        context.dataStore.data.first()[LAST_FULL_STARTUP]

    suspend fun setLastFullStartup(context: Context, date: String) {
        context.dataStore.edit { it[LAST_FULL_STARTUP] = date }
    }
}
