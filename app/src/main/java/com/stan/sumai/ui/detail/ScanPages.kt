package com.stan.sumai.ui.detail

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.stan.sumai.R
import com.stan.sumai.data.NotePageEntity
import com.stan.sumai.data.OcrEngine
import com.stan.sumai.ui.components.StatusChip
import com.stan.sumai.ui.components.rememberPageBitmap

/** Tira horizontal de miniaturas con el motor que leyó cada página. */
@Composable
fun ScanPagesRow(pages: List<NotePageEntity>, onOpen: (NotePageEntity) -> Unit) {
    Column {
        Text(
            stringResource(R.string.ocr_pages_title, pages.size),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(horizontal = 20.dp)
        )
        Spacer(Modifier.height(12.dp))
        LazyRow(
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(pages, key = { it.id }) { page -> PageThumbnail(page, onClick = { onOpen(page) }) }
        }
    }
}

@Composable
private fun PageThumbnail(page: NotePageEntity, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val px = with(LocalDensity.current) { 220.dp.roundToPx() }
    val bitmap by rememberPageBitmap(page.imagePath, px)

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Card(
            onClick = onClick,
            shape = MaterialTheme.shapes.medium,
            border = BorderStroke(1.dp, colors.outlineVariant),
            colors = CardDefaults.cardColors(containerColor = colors.surfaceContainerHigh),
            modifier = Modifier.size(width = 104.dp, height = 140.dp)
        ) {
            // La miniatura aparece con fundido cuando termina de cargarse.
            AnimatedVisibility(visible = bitmap != null, enter = fadeIn()) {
                bitmap?.let {
                    Image(
                        it,
                        contentDescription = stringResource(R.string.ocr_page_description, page.pageIndex + 1),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        val (label, container, content) = when (page.engine) {
            OcrEngine.GEMINI -> Triple(R.string.ocr_engine_gemini, colors.secondaryContainer, colors.onSecondaryContainer)
            OcrEngine.ML_KIT -> Triple(R.string.ocr_engine_mlkit, colors.tertiaryContainer, colors.onTertiaryContainer)
            else -> Triple(R.string.ocr_engine_pending, colors.surfaceContainerHighest, colors.onSurfaceVariant)
        }
        Text(stringResource(R.string.ocr_page_number, page.pageIndex + 1), style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
        Spacer(Modifier.height(4.dp))
        StatusChip(stringResource(label), container, content)
    }
}

/**
 * Página a pantalla completa para comparar con el texto. Pellizcar para
 * acercar (hasta 4x) y doble toque para volver al tamaño normal.
 */
@Composable
fun PageViewerDialog(page: NotePageEntity, onDismiss: () -> Unit) {
    val px = LocalWindowInfo.current.containerSize.let { maxOf(it.width, it.height) }
    val bitmap by rememberPageBitmap(page.imagePath, px)
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    val transform = rememberTransformableState { _, zoom, pan, _ ->
        scale = (scale * zoom).coerceIn(1f, 4f)
        offset = if (scale == 1f) Offset.Zero else offset + pan
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.92f))) {
            bitmap?.let {
                Image(
                    it,
                    contentDescription = stringResource(R.string.ocr_page_description, page.pageIndex + 1),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                        .pointerInput(Unit) {
                            detectTapGestures(onDoubleTap = { scale = 1f; offset = Offset.Zero })
                        }
                        .transformable(transform)
                        .graphicsLayer {
                            scaleX = scale; scaleY = scale
                            translationX = offset.x; translationY = offset.y
                        }
                )
            }
            IconButton(
                onClick = onDismiss,
                colors = IconButtonDefaults.iconButtonColors(containerColor = Color.Black.copy(alpha = 0.5f), contentColor = Color.White),
                modifier = Modifier.safeDrawingPadding().padding(12.dp).align(Alignment.TopEnd)
            ) { Icon(Icons.Filled.Close, stringResource(R.string.action_close)) }
            Text(
                stringResource(R.string.ocr_zoom_hint),
                color = Color.White.copy(alpha = 0.7f),
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.safeDrawingPadding().padding(20.dp).align(Alignment.BottomCenter)
            )
        }
    }
}
