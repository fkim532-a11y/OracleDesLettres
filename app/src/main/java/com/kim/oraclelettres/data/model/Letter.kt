package com.kim.oraclelettres.data.model

import androidx.annotation.DrawableRes

/** Les trois groupes de lettres du Sefer Yetsirah. */
enum class LetterGroup(val jsonKey: String) {
    MOTHER("mother"),   // 3 lettres mères
    DOUBLE("double"),   // 7 lettres doubles
    SIMPLE("simple");   // 12 lettres simples

    companion object {
        fun fromJson(key: String): LetterGroup = entries.first { it.jsonKey == key }
    }
}

data class LetterThemes(
    val love: String,
    val work: String,
    val wellbeing: String,
    val spiritual: String
)

data class LetterMeditation(
    val intention: String,
    val guide: String
)

/** Une lettre telle qu'elle est décrite dans assets/letters_fr.json. */
data class Letter(
    val id: Int,
    val char: String,
    val name: String,
    val value: Int,
    val group: LetterGroup,
    val pictogram: String,
    val keywords: List<String>,
    val symbolism: String,
    val message: String,
    val question: String,
    val themes: LetterThemes,
    val meditation: LetterMeditation,
    val image: String,
    val symbol: String,
    val symbolWidth: Float,
    @param:DrawableRes val symbolRes: Int,   // 0 si l'image du symbole n'existe pas
    @param:DrawableRes val imageRes: Int     // 0 si la carte en parchemin n'existe pas
)
