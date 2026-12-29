package com.monoinfinito.precofacil.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.migration.Migration
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [ProductLineEntity::class, SheetEntity::class],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun productLineDao(): ProductLineDao
    abstract fun sheetDao(): SheetDao

    companion object {
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `sheets` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `title` TEXT NOT NULL,
                        `clonedFromSheetId` INTEGER,
                        `createdAtEpochMs` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                database.execSQL(
                    "INSERT INTO `sheets` (`id`, `title`, `clonedFromSheetId`, `createdAtEpochMs`) " +
                        "VALUES (1, 'Folha 1', NULL, ${System.currentTimeMillis()})"
                )
                database.execSQL(
                    "ALTER TABLE `product_lines` ADD COLUMN `sheetId` INTEGER NOT NULL DEFAULT 1"
                )
                database.execSQL(
                    "ALTER TABLE `product_lines` ADD COLUMN `secondMarginRate` REAL NOT NULL DEFAULT 0.2"
                )
                database.execSQL(
                    "ALTER TABLE `product_lines` ADD COLUMN `updatedAtEpochMs` INTEGER NOT NULL DEFAULT 0"
                )
                database.execSQL(
                    "UPDATE `product_lines` SET `updatedAtEpochMs` = `createdAtEpochMs`"
                )
                database.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_product_lines_sheetId` ON `product_lines` (`sheetId`)"
                )
            }
        }

        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "preco_facil.db"
                ).addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
