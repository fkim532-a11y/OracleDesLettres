package com.kim.oraclelettres.notifications

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class RemindersTest {

    @Test
    fun laterToday() {
        val now = LocalDateTime.of(2026, 11, 18, 8, 30)
        assertEquals(LocalDateTime.of(2026, 11, 18, 9, 0), Reminders.nextTrigger(9 * 60, now))
    }

    @Test
    fun alreadyPassedGoesToTomorrow() {
        val now = LocalDateTime.of(2026, 11, 18, 9, 0)
        assertEquals(LocalDateTime.of(2026, 11, 19, 9, 0), Reminders.nextTrigger(9 * 60, now))
        assertEquals(LocalDateTime.of(2026, 12, 1, 7, 15), Reminders.nextTrigger(7 * 60 + 15, LocalDateTime.of(2026, 11, 30, 22, 0)))
    }

    @Test
    fun birthdayMorning() {
        // Le prochain anniversaire est le 2 janvier 2027 : rappel ce matin-là, à 9 h
        val next = { _: LocalDate -> LocalDate.of(2027, 1, 2) }
        assertEquals(LocalDateTime.of(2027, 1, 2, 9, 0), Reminders.birthdayTrigger(LocalDateTime.of(2026, 11, 18, 18, 0), next))
    }

    @Test
    fun birthdayTodayButPassed() {
        // C'est aujourd'hui, mais 9 h est passé : on prend l'anniversaire suivant (à partir de demain)
        val today = LocalDate.of(2027, 1, 2)
        val next = { from: LocalDate -> if (from <= today) today else LocalDate.of(2027, 12, 22) }
        assertEquals(LocalDateTime.of(2027, 1, 2, 9, 0), Reminders.birthdayTrigger(LocalDateTime.of(2027, 1, 2, 7, 30), next))
        assertEquals(LocalDateTime.of(2027, 12, 22, 9, 0), Reminders.birthdayTrigger(LocalDateTime.of(2027, 1, 2, 10, 0), next))
    }
}
