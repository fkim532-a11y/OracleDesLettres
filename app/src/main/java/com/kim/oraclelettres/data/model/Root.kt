package com.kim.oraclelettres.data.model

/** Une racine hébraïque de 3 lettres, telle qu'elle est décrite dans assets/roots_fr.json. */
data class Root(
    val root: String,            // écrite avec les formes normales (שלמ) : la forme finale s'applique à l'affichage
    val letters: List<Int>,      // id des 3 lettres, dans l'ordre
    val meaning: String,
    val example: String,
    val exampleTranslit: String,
    val exampleMeaning: String,
    val message: String = ""     // 07/12 : ce que dit l'oracle de cette racine (la langue, puis une question)
)

/** Ce que disent les 3 lettres tirées. */
sealed interface RootMatch {
    /** Elles forment une racine, dans cet ordre. */
    data class Exact(val root: Root) : RootMatch
    /** Les mêmes lettres, dans un autre ordre, forment une ou plusieurs racines. */
    data class Hidden(val roots: List<Root>) : RootMatch
    /** Aucune racine connue. */
    data object None : RootMatch
}

/** La recherche de racine (CLAUDE.md, « Tirage 2 ») : ordre exact d'abord, puis mêmes lettres dans un autre ordre. */
object RootFinder {
    fun find(roots: List<Root>, drawn: List<Int>): RootMatch {
        roots.firstOrNull { it.letters == drawn }?.let { return RootMatch.Exact(it) }
        val sorted = drawn.sorted()
        val hidden = roots.filter { it.letters.sorted() == sorted }.distinctBy { it.letters }
        return if (hidden.isNotEmpty()) RootMatch.Hidden(hidden) else RootMatch.None
    }

    private val FINALS = mapOf('כ' to 'ך', 'מ' to 'ם', 'נ' to 'ן', 'פ' to 'ף', 'צ' to 'ץ')

    /** Applique la forme finale à la dernière lettre d'un mot (שלמ → שלם). */
    fun withFinalForm(word: String): String {
        if (word.isEmpty()) return word
        val last = word.last()
        return word.dropLast(1) + (FINALS[last] ?: last)
    }
}
