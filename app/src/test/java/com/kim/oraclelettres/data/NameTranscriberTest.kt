package com.kim.oraclelettres.data

import com.kim.oraclelettres.data.model.NameTranscriber
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class NameTranscriberTest {

    // Les tests unitaires tournent depuis le dossier app/.
    private val rulesJson = File("src/main/assets/translit_rules.json").readText()
    private val rules = NameTranscriber.parseRules(rulesJson)
    private val names = NameTranscriber.parseNames(File("src/main/assets/names_fr.json").readText())

    private fun t(input: String) = NameTranscriber.transcribe(input, names, rules)

    /** Les cas de test fournis dans translit_rules.json (« tests »), tous. */
    @Test
    fun casDuFichierDeRegles() {
        val tests = JSONObject(rulesJson).getJSONArray("tests")
        val echecs = (0 until tests.length()).mapNotNull { k ->
            val o = tests.getJSONObject(k)
            val input = o.getString("input")
            val got = NameTranscriber.withFinalForm(NameTranscriber.applyRules(input, rules))
            if (got != o.getString("expected")) "$input → $got (attendu ${o.getString("expected")})" else null
        }
        assertTrue(echecs.joinToString("\n"), echecs.isEmpty())
        assertEquals(16, tests.length())
    }

    // ── L'anglais (29/12) ──
    private val rulesEnJson = File("src/main/assets/translit_rules_en.json").readText()
    private val rulesEn = NameTranscriber.parseRules(rulesEnJson)
    private val namesEn = NameTranscriber.parseNames(File("src/main/assets/names_en.json").readText())

    @Test
    fun casDuFichierDeReglesAnglaises() {
        val tests = JSONObject(rulesEnJson).getJSONArray("tests")
        assertTrue(tests.length() > 50)
        val echecs = (0 until tests.length()).mapNotNull { k ->
            val o = tests.getJSONObject(k)
            val input = o.getString("input")
            val got = NameTranscriber.withFinalForm(NameTranscriber.applyRules(input, rulesEn))
            if (got != o.getString("expected")) "$input → $got (attendu ${o.getString("expected")})" else null
        }
        assertTrue(echecs.joinToString("\n"), echecs.isEmpty())
    }

    /** Les exemples montrés à François, tels qu'ils s'affichent. */
    @Test
    fun exemplesAnglais() {
        val attendus = mapOf(
            "Charlie" to "צ'רלי", "Howard" to "האוורד", "Ashley" to "אשלי",
            "Jessica" to "ג'סיקה", "Justin" to "ג'סטין", "Heather" to "הת'ר"
        )
        for ((prenom, attendu) in attendus)
            assertEquals(prenom, attendu, NameTranscriber.display(NameTranscriber.transcribe(prenom, namesEn, rulesEn).units))
    }

    /** Un prénom déjà écrit en hébreu garde ses lettres ; son sens s'affiche s'il est connu. */
    @Test
    fun prenomTapeEnHebreu() {
        val david = t("דוד").parts.single()
        assertEquals("דוד", david.hebrew)
        assertTrue(david.entry!!.biblical)
        assertEquals("דוד", t("דָּוִד").hebrew)                    // avec les points-voyelles
        assertEquals("יוחנן", t("יוחננ").hebrew)                  // forme finale remise
        assertNull(t("גלית").parts.single().entry)
        assertEquals("גלית", t("גלית").hebrew)
        assertEquals("ג'ורג'", t("ג׳ורג׳").hebrew)                // geresh hébreu
        assertEquals("דוד יוחנן", t("דוד יוחנן").hebrew)
        assertTrue(t("Иван").units.isEmpty())
        assertTrue(t("123").units.isEmpty())
    }

    @Test
    fun dictionnaireSansAccents() {
        // Le dictionnaire n'a que « raphaël » : « RAPHAEL » doit le trouver.
        val p = t("RAPHAEL").parts.single()
        assertEquals("רפאל", p.hebrew)
        assertTrue(p.entry != null)
    }

    @Test
    fun prenomBiblique() {
        val p = t("Jean").parts.single()
        assertEquals("יוחנן", p.hebrew)
        assertEquals("Yohanan", p.entry!!.translit)
        assertTrue(p.entry!!.biblical)
    }

    @Test
    fun prenomPhonetique() {
        val p = t("françois").parts.single()
        assertEquals("פרנסואה", p.hebrew)
        assertTrue(!p.entry!!.biblical)
    }

    @Test
    fun prenomComposeEtValeur() {
        val r = t("Jean-Charlotte")
        assertEquals(listOf("יוחנן", "שרלוט"), r.parts.map { it.hebrew })
        assertEquals("יוחנן שרלוט", r.hebrew)
        assertNull(r.parts[1].entry)
        // Yohanan : 10+6+8+50+50 ; Charlotte : 300+200+30+6+9
        val values = mapOf(1 to 1, 2 to 2, 3 to 3, 4 to 4, 5 to 5, 6 to 6, 7 to 7, 8 to 8, 9 to 9, 10 to 10,
            11 to 20, 12 to 30, 13 to 40, 14 to 50, 15 to 60, 16 to 70, 17 to 80, 18 to 90, 19 to 100,
            20 to 200, 21 to 300, 22 to 400)
        assertEquals(124 + 545, r.letters.sumOf { values.getValue(it) })
    }

    @Test
    fun unitesEtAffichage() {
        val u = NameTranscriber.units("ז'ול יוחנן")
        assertEquals(listOf("ז'", "ו", "ל", " ", "י", "ו", "ח", "נ", "נ"), u)
        assertEquals("ז'ול יוחנן", NameTranscriber.display(u))
        assertEquals(listOf(7, 6, 12, 0, 10, 6, 8, 14, 14), NameTranscriber.idsOf(u))
        // Un espace en trop après une correction disparaît
        assertEquals(listOf("א"), NameTranscriber.clean(listOf(" ", "א", " ", " ")))
    }

    @Test
    fun relireDuJournal() {
        val ids = NameTranscriber.idsOf(t("Jules").units)
        // Non corrigé : on retrouve la proposition avec son geresh
        val same = NameTranscriber.restore("Jules", ids, names, rules)
        assertEquals("ז'ול", NameTranscriber.display(same.units))
        // Corrigé (le Lamed retiré) : les lettres gardées, sans geresh
        val edited = NameTranscriber.restore("Jules", listOf(7, 6), names, rules)
        assertEquals("זו", NameTranscriber.display(edited.units))
        // L'origine hébraïque reste
        assertEquals(1, NameTranscriber.restore("Jean", listOf(10), names, rules).biblical.size)
    }

    @Test
    fun gereshIgnoreFormeFinaleAvant() {
        assertEquals(listOf(7, 21), NameTranscriber.letterIds("ז'ש"))
        assertEquals("ז'ן", NameTranscriber.withFinalForm("ז'נ"))
        assertEquals("ץ'", NameTranscriber.withFinalForm("צ'"))
    }
}
