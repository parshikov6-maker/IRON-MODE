package com.ironmode.app.data
import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
@Database(entities = [WorkoutEntry::class], version = 1, exportSchema = false)
abstract class IronDatabase : RoomDatabase() {
    abstract fun workoutDao(): WorkoutDao
    companion object {
        @Volatile private var INSTANCE: IronDatabase? = null
        fun get(context: Context): IronDatabase = INSTANCE ?: synchronized(this) {
            INSTANCE ?: Room.databaseBuilder(context.applicationContext, IronDatabase::class.java, "iron-mode.db")
                .build().also { INSTANCE = it }
        }
    }
}
