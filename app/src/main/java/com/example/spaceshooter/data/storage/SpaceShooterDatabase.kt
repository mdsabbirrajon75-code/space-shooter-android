package com.example.spaceshooter.data.storage

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        PlayerProfileEntity::class,
        AchievementEntity::class,
        RunHistoryEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class SpaceShooterDatabase : RoomDatabase() {
    abstract fun spaceShooterDao(): SpaceShooterDao

    companion object {
        @Volatile
        private var INSTANCE: SpaceShooterDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE player_profile ADD COLUMN clearedLevelIds TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE player_profile ADD COLUMN defeatedBossLevelIds TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE player_profile ADD COLUMN levelBestScores TEXT NOT NULL DEFAULT ''")
            }
        }

        fun getInstance(context: Context): SpaceShooterDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SpaceShooterDatabase::class.java,
                    "space_shooter.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
