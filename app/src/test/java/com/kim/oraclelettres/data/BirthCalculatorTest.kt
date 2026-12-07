package com.kim.oraclelettres.data

import com.ibm.icu.util.Calendar
import com.ibm.icu.util.HebrewCalendar
import com.ibm.icu.util.TimeZone
import com.kim.oraclelettres.data.model.BirthCalculator
import com.kim.oraclelettres.data.model.HebrewCalendarApi
import com.kim.oraclelettres.data.model.HebrewDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.DayOfWeek
import java.time.LocalDate

/** Le même calendrier que sur le téléphone (AndroidHebrewCalendar), avec icu4j. */
private object TestHebrewCalendar : HebrewCalendarApi {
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

class BirthCalculatorTest {

    private val cal = TestHebrewCalendar
    private val data = BirthCalculator.parse(File("src/main/assets/birth_fr.json").readText())
    private val today = LocalDate.of(2026, 11, 18)

    private fun p(date: LocalDate, sunset: Boolean = false, now: LocalDate = today) =
        BirthCalculator.portrait(date, sunset, now, data, cal)

    @Test
    fun datesConnues() {
        // 1er janvier 2000 = 23 Tevet 5760, un samedi → Tav
        p(LocalDate.of(2000, 1, 1)).let {
            assertEquals(HebrewDate(5760, 3, 23), it.hebrew)
            assertEquals(DayOfWeek.SATURDAY, it.day.calendarDay)
            assertEquals(22, it.day.letter)
            assertEquals(16, it.month.letter)          // Tevet → Ayin
        }
        // Roch Hachana 5785 = 3 octobre 2024 → Tishri, Lamed
        p(LocalDate.of(2024, 10, 3)).let {
            assertEquals(HebrewDate(5785, 0, 1), it.hebrew)
            assertEquals(12, it.month.letter)
        }
        // Pessah 5785 = 13 avril 2025 (15 Nissan) → Hé
        assertEquals(HebrewDate(5785, 7, 15), p(LocalDate.of(2025, 4, 13)).hebrew)
        assertEquals(5, p(LocalDate.of(2025, 4, 13)).month.letter)
    }

    @Test
    fun apresLeCoucherDuSoleil() {
        // Le soir du 12 avril 2025 (samedi), c'est déjà le 15 Nissan, et un dimanche
        val it = p(LocalDate.of(2025, 4, 12), sunset = true)
        assertEquals(HebrewDate(5785, 7, 15), it.hebrew)
        assertEquals(DayOfWeek.SUNDAY, it.day.calendarDay)
        assertEquals(2, it.day.letter)                 // Beth
    }

    @Test
    fun adarDansUneAnneeDeTreizeMois() {
        // Pourim 5784 (année de 13 mois) = 24 mars 2024 = 14 Adar II → Qoph, comme Adar
        val it = p(LocalDate.of(2024, 3, 24))
        assertEquals(HebrewDate(5784, BirthCalculator.ADAR, 14), it.hebrew)
        assertTrue(it.leapYear)
        assertEquals(19, it.month.letter)
        assertEquals("אדר ב׳" to "Adar II", BirthCalculator.monthNames(it.hebrew.month, it.hebrew.year, data))
        // Adar I : même lettre
        assertEquals(19, data.months.first { BirthCalculator.ADAR_1 in it.icu }.letter)
        assertEquals("Adar I", BirthCalculator.monthNames(BirthCalculator.ADAR_1, 5784, data).second)
        // Adar d'une année ordinaire : pas de chiffre
        assertEquals("Adar", BirthCalculator.monthNames(BirthCalculator.ADAR, 5785, data).second)
        assertTrue(BirthCalculator.isLeap(5784))
        assertTrue(!BirthCalculator.isLeap(5785))
        assertTrue(BirthCalculator.isLeap(5787))
    }

    @Test
    fun prochainAnniversaire() {
        val birth = LocalDate.of(2024, 3, 24)          // 14 Adar II 5784
        // Vu le 1er janvier 2025 : Pourim 5785 (année ordinaire), le 14 mars 2025
        p(birth, now = LocalDate.of(2025, 1, 1)).let {
            assertEquals(HebrewDate(5785, BirthCalculator.ADAR, 14), it.nextAnniversaryHebrew)
            assertEquals(LocalDate.of(2025, 3, 14), it.nextAnniversary)
        }
        // Le jour même : c'est aujourd'hui
        assertEquals(LocalDate.of(2025, 3, 14), p(birth, now = LocalDate.of(2025, 3, 14)).nextAnniversary)
        // Le lendemain : l'année suivante (5786)
        assertEquals(5786, p(birth, now = LocalDate.of(2025, 3, 15)).nextAnniversaryHebrew.year)
    }

    @Test
    fun adarPremierDansUneAnneeOrdinaire() {
        assertEquals(BirthCalculator.ADAR, BirthCalculator.anniversaryMonth(BirthCalculator.ADAR_1, 5785))
        assertEquals(BirthCalculator.ADAR_1, BirthCalculator.anniversaryMonth(BirthCalculator.ADAR_1, 5787))
        // 30 Adar I (5784) → 29 Adar en 5785 (Adar n'a que 29 jours)
        assertEquals(HebrewDate(5785, BirthCalculator.ADAR, 29),
            BirthCalculator.anniversaryIn(HebrewDate(5784, BirthCalculator.ADAR_1, 30), 5785, cal))
    }

    @Test
    fun trenteHeshvanEtKislev() {
        for (month in listOf(1, 2)) {                  // Heshvan, Kislev : 29 ou 30 jours selon l'année
            val years = (5780..5800)
            val y0 = years.first { cal.monthLength(it, month) == 30 }
            val birth = HebrewDate(y0, month, 30)
            var short = 0
            for (y in years) {
                val a = BirthCalculator.anniversaryIn(birth, y, cal)
                val len = cal.monthLength(y, month)
                assertEquals(if (len == 30) 30 else 29, a.day)
                if (len == 29) short++
            }
            assertTrue("aucune année à 29 jours essayée", short > 0)
        }
    }

    @Test
    fun nombresEnLettres() {
        assertEquals("א׳", BirthCalculator.hebrewNumber(1))
        assertEquals("ט״ו", BirthCalculator.hebrewNumber(15))
        assertEquals("ט״ז", BirthCalculator.hebrewNumber(16))
        assertEquals("ל׳", BirthCalculator.hebrewNumber(30))
        assertEquals("כ״ג", BirthCalculator.hebrewNumber(23))
        assertEquals("ה׳תשמ״ז", BirthCalculator.hebrewYear(5747))
        assertEquals("ה׳תשפ״ה", BirthCalculator.hebrewYear(5785))
        assertEquals("ה׳תשט״ו", BirthCalculator.hebrewYear(5715))
        assertEquals("ה׳ת״ת", BirthCalculator.hebrewYear(5800))
    }

    @Test
    fun donneesCompletes() {
        assertEquals(12, data.months.size)
        assertEquals(7, data.days.size)
        assertEquals((0..12).toSet(), data.months.flatMap { it.icu }.toSet())
        assertEquals(DayOfWeek.entries.toSet(), data.days.map { it.calendarDay }.toSet())
    }
}
