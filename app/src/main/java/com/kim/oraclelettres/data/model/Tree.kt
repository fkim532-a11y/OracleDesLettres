package com.kim.oraclelettres.data.model

/** Une sphère (sefira) de l'Arbre de Vie, telle qu'elle est décrite dans assets/tree_fr.json. */
data class Sefira(
    val id: Int,
    val hebrew: String,
    val translit: String,
    val name: String,
    val x: Float,   // position relative, de 0 à 1
    val y: Float,
    val text: String
)

/** Un chemin entre deux sphères : il porte une lettre. */
data class TreePath(
    val letter: Int,   // id de la lettre (1 = Aleph … 22 = Tav)
    val char: String,
    val from: Int,     // id de la sphère de départ
    val to: Int        // id de la sphère d'arrivée
)

data class TreeData(
    val source: String,
    val intro: String,
    val note: String,
    val sefirot: List<Sefira>,
    val paths: List<TreePath>
)
