package com.kim.oraclelettres.notifications

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.kim.oraclelettres.MainActivity
import com.kim.oraclelettres.R
import com.kim.oraclelettres.data.BirthRepository
import com.kim.oraclelettres.data.LetterRepository
import com.kim.oraclelettres.data.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * Les rappels : une alarme Android par rappel, reprogrammée chaque jour, au démarrage du téléphone
 * et à chaque ouverture de l'application. Pas de WorkManager : il aurait ajouté des permissions,
 * dont l'état du réseau, pour une application sans Internet (comme le Carnet de Potager).
 * L'heure n'est pas exacte à la minute : 10 minutes de marge (décision du 18/11).
 */
object Reminders {

    private const val CHANNEL = "rappels"
    private const val EXTRA_KIND = "kind"
    private const val WINDOW_MS = 10 * 60_000L

    /** Ce que la notification ouvre (lu par MainActivity). */
    const val EXTRA_OPEN = "open"
    const val OPEN_DRAW = "draw"
    const val OPEN_COHERENCE = "coherence"
    /** « meditate:16 » : la préparation de la méditation avec la lettre 16. */
    const val OPEN_MEDITATE = "meditate:"

    /** L'heure du rappel d'anniversaire hébreu : le matin du jour civil. */
    const val BIRTHDAY_MINUTES = 9 * 60

    /** Un rappel ; [code] distingue les alarmes et les notifications. */
    enum class Kind(val code: Int) { DAILY(1), COHERENCE_1(2), COHERENCE_2(3), COHERENCE_3(4), BIRTHDAY(5) }

    private val COHERENCE = listOf(Kind.COHERENCE_1, Kind.COHERENCE_2, Kind.COHERENCE_3)

    /** Reprogramme tous les rappels d'après les réglages (allumés ou éteints). */
    suspend fun syncAll(context: Context) {
        syncDaily(context)
        syncCoherence(context)
        syncBirthday(context)
    }

    /** L'anniversaire hébreu : le matin de la prochaine date, si le rappel est allumé et la date donnée. */
    suspend fun syncBirthday(context: Context) {
        val app = context.applicationContext
        val birth = SettingsRepository.birth(app).first()
        if (birth == null || !SettingsRepository.birthdayReminder(app).first()) {
            cancel(app, Kind.BIRTHDAY)
            return
        }
        val at = birthdayTrigger(LocalDateTime.now()) { from -> BirthRepository.portrait(app, birth.first, birth.second, from).nextAnniversary }
        scheduleAt(app, Kind.BIRTHDAY, at)
    }

    /**
     * Le moment du rappel d'anniversaire : [next] donne le prochain anniversaire à partir d'un jour (inclus).
     * Si c'est aujourd'hui mais que l'heure est passée, on prend le suivant.
     */
    fun birthdayTrigger(now: LocalDateTime, next: (LocalDate) -> LocalDate): LocalDateTime {
        val today = now.toLocalDate()
        val at = next(today).atStartOfDay().plusMinutes(BIRTHDAY_MINUTES.toLong())
        return if (at.isAfter(now)) at else next(today.plusDays(1)).atStartOfDay().plusMinutes(BIRTHDAY_MINUTES.toLong())
    }

    suspend fun syncCoherence(context: Context) {
        val app = context.applicationContext
        val on = SettingsRepository.coherenceReminder(app).first()
        val times = SettingsRepository.coherenceTimes(app).first()
        COHERENCE.forEachIndexed { i, kind -> if (on) schedule(app, kind, times[i]) else cancel(app, kind) }
    }

    suspend fun syncDaily(context: Context) {
        val app = context.applicationContext
        if (SettingsRepository.dailyReminder(app).first()) {
            schedule(app, Kind.DAILY, SettingsRepository.dailyReminderTime(app).first())
        } else {
            cancel(app, Kind.DAILY)
        }
    }

    /** La prochaine fois où il sera [minutes] (minutes depuis minuit) : aujourd'hui si ce n'est pas passé, sinon demain. */
    fun nextTrigger(minutes: Int, now: LocalDateTime = LocalDateTime.now()): LocalDateTime {
        val today = LocalDate.from(now).atStartOfDay().plusMinutes(minutes.toLong())
        return if (today.isAfter(now)) today else today.plusDays(1)
    }

    private fun schedule(context: Context, kind: Kind, minutes: Int) = scheduleAt(context, kind, nextTrigger(minutes))

    private fun scheduleAt(context: Context, kind: Kind, time: LocalDateTime) {
        val at = time.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val alarms = context.getSystemService(AlarmManager::class.java)
        // Une marge de 10 minutes, sans permission d'alarme exacte. (setAndAllowWhileIdle laissait
        // jusqu'à une heure de retard pour une alarme posée la veille.) En veille profonde, Android
        // peut attendre son prochain réveil.
        alarms.setWindow(AlarmManager.RTC_WAKEUP, at, WINDOW_MS, alarmIntent(context, kind))
    }

    private fun cancel(context: Context, kind: Kind) {
        context.getSystemService(AlarmManager::class.java).cancel(alarmIntent(context, kind))
    }

    private fun alarmIntent(context: Context, kind: Kind): PendingIntent =
        PendingIntent.getBroadcast(
            context, kind.code,
            Intent(context, ReminderReceiver::class.java).putExtra(EXTRA_KIND, kind.name),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    /** Affiche la notification du rappel (rien si les notifications sont refusées). */
    suspend fun show(context: Context, kind: Kind) {
        val manager = NotificationManagerCompat.from(context)
        if (!manager.areNotificationsEnabled()) return
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL, context.getString(R.string.notif_channel), NotificationManager.IMPORTANCE_DEFAULT)
        )
        val (text, open) = when (kind) {
            Kind.DAILY -> context.getString(R.string.notif_daily) to OPEN_DRAW
            Kind.COHERENCE_1, Kind.COHERENCE_2, Kind.COHERENCE_3 -> context.getString(R.string.notif_coherence) to OPEN_COHERENCE
            Kind.BIRTHDAY -> {
                val birth = SettingsRepository.birth(context).first() ?: return
                val id = BirthRepository.portrait(context, birth.first, birth.second).month.letter
                val name = LetterRepository.getLetter(context, id)?.name ?: ""
                context.getString(R.string.notif_birthday, name) to OPEN_MEDITATE + id
            }
        }
        val tap = PendingIntent.getActivity(
            context, kind.code,
            Intent(context, MainActivity::class.java)
                .putExtra(EXTRA_OPEN, open)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(context.getString(R.string.app_name))
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(tap)
            .setAutoCancel(true)
            .build()
        try {
            manager.notify(kind.code, notification)
        } catch (_: SecurityException) {
            // permission retirée entre-temps
        }
    }

    fun kindOf(intent: Intent): Kind? = intent.getStringExtra(EXTRA_KIND)?.let { name -> Kind.entries.firstOrNull { it.name == name } }
}

/** Reçoit les alarmes des rappels, et le redémarrage du téléphone (les alarmes y sont perdues). */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                Reminders.kindOf(intent)?.let { Reminders.show(context, it) }
                Reminders.syncAll(context)   // le rappel de demain, ou tous après un redémarrage
            } finally {
                pending.finish()
            }
        }
    }
}
