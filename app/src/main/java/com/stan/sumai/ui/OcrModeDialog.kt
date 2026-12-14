package com.stan.sumai.ui

import android.content.Context
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.stan.sumai.R
import com.stan.sumai.network.RetrofitClient
import com.stan.sumai.ocr.OcrMode

/**
 * Pregunta cómo leer un escaneo. Se usa al escanear (lista) y al volver a
 * leer uno (detalle). Automático queda marcado por omisión.
 *
 * Sin API key, la advertencia va dentro de las opciones: un AlertDialog
 * con setMessage() oculta la lista de setSingleChoiceItems().
 */
fun showOcrModeDialog(context: Context, onChosen: (OcrMode) -> Unit) {
    val modes = listOf(OcrMode.AUTO, OcrMode.PRINTED, OcrMode.HANDWRITTEN)
    val noKey = !RetrofitClient.hasApiKey
    val labels = arrayOf(
        context.getString(R.string.ocr_mode_auto) +
            if (noKey) context.getString(R.string.ocr_mode_auto_no_key) else "",
        context.getString(R.string.ocr_mode_printed),
        context.getString(R.string.ocr_mode_handwritten) +
            if (noKey) context.getString(R.string.ocr_mode_handwritten_no_key) else ""
    )
    var selected = 0

    MaterialAlertDialogBuilder(context)
        .setTitle(R.string.ocr_mode_title)
        .setSingleChoiceItems(labels, selected) { _, which -> selected = which }
        .setPositiveButton(R.string.action_read) { _, _ -> onChosen(modes[selected]) }
        .setNegativeButton(R.string.action_cancel, null)
        .show()
}
