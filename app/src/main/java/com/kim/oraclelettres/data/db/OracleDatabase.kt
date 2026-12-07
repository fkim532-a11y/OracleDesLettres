package com.kim.oraclelettres.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters

/** Les lettres d'un tirage sont rangées en texte : [21, 12, 13] ↔ "21,12,13". */
class Converters {
    @TypeConverter
    fun lettersToText(letters: List<Int>): String = letters.joinToString(",")

    @TypeConverter
    fun textToLetters(text: String): List<Int> =
        if (text.isBlank()) emptyList() else text.split(",").map { it.trim().toInt() }
}

/**
 * La base de l'utilisateur : journal des tirages et méditations.
 * Version 1. Toute modification des tables demandera une migration (schémas dans app/schemas).
 */
@Database(entities = [DrawEntity::class, MeditationEntity::class], version = 1, exportSchema = true)
@TypeConverters(Converters::class)
abstract class OracleDatabase : RoomDatabase() {

    abstract fun drawDao(): DrawDao
    abstract fun meditationDao(): MeditationDao

    companion object {
        @Volatile
        private var instance: OracleDatabase? = null

        fun get(context: Context): OracleDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    OracleDatabase::class.java,
                    "oracle.db"
                ).build().also { instance = it }
            }
    }
}
