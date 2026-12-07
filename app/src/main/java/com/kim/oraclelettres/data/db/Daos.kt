package com.kim.oraclelettres.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface DrawDao {

    @Insert
    suspend fun insert(draw: DrawEntity): Long

    /** Les tirages d'un jour (AAAA-MM-JJ), du plus ancien au plus récent. */
    @Query("SELECT * FROM draws WHERE day = :day ORDER BY timestamp")
    suspend fun getByDay(day: String): List<DrawEntity>

    @Query("SELECT * FROM draws WHERE day = :day ORDER BY timestamp")
    fun observeByDay(day: String): Flow<List<DrawEntity>>

    /** Le journal, du plus récent au plus ancien. */
    @Query("SELECT * FROM draws ORDER BY timestamp DESC")
    fun observeAll(): Flow<List<DrawEntity>>

    @Query("SELECT * FROM draws WHERE favorite = 1 ORDER BY timestamp DESC")
    fun observeFavorites(): Flow<List<DrawEntity>>

    @Query("SELECT * FROM draws WHERE id = :id")
    fun observeById(id: Long): Flow<DrawEntity?>

    @Query("UPDATE draws SET note = :note WHERE id = :id")
    suspend fun updateNote(id: Long, note: String?)

    @Query("UPDATE draws SET favorite = :favorite WHERE id = :id")
    suspend fun updateFavorite(id: Long, favorite: Boolean)

    @Query("DELETE FROM draws WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface MeditationDao {

    @Insert
    suspend fun insert(meditation: MeditationEntity): Long

    @Query("SELECT * FROM meditations ORDER BY timestamp DESC")
    fun observeAll(): Flow<List<MeditationEntity>>

    /** Nombre de méditations terminées par lettre : sert à allumer l'Arbre de Vie. */
    @Query("SELECT letterId, COUNT(*) AS count FROM meditations WHERE completed = 1 GROUP BY letterId")
    fun observeCompletedCounts(): Flow<List<LetterCount>>

    @Query("SELECT * FROM meditations WHERE id = :id")
    fun observeById(id: Long): Flow<MeditationEntity?>

    @Query("UPDATE meditations SET note = :note WHERE id = :id")
    suspend fun updateNote(id: Long, note: String?)

    @Query("DELETE FROM meditations WHERE id = :id")
    suspend fun delete(id: Long)
}
