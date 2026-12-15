package com.ironmode.app.data
import androidx.room.Entity
import androidx.room.PrimaryKey
@Entity(tableName = "body_measurements")
data class BodyMeasurement(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val weight: Double,
    val waist: Double,
    val chest: Double,
    val arm: Double,
    val createdAt: Long = System.currentTimeMillis()
)