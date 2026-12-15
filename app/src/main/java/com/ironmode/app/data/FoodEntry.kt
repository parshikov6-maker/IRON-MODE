package com.ironmode.app.data
import androidx.room.Entity
import androidx.room.PrimaryKey
@Entity(tableName = "food_entries")
data class FoodEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val calories: Int,
    val protein: Double,
    val fat: Double,
    val carbs: Double,
    val meal: String,
    val createdAt: Long = System.currentTimeMillis()
)