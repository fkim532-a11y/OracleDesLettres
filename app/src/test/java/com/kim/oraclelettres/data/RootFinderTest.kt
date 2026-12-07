package com.kim.oraclelettres.data

import com.kim.oraclelettres.data.model.Root
import com.kim.oraclelettres.data.model.RootFinder
import com.kim.oraclelettres.data.model.RootMatch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RootFinderTest {

    private fun root(word: String, vararg letters: Int) = Root(word, letters.toList(), "", "", "", "")

    private val shalem = root("שלמ", 21, 12, 13)
    private val melakh = root("מלכ", 13, 12, 11)
    private val malakh = root("מלכ", 13, 12, 11)   // doublon : ne doit être proposé qu'une fois
    private val hallel = root("הלל", 5, 12, 12)
    private val roots = listOf(shalem, melakh, malakh, hallel)

    @Test
    fun ordreExact() {
        assertEquals(RootMatch.Exact(shalem), RootFinder.find(roots, listOf(21, 12, 13)))
    }

    @Test
    fun memesLettresDansUnAutreOrdre() {
        val m = RootFinder.find(roots, listOf(13, 21, 12))
        assertTrue(m is RootMatch.Hidden)
        assertEquals(listOf(shalem), (m as RootMatch.Hidden).roots)
    }

    @Test
    fun uneRacineProposeeUneSeuleFois() {
        val m = RootFinder.find(roots, listOf(11, 12, 13)) as RootMatch.Hidden
        assertEquals(1, m.roots.size)
    }

    @Test
    fun lettreRepetee() {
        assertEquals(RootMatch.Exact(hallel), RootFinder.find(roots, listOf(5, 12, 12)))
        assertTrue(RootFinder.find(roots, listOf(12, 5, 12)) is RootMatch.Hidden)
        // Deux Lamed et un Hé ne sont pas « Hé, Hé, Lamed »
        assertEquals(RootMatch.None, RootFinder.find(roots, listOf(5, 5, 12)))
    }

    @Test
    fun aucuneRacine() {
        assertEquals(RootMatch.None, RootFinder.find(roots, listOf(1, 2, 3)))
    }

    @Test
    fun formeFinale() {
        assertEquals("שלם", RootFinder.withFinalForm("שלמ"))
        assertEquals("מלך", RootFinder.withFinalForm("מלכ"))
        assertEquals("הלל", RootFinder.withFinalForm("הלל"))
    }
}
