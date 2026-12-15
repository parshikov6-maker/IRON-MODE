package com.ironmode.app.data
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow
@Dao
interface MeasurementDao {
    @Query("SELECT * FROM body_measurements ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<BodyMeasurement>>
    @Insert suspend fun insert(entry: BodyMeasurement)
    @Query("DELETE FROM body_measurements WHERE id = :id")
    suspend fun delete(id: Long)
}