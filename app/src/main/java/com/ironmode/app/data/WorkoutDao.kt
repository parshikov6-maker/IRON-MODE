package com.ironmode.app.data
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow
@Dao
interface WorkoutDao {
    @Query("SELECT * FROM workout_entries ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<WorkoutEntry>>
    @Insert suspend fun insert(entry: WorkoutEntry)
    @Query("DELETE FROM workout_entries WHERE id = :id")
    suspend fun delete(id: Long)
}
