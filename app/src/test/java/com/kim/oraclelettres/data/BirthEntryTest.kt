package com.kim.oraclelettres.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

/** Le texte gardé dans le journal pour une naissance : la sienne, ou celle d'un proche (20/11). */
class BirthEntryTest {
    private val date = LocalDate.of(1990, 5, 2)

    @Test fun saNaissance_commeAvant() {
        assertEquals("1990-05-02 soir", BirthEntry.format(date, true))
        assertEquals(date to true, BirthEntry.parse("1990-05-02 soir"))
        assertEquals(date to false, BirthEntry.parse("1990-05-02"))
        assertNull(BirthEntry.person("1990-05-02 soir"))
    }

    @Test fun unProche_avecPrenom() {
        val text = BirthEntry.format(date, true, " Marie ")
        assertEquals("1990-05-02 soir|Marie", text)
        assertEquals(date to true, BirthEntry.parse(text))
        assertEquals("Marie", BirthEntry.person(text))
    }

    @Test fun unProche_sansPrenom() {
        val text = BirthEntry.format(date, false, "")
        assertEquals("1990-05-02|", text)
        assertEquals(date to false, BirthEntry.parse(text))
        assertEquals("", BirthEntry.person(text))
    }
}
