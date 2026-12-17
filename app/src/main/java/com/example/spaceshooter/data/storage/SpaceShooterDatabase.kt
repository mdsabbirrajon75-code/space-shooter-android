package com.example.spaceshooter.data.storage

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.spaceshooter.config.PlayerXpSystem

@Database(
    entities = [
        PlayerProfileEntity::class,
        AchievementEntity::class,
        RunHistoryEntity::class
    ],
    version = 4,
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

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE player_profile ADD COLUMN unlockedLevelIds TEXT NOT NULL DEFAULT '1'")
                val cursor = db.query("SELECT id, clearedLevelIds, xp FROM player_profile")
                while (cursor.moveToNext()) {
                    val id = cursor.getInt(0)
                    val clearedRaw = cursor.getString(1).orEmpty()
                    val xp = cursor.getLong(2)
                    val unlocked = linkedSetOf(1)
                    clearedRaw.split(",")
                        .mapNotNull { it.trim().toIntOrNull() }
                        .forEach { lvl ->
                            unlocked.add(lvl)
                            unlocked.add(lvl + 1)
                        }
                    val computedRank = PlayerXpSystem.calculateProgress(xp).level
                    db.execSQL(
                        "UPDATE player_profile SET unlockedLevelIds = ?, pilotRank = ? WHERE id = ?",
                        arrayOf<Any>(unlocked.sorted().joinToString(","), computedRank, id)
                    )
                }
                cursor.close()
            }
        }

        fun getInstance(context: Context): SpaceShooterDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SpaceShooterDatabase::class.java,
                    "space_shooter.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
