package com.kim.oraclelettres.data.model

import org.json.JSONObject
import java.text.Normalizer

/** Un prénom du dictionnaire assets/names_fr.json. */
data class NameEntry(
    val variants: List<String>,
    val hebrew: String,
    val biblical: Boolean,          // type "biblical" : le prénom vient de l'hébreu
    val translit: String?,          // forme hébraïque lue en français (Yohanan)
    val meaning: String?            // « Dieu fait grâce »
)

/** Une règle de assets/translit_rules.json : motif, sortie, condition. */
data class TranslitRule(val pattern: String, val output: String, val condition: String)

/** Les règles de transcription, avec leurs voyelles. */
data class TranslitRules(
    val vowels: String,
    val rules: List<TranslitRule>,
    val silentInitialH: Boolean = true      // « Hélène » se lit sans h ; en anglais, « Howard » le garde
)

/** Une partie d'un prénom (Jean-Pierre → Jean, puis Pierre). */
data class NamePart(
    val input: String,
    val hebrew: String,             // avec la forme finale ; peut contenir un geresh (')
    val entry: NameEntry?           // trouvé dans le dictionnaire, sinon null (règles)
)

/** Le prénom transcrit : ses parties, ses lettres et sa valeur. */
data class NameTranscription(val parts: List<NamePart>) {
    /** Les parties, séparées par un espace. */
    val hebrew: String get() = parts.joinToString(" ") { it.hebrew }

    /** Les id des lettres, dans l'ordre d'écriture ; le geresh et les espaces ne comptent pas. */
    val letters: List<Int> get() = parts.flatMap { NameTranscriber.letterIds(it.hebrew) }

    /** Les unités modifiables au clavier (voir [NameTranscriber.units]). */
    val units: List<String> get() = NameTranscriber.units(hebrew)
}

/** Un prénom à afficher : ses unités et les parties qui viennent de l'hébreu. */
data class NameView(val units: List<String>, val biblical: List<NamePart>)

/**
 * Le prénom en lettres hébraïques (CLAUDE.md, « Tirage 3 ») :
 * d'abord le dictionnaire, sinon les règles de transcription.
 */
object NameTranscriber {

    private const val ALPHABET = "אבגדהוזחטיכלמנסעפצקרשת"
    private val FINAL_TO_NORMAL = mapOf('ך' to 'כ', 'ם' to 'מ', 'ן' to 'נ', 'ף' to 'פ', 'ץ' to 'צ')
    private val NORMAL_TO_FINAL = FINAL_TO_NORMAL.entries.associate { (f, n) -> n to f }
    private const val FRONT = "eiyéèêë"

    /** Id (1 à 22) des lettres d'un mot hébreu ; formes finales comprises, geresh et espaces ignorés. */
    fun letterIds(hebrew: String): List<Int> = hebrew.mapNotNull { c ->
        val i = ALPHABET.indexOf(FINAL_TO_NORMAL[c] ?: c)
        if (i >= 0) i + 1 else null
    }

    /** Applique la forme finale à la dernière lettre hébraïque (en sautant un geresh éventuel). */
    fun withFinalForm(word: String): String {
        val i = word.indexOfLast { ALPHABET.indexOf(it) >= 0 }
        if (i < 0) return word
        val f = NORMAL_TO_FINAL[word[i]] ?: return word
        return word.substring(0, i) + f + word.substring(i + 1)
    }

    // ── Les unités : ce que l'on corrige au clavier ──
    // Une unité = une lettre en forme normale, avec son geresh éventuel (ז'), ou " " entre deux mots.
    // La forme finale ne se met qu'à l'affichage ([display]).

    const val SPACE = " "

    fun units(hebrew: String): List<String> {
        val out = mutableListOf<String>()
        for (c in hebrew) {
            when {
                c == '\'' && out.isNotEmpty() && out.last() != SPACE -> out[out.lastIndex] = out.last() + "'"
                c == ' ' -> if (out.isNotEmpty() && out.last() != SPACE) out.add(SPACE)
                ALPHABET.indexOf(FINAL_TO_NORMAL[c] ?: c) >= 0 -> out.add((FINAL_TO_NORMAL[c] ?: c).toString())
            }
        }
        return clean(out)
    }

    /** Retire les espaces en trop (au début, à la fin, ou deux de suite). */
    fun clean(units: List<String>): List<String> {
        val out = mutableListOf<String>()
        for (u in units) if (u != SPACE || (out.isNotEmpty() && out.last() != SPACE)) out.add(u)
        while (out.lastOrNull() == SPACE) out.removeAt(out.lastIndex)
        return out
    }

    /** L'unité [index] est-elle la dernière lettre de son mot (elle prend alors la forme finale) ? */
    fun isWordEnd(units: List<String>, index: Int) =
        units[index] != SPACE && (index == units.lastIndex || units[index + 1] == SPACE)

    /** Une unité telle qu'elle s'affiche à sa place. */
    fun shown(units: List<String>, index: Int): String =
        if (isWordEnd(units, index)) withFinalForm(units[index]) else units[index]

    /** Le prénom tel qu'il s'affiche : formes finales en fin de mot, mots séparés par un espace. */
    fun display(units: List<String>): String = units.indices.joinToString("") { shown(units, it) }

