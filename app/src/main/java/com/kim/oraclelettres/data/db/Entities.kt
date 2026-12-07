package com.kim.oraclelettres.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.kim.oraclelettres.data.model.DrawTheme
import com.kim.oraclelettres.data.model.DrawType
import com.kim.oraclelettres.data.model.MeditationRhythm

/** Un tirage gardé dans le journal. */
@Entity(tableName = "draws", indices = [Index("day")])
data class DrawEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val day: String,                 // jour civil, AAAA-MM-JJ (sert à « une lettre par jour »)
    val timestamp: Long,             // moment exact, en millisecondes (sert à trier le journal)
    val type: DrawType,
    val theme: DrawTheme = DrawTheme.GENERAL,
    val letters: List<Int>,          // id des lettres, dans l'ordre du tirage
    val inputText: String? = null,   // prénom ou question saisis
    val note: String? = null,
    val favorite: Boolean = false
)

/** Une méditation (étape 5) : sert au journal et à allumer l'Arbre de Vie. */
@Entity(tableName = "meditations", indices = [Index("letterId")])
data class MeditationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val day: String,
    val timestamp: Long,
    val letterId: Int,
    val durationMinutes: Int,
    val rhythm: MeditationRhythm,
    val completed: Boolean,          // compte seulement si l'on est allé jusqu'au bout
    val note: String? = null
)

/** Nombre de méditations terminées pour une lettre. */
data class LetterCount(val letterId: Int, val count: Int)
