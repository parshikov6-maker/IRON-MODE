package com.ironmode.app.data
import androidx.room.Entity
import androidx.room.PrimaryKey
@Entity(tableName = "workout_entries")
data class WorkoutEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val exercise: String,
    val weight: Double,
    val reps: Int,
    val sets: Int,
    val createdAt: Long = System.currentTimeMillis()
)
