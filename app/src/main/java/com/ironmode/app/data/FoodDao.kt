package com.ironmode.app.data
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow
@Dao
interface FoodDao {
    @Query("SELECT * FROM food_entries ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<FoodEntry>>
    @Insert suspend fun insert(entry: FoodEntry)
    @Query("DELETE FROM food_entries WHERE id = :id")
    suspend fun delete(id: Long)
}