package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        CafeEntity::class,
        MenuItemEntity::class,
        ClubEntity::class,
        AnnouncementEntity::class,
        MarcaEntity::class,
        DepartmentEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class NustDatabase : RoomDatabase() {
    abstract fun cafeDao(): CafeDao
    abstract fun clubDao(): ClubDao
    abstract fun marcaDao(): MarcaDao
    abstract fun departmentDao(): DepartmentDao

    companion object {
        @Volatile
        private var INSTANCE: NustDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `departments` (
                        `id` TEXT NOT NULL,
                        `shortCode` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `heroBadge` TEXT NOT NULL,
                        `heroTitle` TEXT NOT NULL,
                        `bannerImageKey` TEXT NOT NULL,
                        `statsJson` TEXT NOT NULL,
                        `storyTitle` TEXT NOT NULL,
                        `storySubtitle` TEXT NOT NULL,
                        `sectionsJson` TEXT NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): NustDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    NustDatabase::class.java,
                    "nust_universe_h12.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
