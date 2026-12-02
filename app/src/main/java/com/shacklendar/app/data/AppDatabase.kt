package com.shacklendar.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [EventEntity::class, SettingsEntity::class, MonthlyWageEntity::class],
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun eventDao(): EventDao
    abstract fun settingsDao(): SettingsDao
    abstract fun monthlyWageDao(): MonthlyWageDao

    companion object {

        /** v1 -> v2：设置表新增主题模式与背景透明度字段 */
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE settings ADD COLUMN theme_mode TEXT NOT NULL DEFAULT '$THEME_LIGHT'"
                )
                db.execSQL(
                    "ALTER TABLE settings ADD COLUMN bg_opacity REAL NOT NULL DEFAULT $DEFAULT_BG_OPACITY"
                )
            }
        }

        /** v2 -> v3：新增各月份时薪表 */
        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS monthly_wages (" +
                        "yearMonth TEXT NOT NULL, " +
                        "normalWage REAL NOT NULL, " +
                        "overtimeWage REAL NOT NULL, " +
                        "PRIMARY KEY(yearMonth))"
                )
            }
        }

        @Volatile
        private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "shacklendar.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { instance = it }
            }
    }
}
