package com.stan.sumai.ui.notes

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.stan.sumai.R
import com.stan.sumai.data.NoteEntity
import com.stan.sumai.data.OcrStatus
import com.stan.sumai.ui.components.StatusChip
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val dateFormat = SimpleDateFormat("d MMM yyyy", Locale.forLanguageTag("es-MX"))

/**
 * Tarjeta de un apunte en la lista y en la búsqueda. Con [query], resalta
 * las coincidencias y muestra el fragmento del contenido donde aparecen.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NoteCard(
    note: NoteEntity,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    query: String = "",
) {
    val colors = MaterialTheme.colorScheme
    val isScan = note.ocrStatus != null
    val highlight = colors.secondaryContainer
    val title = remember(note.title, query, highlight) { TextMatch.highlight(note.title, query, highlight) }
    val preview = remember(note.content, query, highlight) {
        TextMatch.highlight(TextMatch.snippet(note.content, query), query, highlight)
    }

    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainerLow),
        border = BorderStroke(1.dp, colors.outlineVariant),
    ) {
        Column(Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Ícono del tipo de apunte: escrito o escaneado
                Box(
                    Modifier
                        .size(40.dp)
                        .clip(MaterialTheme.shapes.small)
                        .background(if (isScan) colors.tertiaryContainer else colors.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    if (isScan) {
                        Icon(painterResource(R.drawable.ic_scan), null, tint = colors.onTertiaryContainer, modifier = Modifier.size(20.dp))
                    } else {
                        Icon(Icons.Filled.Create, null, tint = colors.onPrimaryContainer, modifier = Modifier.size(20.dp))
                    }
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(
                        dateFormat.format(Date(note.createdAt)),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            when {
                note.isProcessingOcr -> Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp, color = colors.tertiary)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.ocr_processing), style = MaterialTheme.typography.bodyMedium, color = colors.tertiary)
                }
                note.ocrStatus == OcrStatus.ERROR -> Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Warning, null, tint = colors.error, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.ocr_error_title), style = MaterialTheme.typography.bodyMedium, color = colors.error)
                }
                else -> Text(
                    preview,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }

            val hasSummary = !note.summary.isNullOrBlank()
            if (hasSummary || isScan) {
                Spacer(Modifier.height(12.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (hasSummary) {
                        StatusChip(
                            stringResource(R.string.badge_summary), colors.secondaryContainer, colors.onSecondaryContainer,
                            leading = { Icon(painterResource(R.drawable.ic_sparkle), null, Modifier.size(14.dp)) }
                        )
                    }
                    if (isScan) {
                        StatusChip(
                            stringResource(R.string.badge_scan), colors.tertiaryContainer, colors.onTertiaryContainer,
                            leading = { Icon(painterResource(R.drawable.ic_scan), null, Modifier.size(14.dp)) }
                        )
                    }
                }
            }
        }
    }
}
