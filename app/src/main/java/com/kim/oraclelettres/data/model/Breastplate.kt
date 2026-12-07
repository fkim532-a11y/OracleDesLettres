package com.kim.oraclelettres.data.model

/** Une pierre du pectoral, telle qu'elle est décrite dans assets/breastplate_fr.json. */
data class Stone(
    val id: Int,
    val row: Int,              // 1 à 4, de haut en bas
    val col: Int,              // 1 à 3
    val hebrewName: String,
    val translit: String,
    val name: String,
    val color: Int,            // couleur ARGB de la pierre
    val tribeHebrew: String,
    val tribe: String,
    val tribeMeaning: String,
    val letters: List<Int>     // lettres gravées (1 ou 2)
)

data class BreastplateData(
    val intro: String,
    val note: String,
    val stones: List<Stone>
)
