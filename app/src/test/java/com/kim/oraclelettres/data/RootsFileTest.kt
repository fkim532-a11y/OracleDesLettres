package com.kim.oraclelettres.data

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Vérifie assets/roots_fr.json à chaque construction (325 racines depuis le 20/11) :
 * pas de racine en double, des lettres qui correspondent à la racine écrite, tous les champs remplis.
 */
class RootsFileTest {

    private val alphabet = "אבגדהוזחטיכלמנסעפצקרשת"
    private val roots = JSONObject(File("src/main/assets/roots_fr.json").readText()).getJSONArray("roots")
    private val all = (0 until roots.length()).map { roots.getJSONObject(it) }

    @Test
    fun trois_cent_vingt_cinq_racines() {
        assertEquals(325, all.size)
    }

    @Test
    fun aucune_racine_en_double() {
        val doubles = all.groupBy { it.getString("root") }.filterValues { it.size > 1 }.keys
        assertTrue("racines en double : $doubles", doubles.isEmpty())
    }

    @Test
    fun les_lettres_correspondent_a_la_racine() {
        all.forEach { r ->
            val root = r.getString("root")
            val letters = r.getJSONArray("letters").let { a -> (0 until a.length()).map { a.getInt(it) } }
            assertEquals("lettres de $root", root.map { alphabet.indexOf(it) + 1 }, letters)
            assertTrue("$root : 3 lettres normales (pas de forme finale)", root.length == 3 && root.all { it in alphabet })
        }
    }

    @Test
    fun tous_les_champs_sont_remplis() {
        all.forEach { r ->
            listOf("meaning", "example", "exampleTranslit", "exampleMeaning", "message").forEach { k ->
                assertTrue("${r.getString("root")} : $k vide", r.getString(k).isNotBlank())
            }
        }
    }
    /** 07/12 : l'anglais a les mêmes racines, dans le même ordre, chacune avec son message. */
    @Test
    fun l_anglais_a_les_memes_racines_et_un_message() {
        val en = JSONObject(File("src/main/assets/roots_en.json").readText()).getJSONArray("roots")
        assertEquals(all.size, en.length())
        all.forEachIndexed { i, r ->
            val e = en.getJSONObject(i)
            assertEquals(r.getString("root"), e.getString("root"))
            assertTrue("${e.getString("root")} : message anglais vide", e.getString("message").isNotBlank())
        }
    }
}
