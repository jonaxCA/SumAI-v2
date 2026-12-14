package com.stan.sumai.data

import android.content.Context
import android.net.Uri
import java.io.File

/**
 * Guarda las imágenes escaneadas en el almacenamiento privado de la app:
 * `files/scans/<noteId>/page_<n>.jpg`. Las URIs que entrega el escáner
 * son temporales (caché), por eso se copian antes de encolar el OCR.
 */
class ScanStorage(private val rootDir: File) {

    constructor(context: Context) : this(File(context.filesDir, "scans"))

    fun noteDir(noteId: Long): File = File(rootDir, noteId.toString())

    /** Copia cada imagen y devuelve las rutas en el mismo orden. */
    fun copyPages(context: Context, noteId: Long, uris: List<Uri>): List<String> {
        val dir = noteDir(noteId).apply { mkdirs() }
        return uris.mapIndexed { index, uri ->
            val target = File(dir, "page_${index + 1}.jpg")
            val input = context.contentResolver.openInputStream(uri)
                ?: error("No se pudo leer la página ${index + 1}")
            input.use { src -> target.outputStream().use { dst -> src.copyTo(dst) } }
            target.absolutePath
        }
    }

    /** Borra las imágenes de una nota. No falla si ya no existen. */
    fun deleteNote(noteId: Long) {
        noteDir(noteId).deleteRecursively()
    }
}
