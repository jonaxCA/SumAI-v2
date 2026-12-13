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
 *
 * Cada cambio de versión necesita su Migration y su prueba en
 * MigrationTest. No se usa fallbackToDestructiveMigration: borraría
 * los apuntes del usuario al actualizar la app.
 */
@Database(
    entities  = [NoteEntity::class],
    version   = 2,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun noteDao(): NoteDao

    companion object {

        const val DATABASE_NAME = "sumai_database"

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE notes ADD COLUMN summary TEXT")
            }
        }

        val ALL_MIGRATIONS: Array<Migration> = arrayOf(MIGRATION_1_2)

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
