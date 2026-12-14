package com.stan.sumai.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.stan.sumai.R
import com.stan.sumai.network.RetrofitClient
import com.stan.sumai.ocr.OcrMode

/**
 * Pregunta cómo leer un escaneo. Se usa al escanear (lista) y al volver a
 * leer uno (detalle). Automático queda marcado por omisión; sin API key, la
 * advertencia aparece bajo la opción afectada.
 */
@Composable
fun OcrModeDialog(onDismiss: () -> Unit, onConfirm: (OcrMode) -> Unit) {
    var selected by rememberSaveable { mutableStateOf(OcrMode.AUTO) }
    val noKey = !RetrofitClient.hasApiKey

    val options = listOf(
        Triple(OcrMode.AUTO, R.string.ocr_mode_auto, R.string.ocr_mode_auto_desc),
        Triple(OcrMode.PRINTED, R.string.ocr_mode_printed, R.string.ocr_mode_printed_desc),
        Triple(OcrMode.HANDWRITTEN, R.string.ocr_mode_handwritten, R.string.ocr_mode_handwritten_desc),
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.ocr_mode_title)) },
        text = {
            Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                options.forEach { (mode, title, desc) ->
                    val warning = when {
                        noKey && mode == OcrMode.AUTO -> stringResource(R.string.ocr_mode_auto_no_key)
                        noKey && mode == OcrMode.HANDWRITTEN -> stringResource(R.string.ocr_mode_handwritten_no_key)
                        else -> null
                    }
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.small)
                            .selectable(selected == mode, role = Role.RadioButton) { selected = mode }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        RadioButton(selected = selected == mode, onClick = null, modifier = Modifier.padding(horizontal = 8.dp))
                        Column {
                            Text(stringResource(title), style = MaterialTheme.typography.titleSmall)
                            Text(
                                stringResource(desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (warning != null) {
                                Text(warning, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onConfirm(selected) }) { Text(stringResource(R.string.action_read)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } }
    )
}
