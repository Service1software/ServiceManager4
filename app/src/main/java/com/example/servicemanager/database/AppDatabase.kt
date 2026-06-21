package com.example.servicemanager.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [DeviceEntity::class, ConsumableEntity::class],
    version = 12,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun deviceDao(): DeviceDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE devices ADD COLUMN deadlineDate INTEGER DEFAULT NULL")
            }
        }

        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE devices ADD COLUMN isDelivered INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS `liquid_glass` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, 
                        `deviceName` TEXT NOT NULL, 
                        `price` TEXT NOT NULL, 
                        `date` TEXT NOT NULL, 
                        `comment` TEXT NOT NULL, 
                        `imageUri` TEXT NOT NULL, 
                        `imageUris` TEXT NOT NULL
                    )
                """.trimIndent())
            }
        }

        val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_devices_deviceName` ON `devices` (`deviceName`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_devices_receiptNumber` ON `devices` (`receiptNumber`)")
            }
        }

        val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE devices ADD COLUMN isPinned INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE devices ADD COLUMN pinAction INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE devices ADD COLUMN pinValue REAL NOT NULL DEFAULT 100.0")
            }
        }

        val MIGRATION_11_12 = object : Migration(11, 12) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Мы удаляем сущность из кода, поэтому удаляем таблицу из базы
                db.execSQL("DROP TABLE IF EXISTS `liquid_glass` ")
            }
        }

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "service_manager_database"
                )
                .addMigrations(
                    MIGRATION_6_7, 
                    MIGRATION_7_8, 
                    MIGRATION_8_9, 
                    MIGRATION_9_10, 
                    MIGRATION_10_11,
                    MIGRATION_11_12
                )
                .build()
                INSTANCE = instance
                instance
            }
        }

        fun closeDatabase() {
            INSTANCE?.close()
            INSTANCE = null
        }
    }
}
