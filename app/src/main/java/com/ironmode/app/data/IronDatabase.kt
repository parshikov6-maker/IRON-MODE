package com.ironmode.app.data
import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [WorkoutEntry::class, FoodEntry::class, BodyMeasurement::class],
    version = 2,
    exportSchema = false
)
abstract class IronDatabase : RoomDatabase() {
    abstract fun workoutDao(): WorkoutDao
    abstract fun foodDao(): FoodDao
    abstract fun measurementDao(): MeasurementDao

    companion object {
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""CREATE TABLE IF NOT EXISTS food_entries (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    title TEXT NOT NULL,
                    calories INTEGER NOT NULL,
                    protein REAL NOT NULL,
                    fat REAL NOT NULL,
                    carbs REAL NOT NULL,
                    meal TEXT NOT NULL,
                    createdAt INTEGER NOT NULL
                )""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS body_measurements (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    weight REAL NOT NULL,
                    waist REAL NOT NULL,
                    chest REAL NOT NULL,
                    arm REAL NOT NULL,
                    createdAt INTEGER NOT NULL
                )""")
            }
        }

        @Volatile private var INSTANCE: IronDatabase? = null
        fun get(context: Context): IronDatabase = INSTANCE ?: synchronized(this) {
            INSTANCE ?: Room.databaseBuilder(context.applicationContext, IronDatabase::class.java, "iron-mode.db")
                .addMigrations(MIGRATION_1_2)
                .build().also { INSTANCE = it }
        }
    }
}