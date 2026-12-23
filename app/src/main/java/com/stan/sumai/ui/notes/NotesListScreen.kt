package com.stan.sumai.ui.notes

import android.app.Activity
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions
import com.google.mlkit.vision.documentscanner.GmsDocumentScanning
import com.google.mlkit.vision.documentscanner.GmsDocumentScanningResult
import com.stan.sumai.R
import com.stan.sumai.data.NoteEntity
import com.stan.sumai.ui.components.AskRow
import com.stan.sumai.ui.components.BrandIllustration
import com.stan.sumai.ui.components.OcrModeDialog
import com.stan.sumai.ui.components.StatusChip
import com.stan.sumai.ui.components.findActivity
import com.stan.sumai.ui.theme.aiGradient
import com.stan.sumai.viewmodel.NoteViewModel
import com.stan.sumai.viewmodel.StudyViewModel
import androidx.compose.foundation.background
import androidx.compose.material.icons.filled.PlayArrow
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import kotlinx.coroutines.launch
import java.util.Calendar

/** Máximo de páginas por escaneo (una nota). */
private const val MAX_PAGES = 20

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotesListScreen(
    viewModel: NoteViewModel,
    studyViewModel: StudyViewModel,
    onOpenNote: (Long) -> Unit,
    onNewNote: () -> Unit,
    onSearch: () -> Unit,
    onSettings: () -> Unit,
    onReviewToday: () -> Unit,
    onAsk: () -> Unit,
) {
    val notes by viewModel.allNotes.observeAsState()
    // Se vuelve a consultar al regresar a la lista (p. ej., tras un repaso o al cambiar de día).
    val dueToday by remember(LocalLifecycleOwner.current.lifecycle.currentStateAsState().value) {
        studyViewModel.observeDueToday()
    }.observeAsState(0)
    val context = LocalContext.current
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val listState = rememberLazyListState()
    // Los botones flotantes se compactan (solo ícono) al bajar por la lista.
    val expandedFab by remember { derivedStateOf { listState.firstVisibleItemIndex == 0 } }

    // ── Escáner de documentos de ML Kit (Play services) ───────────────────────
    var pendingPages by remember { mutableStateOf<List<Uri>?>(null) }
    val scanLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            pendingPages = GmsDocumentScanningResult.fromActivityResultIntent(result.data)
                ?.pages?.map { it.imageUri }?.takeIf { it.isNotEmpty() }
        }
    }
    val openScanner: () -> Unit = {
        val activity = context.findActivity()
        if (activity != null) {
            GmsDocumentScanning.getClient(
                GmsDocumentScannerOptions.Builder()
                    .setScannerMode(GmsDocumentScannerOptions.SCANNER_MODE_FULL)
                    .setGalleryImportAllowed(true)
                    .setPageLimit(MAX_PAGES)
                    .setResultFormats(GmsDocumentScannerOptions.RESULT_FORMAT_JPEG)
                    .build()
            ).getStartScanIntent(activity)
                .addOnSuccessListener { scanLauncher.launch(IntentSenderRequest.Builder(it).build()) }
                .addOnFailureListener { e ->
                    scope.launch { snackbar.showSnackbar(resources.getString(R.string.scan_unavailable, e.message)) }
                }
        }
    }

    pendingPages?.let { pages ->
        OcrModeDialog(
            onDismiss = { pendingPages = null },
            onConfirm = { mode ->
                pendingPages = null
                viewModel.startScan(pages, mode) { outcome ->
                    val message = outcome.fold(
                        onSuccess = { resources.getString(R.string.scan_queued) },
                        onFailure = { resources.getString(R.string.scan_failed, it.message) }
                    )
                    scope.launch { snackbar.showSnackbar(message) }
                }
            }
        )
    }

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LargeTopAppBar(
                title = { Text(stringResource(R.string.my_notes)) },
                actions = {
                    IconButton(onClick = onSearch) { Icon(Icons.Filled.Search, stringResource(R.string.search_hint)) }
                    IconButton(onClick = onSettings) { Icon(Icons.Filled.Settings, stringResource(R.string.settings_title)) }
                },
                scrollBehavior = scrollBehavior,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer
                )
            )
        },
        floatingActionButton = {
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                ExtendedFloatingActionButton(
                    onClick = openScanner,
                    expanded = expandedFab,
                    icon = { Icon(painterResource(R.drawable.ic_scan), null) },
                    text = { Text(stringResource(R.string.action_scan)) },
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                    elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 3.dp)
                )
                ExtendedFloatingActionButton(
                    onClick = onNewNote,
                    expanded = expandedFab,
                    icon = { Icon(Icons.Filled.Add, null) },
                    text = { Text(stringResource(R.string.new_note)) },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                )
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        val list = notes ?: return@Scaffold   // todavía cargando de Room
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp, end = 16.dp,
                top = padding.calculateTopPadding() + 4.dp,
                bottom = padding.calculateBottomPadding() + 160.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "header") { ListHeader(list, onSearch, onAsk) }
            if (dueToday > 0) {
                item(key = "review") { ReviewTodayBanner(dueToday, onReviewToday, Modifier.animateItem()) }
            }
            if (list.isEmpty()) {
                item(key = "empty") { EmptyState(Modifier.animateItem()) }
            }
            items(list, key = { it.id }) { note ->
                // animateItem: las tarjetas aparecen, se reordenan y se van con animación.
                NoteCard(note, onClick = { onOpenNote(note.id) }, modifier = Modifier.animateItem())
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ListHeader(notes: List<NoteEntity>, onSearch: () -> Unit, onAsk: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val greeting = when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
        in 5..11 -> R.string.greeting_morning
        in 12..18 -> R.string.greeting_afternoon
        else -> R.string.greeting_evening
    }
    Column(Modifier.padding(horizontal = 4.dp)) {
        Text(stringResource(greeting), style = MaterialTheme.typography.titleMedium, color = colors.onSurfaceVariant)
        Spacer(Modifier.height(12.dp))
        // Barra de búsqueda (abre la pantalla de búsqueda)
        androidx.compose.material3.Surface(
            onClick = onSearch,
            shape = MaterialTheme.shapes.extraLarge,
            color = colors.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth().height(52.dp)
        ) {
            androidx.compose.foundation.layout.Row(
                Modifier.padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.Search, null, tint = colors.onSurfaceVariant)
                Spacer(Modifier.padding(horizontal = 6.dp))
                Text(stringResource(R.string.search_hint), color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodyLarge)
            }
        }
        if (notes.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            AskRow(stringResource(R.string.ask_entry), onAsk)
        }
        AnimatedVisibility(visible = notes.isNotEmpty(), enter = fadeIn() + scaleIn(initialScale = 0.9f), exit = fadeOut() + scaleOut()) {
            FlowRow(
                Modifier.padding(top = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StatusChip(pluralStringResource(R.plurals.stats_notes, notes.size, notes.size), colors.primaryContainer, colors.onPrimaryContainer)
                val summaries = notes.count { !it.summary.isNullOrBlank() }
                if (summaries > 0) {
                    StatusChip(pluralStringResource(R.plurals.stats_summaries, summaries, summaries), colors.secondaryContainer, colors.onSecondaryContainer)
                }
                val scans = notes.count { it.ocrStatus != null }
                if (scans > 0) {
                    StatusChip(pluralStringResource(R.plurals.stats_scans, scans, scans), colors.tertiaryContainer, colors.onTertiaryContainer)
                }
            }
        }
        Spacer(Modifier.height(4.dp))
    }
}

/** Aviso con el degradado de marca: cuántas tarjetas tocan hoy en todos los apuntes. */
@Composable
private fun ReviewTodayBanner(count: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
    androidx.compose.material3.Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        color = androidx.compose.ui.graphics.Color.Transparent,
        modifier = modifier.fillMaxWidth()
    ) {
        androidx.compose.foundation.layout.Row(
            Modifier
                .background(MaterialTheme.colorScheme.aiGradient)
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.review_today_title), style = MaterialTheme.typography.titleMedium, color = androidx.compose.ui.graphics.Color.White)
                Text(
                    pluralStringResource(R.plurals.review_today_subtitle, count, count),
                    style = MaterialTheme.typography.bodyMedium,
                    color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.85f)
                )
            }
            Icon(Icons.Filled.PlayArrow, stringResource(R.string.action_review), tint = androidx.compose.ui.graphics.Color.White)
        }
    }
}

@Composable
private fun EmptyState(modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxWidth().padding(top = 48.dp, start = 24.dp, end = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        BrandIllustration(androidx.compose.ui.graphics.vector.rememberVectorPainter(Icons.Filled.Create), size = 120.dp)
        Spacer(Modifier.height(28.dp))
        Text(stringResource(R.string.empty_title), style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.empty_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}