    /** Ce que l'on garde dans le journal : l'id de chaque lettre, 0 entre deux mots. */
    fun idsOf(units: List<String>): List<Int> = units.map { if (it == SPACE) 0 else letterIds(it).first() }

    fun unitOf(id: Int): String = if (id == 0) SPACE else ALPHABET[id - 1].toString()

    /**
     * Un prénom relu du journal : si les lettres gardées sont celles de la proposition,
     * on reprend la proposition (avec ses geresh) ; sinon, les lettres corrigées.
     */
    fun restore(input: String, ids: List<Int>, names: List<NameEntry>, rules: TranslitRules): NameView {
        val t = transcribe(input, names, rules)
        val units = if (idsOf(t.units) == ids) t.units else clean(ids.map(::unitOf))
        return NameView(units, t.parts.filter { it.entry?.biblical == true })
    }

    /** Minuscules sans accents, pour comparer « Elie » et « élie ». */
    fun plain(s: String): String =
        Normalizer.normalize(s.trim().lowercase(), Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "")

    fun transcribe(input: String, names: List<NameEntry>, rules: TranslitRules): NameTranscription {
        // Le prénom entier d'abord (au cas où le dictionnaire connaîtrait un prénom composé)…
        lookup(input, names)?.let { return NameTranscription(listOf(NamePart(input.trim(), it.hebrew, it))) }
        // … sinon chaque partie séparément.
        val parts = input.split(' ', '-', '־').map { it.trim() }.filter { it.isNotEmpty() }
        return NameTranscription(parts.map { part ->
            // Déjà écrit en hébreu : on garde les lettres, avec le sens si le prénom est connu
            val typed = display(units(part.replace('׳', '\'')))
            if (typed.isNotEmpty()) {
                return@map NamePart(part, typed, names.firstOrNull { it.biblical && it.hebrew == typed })
            }
            val entry = lookup(part, names)
            if (entry != null) NamePart(part, entry.hebrew, entry)
            else NamePart(part, withFinalForm(applyRules(part, rules)), null)
        })
    }

    private fun lookup(word: String, names: List<NameEntry>): NameEntry? {
        val key = plain(word)
        if (key.isEmpty()) return null
        return names.firstOrNull { e -> e.variants.any { plain(it) == key } }
    }

    /** Les règles, appliquées de gauche à droite (sans la forme finale). */
    fun applyRules(word: String, rules: TranslitRules): String {
        var w = word.lowercase().filter { it != '\'' && it != '’' && it != ' ' && it != '-' }
        if (rules.silentInitialH && w.startsWith("h")) w = w.drop(1)   // h muet en début de mot
        val vowels = rules.vowels
        fun isVowel(i: Int) = i in w.indices && w[i] in vowels
        fun isConsonant(i: Int) = i in w.indices && w[i].isLetter() && w[i] !in vowels

        val out = StringBuilder()
        var i = 0
        while (i < w.length) {
            val c = w[i]
            // Consonne doublée (sauf s) : ne compte qu'une fois. Vérifiée ici, lettre par
            // lettre, pour que « ill » (Mireille) trouve encore ses deux l.
            if (i > 0 && c == w[i - 1] && c != 's' && c !in vowels) { i++; continue }

            val rule = rules.rules.firstOrNull { r ->
                val n = r.pattern.length
                w.startsWith(r.pattern, i) && when (r.condition) {
                    "any" -> true
                    "start" -> i == 0
                    "end" -> i + n == w.length
                    "beforeFront" -> i + n < w.length && w[i + n] in FRONT
                    "notBeforeVowel" -> !isVowel(i + n)
                    "afterVowel" -> isVowel(i - 1)
                    "betweenVowels" -> isVowel(i - 1) && isVowel(i + n)
                    // Règles anglaises : Blake (une consonne puis le e final), Ruby (une consonne puis une voyelle)
                    "magicE" -> isConsonant(i + n) && i + n + 2 == w.length && w.last() == 'e'
                    "openSyllable" -> isConsonant(i + n) && isVowel(i + n + 1)
                    else -> false
                }
            }
            if (rule != null) {
                out.append(rule.output)
                i += rule.pattern.length
            } else {
                i++                                     // caractère inconnu : ignoré
            }
        }
        return out.toString()
    }

    // ── Lecture des fichiers JSON (partagée avec les tests) ──

    fun parseNames(json: String): List<NameEntry> {
        val arr = JSONObject(json).getJSONArray("names")
        return List(arr.length()) { k ->
            val o = arr.getJSONObject(k)
            val v = o.getJSONArray("variants")
            NameEntry(
                variants = List(v.length()) { v.getString(it) },
                hebrew = o.getString("hebrew"),
                biblical = o.getString("type") == "biblical",
                translit = o.optString("translit").ifEmpty { null },
                meaning = o.optString("meaning").ifEmpty { null }
            )
        }
    }

    fun parseRules(json: String): TranslitRules {
        val root = JSONObject(json)
        val arr = root.getJSONArray("rules")
        return TranslitRules(
            vowels = root.getString("vowels"),
            silentInitialH = root.optBoolean("silentInitialH", true),
            rules = List(arr.length()) { k ->
                val o = arr.getJSONObject(k)
                TranslitRule(o.getString("pattern"), o.getString("output"), o.getString("when"))
            }
        )
    }
}
