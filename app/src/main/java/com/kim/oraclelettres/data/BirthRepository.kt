package com.kim.oraclelettres.data

import android.content.Context
import android.icu.util.Calendar
import android.icu.util.HebrewCalendar
import android.icu.util.TimeZone
import com.kim.oraclelettres.data.model.BirthCalculator
import com.kim.oraclelettres.data.model.BirthData
import com.kim.oraclelettres.data.model.BirthPortrait
import com.kim.oraclelettres.data.model.HebrewCalendarApi
import com.kim.oraclelettres.data.model.HebrewDate
import java.time.LocalDate

/** Le calendrier hébreu d'Android (hors ligne, dès l'API 24). Les dates sont prises à midi UTC. */
object AndroidHebrewCalendar : HebrewCalendarApi {
    private const val DAY_MS = 86_400_000L
    private val UTC = TimeZone.getTimeZone("UTC")

    override fun fromCivil(date: LocalDate): HebrewDate {
        val c = HebrewCalendar(UTC)
        c.timeInMillis = date.toEpochDay() * DAY_MS + DAY_MS / 2
        return HebrewDate(c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH))
    }

    override fun toCivil(date: HebrewDate): LocalDate {
        val c = HebrewCalendar(UTC)
        c.clear()
        c.set(date.year, date.month, date.day, 12, 0)
        return LocalDate.ofEpochDay(Math.floorDiv(c.timeInMillis, DAY_MS))
    }

    override fun monthLength(year: Int, month: Int): Int {
        val c = HebrewCalendar(UTC)
        c.clear()
        c.set(year, month, 1, 12, 0)
        return c.getActualMaximum(Calendar.DAY_OF_MONTH)
    }
}

/** Lit birth_fr.json ou birth_en.json (une fois par langue). */
object BirthRepository {

    private val cache = LanguageCache<BirthData>()

    fun get(context: Context): BirthData =
        cache.get { BirthCalculator.parse(Language.readAsset(context, "birth")) }

    /** Le portrait de naissance, avec le calendrier hébreu d'Android. */
    fun portrait(context: Context, date: LocalDate, afterSunset: Boolean, today: LocalDate = LocalDate.now()): BirthPortrait =
        BirthCalculator.portrait(date, afterSunset, today, get(context), AndroidHebrewCalendar)
}

/** Ce qu'un tirage « Ma naissance » garde dans le journal (inputText) : « 2000-01-01 », suivi de « soir » si après le coucher du soleil. */
object BirthEntry {
    private const val EVENING = " soir"
    private const val PERSON = "|"   // naissance d'un proche (20/11) : « 1990-05-02 soir|Marie », ou « 1990-05-02| » sans prénom

    /** [person] : null pour sa propre naissance ; le prénom d'un proche, éventuellement vide. */
    fun format(date: LocalDate, afterSunset: Boolean, person: String? = null) =
        date.toString() + (if (afterSunset) EVENING else "") + (person?.let { PERSON + it.trim() } ?: "")

    fun parse(text: String?): Pair<LocalDate, Boolean>? {
        val main = text?.substringBefore(PERSON) ?: return null
        if (main.length < 10) return null
        val date = runCatching { LocalDate.parse(main.take(10)) }.getOrNull() ?: return null
        return date to main.endsWith(EVENING)
    }

    /** Le prénom du proche (vide s'il n'a pas été donné) ; null pour sa propre naissance. */
    fun person(text: String?): String? =
        if (text != null && PERSON in text) text.substringAfter(PERSON) else null
}
