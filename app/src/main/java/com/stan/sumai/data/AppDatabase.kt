package com.stan.sumai.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Historial del esquema (los JSON viven en app/schemas/):
 *   1 — notas con título, contenido y fecha.
 *   2 — columna `summary` para guardar el último resumen generado.
 *   3 — escaneo con OCR: columnas `ocrStatus` y `ocrError` en notes y
 *       tabla `note_pages` con las imágenes y el texto de cada página.
 *
 * Cada cambio de versión necesita su Migration y su prueba en
 * MigrationTest. No se usa fallbackToDestructiveMigration: borraría
 * los apuntes del usuario al actualizar la app.
 */
@Database(
    entities  = [NoteEntity::class, NotePageEntity::class],
    version   = 3,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun noteDao(): NoteDao

    abstract fun notePageDao(): NotePageDao

    companion object {

        const val DATABASE_NAME = "sumai_database"

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE notes ADD COLUMN summary TEXT")
            }
        }

        // Sentencias copiadas de app/schemas/.../3.json para que la tabla
        // migrada sea idéntica a la que Room crea en una instalación nueva.
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE notes ADD COLUMN ocrStatus TEXT")
                db.execSQL("ALTER TABLE notes ADD COLUMN ocrError TEXT")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `note_pages` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`noteId` INTEGER NOT NULL, `pageIndex` INTEGER NOT NULL, " +
                        "`imagePath` TEXT NOT NULL, `text` TEXT, `engine` TEXT, `confidence` REAL, " +
                        "FOREIGN KEY(`noteId`) REFERENCES `notes`(`id`) " +
                        "ON UPDATE NO ACTION ON DELETE CASCADE )"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_note_pages_noteId` ON `note_pages` (`noteId`)"
                )
            }
        }

        val ALL_MIGRATIONS: Array<Migration> = arrayOf(MIGRATION_1_2, MIGRATION_2_3)

        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    DATABASE_NAME
                )
                .addMigrations(*ALL_MIGRATIONS)
                .build()

                INSTANCE = instance
                instance
            }
        }
    }
}
