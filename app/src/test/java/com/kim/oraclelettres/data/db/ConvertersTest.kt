package com.kim.oraclelettres.data.db

import org.junit.Assert.assertEquals
import org.junit.Test

class ConvertersTest {

    private val converters = Converters()

    @Test
    fun lettresAllerRetour() {
        val letters = listOf(21, 12, 13)
        assertEquals("21,12,13", converters.lettersToText(letters))
        assertEquals(letters, converters.textToLetters("21,12,13"))
    }

    @Test
    fun uneSeuleLettre() {
        assertEquals(listOf(13), converters.textToLetters("13"))
    }

    @Test
    fun aucuneLettre() {
        assertEquals("", converters.lettersToText(emptyList()))
        assertEquals(emptyList<Int>(), converters.textToLetters(""))
    }
}
