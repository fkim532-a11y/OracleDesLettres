package com.kim.oraclelettres.data.model

import org.json.JSONObject
import java.time.DayOfWeek
import java.time.LocalDate

/** Un mois hébreu de assets/birth_fr.json et sa lettre simple. */
data class BirthMonth(
    val order: Int,
    val icu: List<Int>,             // constante(s) HebrewCalendar : TISHRI=0 … ADAR_1=5, ADAR=6, NISAN=7 … ELUL=12
    val hebrew: String,
    val name: String,
    val period: String,
    val letter: Int,
    val sign: String,
    val gift: String,
    val giftText: String
)

/** Un jour de la semaine et sa lettre double. */
data class BirthDay(
    val day: Int,
    val calendarDay: DayOfWeek,
    val name: String,
    val hebrewDay: String,
    val letter: Int,
    val path: List<String>,         // la paire de contraires
    val pathText: String
)

data class BirthData(val source: String, val note: String, val months: List<BirthMonth>, val days: List<BirthDay>)

/** Une date hébraïque : année, mois (constante ICU, voir [BirthMonth.icu]), jour. */
data class HebrewDate(val year: Int, val month: Int, val day: Int)

/** Ce dont le calcul a besoin du calendrier hébreu : android.icu sur le téléphone, icu4j dans les tests. */
interface HebrewCalendarApi {
    fun fromCivil(date: LocalDate): HebrewDate
    fun toCivil(date: HebrewDate): LocalDate
    fun monthLength(year: Int, month: Int): Int
}

/** Le portrait de naissance (CLAUDE.md, « Mes lettres de naissance »). */
data class BirthPortrait(
    val hebrew: HebrewDate,         // la date hébraïque de naissance
    val leapYear: Boolean,          // année de 13 mois (Adar I et Adar II)
    val month: BirthMonth,
    val day: BirthDay,
    val nextAnniversary: LocalDate,
    val nextAnniversaryHebrew: HebrewDate
)

object BirthCalculator {

    const val ADAR_1 = 5
    const val ADAR = 6              // Adar, ou Adar II dans une année de 13 mois

    /** Année de 13 mois : 7 années sur 19 (cycle de Méton). */
    fun isLeap(year: Int) = (7 * year + 1) % 19 < 7

    /**
     * [birth] : date civile de naissance ; [afterSunset] : le jour hébreu avait déjà commencé,
     * on compte donc le lendemain (pour la date hébraïque comme pour le jour de la semaine).
     */
    fun portrait(birth: LocalDate, afterSunset: Boolean, today: LocalDate, data: BirthData, cal: HebrewCalendarApi): BirthPortrait {
        val hebrewDay = if (afterSunset) birth.plusDays(1) else birth
        val h = cal.fromCivil(hebrewDay)
        val (nextH, nextCivil) = nextAnniversary(h, today, cal)
        return BirthPortrait(
            hebrew = h,
            leapYear = isLeap(h.year),
            month = data.months.first { h.month in it.icu },     // Adar I et Adar II : la même lettre
            day = data.days.first { it.calendarDay == hebrewDay.dayOfWeek },
            nextAnniversary = nextCivil,
            nextAnniversaryHebrew = nextH
        )
    }

    /**
     * Le mois de l'anniversaire une année donnée : Adar I n'existe que dans les années de 13 mois,
     * sinon c'est Adar. Né en Adar d'une année ordinaire : Adar II dans une année de 13 mois (ICU : même constante).
     */
    fun anniversaryMonth(birthMonth: Int, targetYear: Int) =
        if (birthMonth == ADAR_1 && !isLeap(targetYear)) ADAR else birthMonth

    /** L'anniversaire hébreu une année donnée ; si le jour n'existe pas (30 Heshvan, 30 Kislev, 30 Adar I…), la veille. */
    fun anniversaryIn(birth: HebrewDate, year: Int, cal: HebrewCalendarApi): HebrewDate {
        val month = anniversaryMonth(birth.month, year)
        return HebrewDate(year, month, minOf(birth.day, cal.monthLength(year, month)))
    }

    /** Le prochain anniversaire hébreu, à partir d'aujourd'hui compris. */
    fun nextAnniversary(birth: HebrewDate, today: LocalDate, cal: HebrewCalendarApi): Pair<HebrewDate, LocalDate> {
        var year = cal.fromCivil(today).year
        while (true) {
            val h = anniversaryIn(birth, year, cal)
            val civil = cal.toCivil(h)
            if (!civil.isBefore(today)) return h to civil
            year++
        }
    }

    // ── Les nombres en lettres ──

    /** 1 à 999 en lettres (sans ponctuation) ; 15 et 16 s'écrivent ט״ו et ט״ז, pour ne pas écrire le Nom divin. */
    fun gematria(n: Int): String {
        var r = n
        val sb = StringBuilder()
        while (r >= 400) { sb.append('ת'); r -= 400 }
        if (r >= 100) { sb.append("קרש"[r / 100 - 1]); r %= 100 }
        when (r) {
            15 -> sb.append("טו")
            16 -> sb.append("טז")
            else -> {
                if (r >= 10) { sb.append("יכלמנסעפצ"[r / 10 - 1]); r %= 10 }
                if (r > 0) sb.append("אבגדהוזחט"[r - 1])
            }
        }
        return sb.toString()
    }

    /** Un nombre écrit à l'hébraïque : geresh (׳) après une lettre seule, gershayim (״) avant la dernière. */
    fun hebrewNumber(n: Int): String {
        val s = gematria(n)
        return if (s.length == 1) s + "׳" else s.dropLast(1) + "״" + s.last()
    }

    /** 5747 → ה׳תשמ״ז */
    fun hebrewYear(year: Int): String = gematria(year / 1000) + "׳" + hebrewNumber(year % 1000)

    /** Le nom du mois (hébreu, français), en distinguant Adar I et Adar II dans une année de 13 mois. */
    fun monthNames(month: Int, year: Int, data: BirthData): Pair<String, String> {
        val m = data.months.first { month in it.icu }
        return when {
            month == ADAR_1 -> "${m.hebrew} א׳" to "${m.name} I"
            month == ADAR && isLeap(year) -> "${m.hebrew} ב׳" to "${m.name} II"
            else -> m.hebrew to m.name
        }
    }

    // ── Lecture de birth_fr.json ──

    fun parse(json: String): BirthData {
        val root = JSONObject(json)
        val months = root.getJSONArray("months")
        val days = root.getJSONArray("days")
        return BirthData(
            source = root.getString("source"),
            note = root.getString("note"),
            months = List(months.length()) { k ->
                val o = months.getJSONObject(k)
                val icu = o.getJSONArray("icu")
                BirthMonth(
                    order = o.getInt("order"),
                    icu = List(icu.length()) { icu.getInt(it) },
                    hebrew = o.getString("hebrew"),
                    name = o.getString("name"),
                    period = o.getString("period"),
                    letter = o.getInt("letter"),
                    sign = o.getString("sign"),
                    gift = o.getString("gift"),
                    giftText = o.getString("giftText")
                )
            },
            days = List(days.length()) { k ->
                val o = days.getJSONObject(k)
                val path = o.getJSONArray("path")
                BirthDay(
                    day = o.getInt("day"),
                    calendarDay = DayOfWeek.valueOf(o.getString("calendarDay")),
                    name = o.getString("name"),
                    hebrewDay = o.getString("hebrewDay"),
                    letter = o.getInt("letter"),
                    path = List(path.length()) { path.getString(it) },
                    pathText = o.getString("pathText")
                )
            }
        )
    }
}
