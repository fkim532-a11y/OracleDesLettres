package com.kim.oraclelettres.ui.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.kim.oraclelettres.data.SettingsRepository
import com.kim.oraclelettres.notifications.Reminders
import com.kim.oraclelettres.data.BirthRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

/** Les réglages : tous gardés dans DataStore, au même endroit que les écrans qui les utilisent. */
class SettingsViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application

    /** La date de naissance et « après le coucher du soleil » ; null si elle n'est pas donnée. */
    val birth: StateFlow<Pair<LocalDate, Boolean>?> =
        SettingsRepository.birth(app).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val skipStartup: StateFlow<Boolean> =
        SettingsRepository.skipStartup(app).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    val sound: StateFlow<Boolean> =
        SettingsRepository.meditationSound(app).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)

    val vibration: StateFlow<Boolean> =
        SettingsRepository.meditationVibration(app).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)

    val showTime: StateFlow<Boolean> =
        SettingsRepository.meditationShowTime(app).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)

    val dailyReminder: StateFlow<Boolean> =
        SettingsRepository.dailyReminder(app).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    val dailyReminderTime: StateFlow<Int> =
        SettingsRepository.dailyReminderTime(app).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 9 * 60)

    /** Chaque changement reprogramme l'alarme. */
    fun setDailyReminder(on: Boolean) = viewModelScope.launch {
        SettingsRepository.setDailyReminder(app, on)
        Reminders.syncDaily(app)
    }

    fun setDailyReminderTime(minutes: Int) = viewModelScope.launch {
        SettingsRepository.setDailyReminderTime(app, minutes)
        Reminders.syncDaily(app)
    }

    val coherenceReminder: StateFlow<Boolean> =
        SettingsRepository.coherenceReminder(app).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    val coherenceTimes: StateFlow<List<Int>> =
        SettingsRepository.coherenceTimes(app).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsRepository.COHERENCE_DEFAULTS)

    fun setCoherenceReminder(on: Boolean) = viewModelScope.launch {
        SettingsRepository.setCoherenceReminder(app, on)
        Reminders.syncCoherence(app)
    }

    fun setCoherenceTime(slot: Int, minutes: Int) = viewModelScope.launch {
        SettingsRepository.setCoherenceTime(app, slot, minutes)
        Reminders.syncCoherence(app)
    }

    /** Le prénom qui signe les partages ; null tant qu'il n'est pas lu. */
    private val _userName = MutableStateFlow<String?>(null)
    val userName: StateFlow<String?> = _userName.asStateFlow()

    init {
        viewModelScope.launch { _userName.value = SettingsRepository.userName(app).first() }
    }

    fun setUserName(name: String) {
        _userName.value = name
        viewModelScope.launch { SettingsRepository.setUserName(app, name.trim()) }
    }

    fun setSkipStartup(on: Boolean) = viewModelScope.launch { SettingsRepository.setSkipStartup(app, on) }

    val startupThunder: StateFlow<Boolean> =
        SettingsRepository.startupThunder(app).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)

    fun setStartupThunder(on: Boolean) = viewModelScope.launch { SettingsRepository.setStartupThunder(app, on) }

    val backgroundMusic: StateFlow<Boolean> =
        SettingsRepository.backgroundMusic(app).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    fun setBackgroundMusic(on: Boolean) = viewModelScope.launch { SettingsRepository.setBackgroundMusic(app, on) }

    val revealMusic: StateFlow<Boolean> =
        SettingsRepository.revealMusic(app).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)

    fun setRevealMusic(on: Boolean) = viewModelScope.launch { SettingsRepository.setRevealMusic(app, on) }
    fun setSound(on: Boolean) = viewModelScope.launch { SettingsRepository.setMeditationSound(app, on) }
    fun setVibration(on: Boolean) = viewModelScope.launch { SettingsRepository.setMeditationVibration(app, on) }
    fun setShowTime(on: Boolean) = viewModelScope.launch { SettingsRepository.setMeditationShowTime(app, on) }
    fun clearBirth() = viewModelScope.launch {
        SettingsRepository.clearBirth(app)
        Reminders.syncBirthday(app)
    }

    val birthdayReminder: StateFlow<Boolean> =
        SettingsRepository.birthdayReminder(app).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)

    /** Le prochain anniversaire hébreu (affiché sous l'interrupteur) ; null sans date. */
    val nextBirthday: StateFlow<LocalDate?> = SettingsRepository.birth(app)
        .map { b -> b?.let { BirthRepository.portrait(app, it.first, it.second).nextAnniversary } }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun setBirthdayReminder(on: Boolean) = viewModelScope.launch {
        SettingsRepository.setBirthdayReminder(app, on)
        Reminders.syncBirthday(app)
    }
}
