package com.stan.sumai.ui.detail

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.stan.sumai.R
import com.stan.sumai.ask.QuoteLocator
import com.stan.sumai.data.AppSettings
import com.stan.sumai.data.NoteEntity
import com.stan.sumai.data.NotePageEntity
import com.stan.sumai.data.OcrStatus
import com.stan.sumai.ui.components.OcrModeDialog
import com.stan.sumai.ui.components.StatusChip
import com.stan.sumai.ui.study.StudySection
import com.stan.sumai.viewmodel.NoteViewModel
import com.stan.sumai.viewmodel.StudyViewModel
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val detailDate = SimpleDateFormat("d 'de' MMMM, HH:mm", Locale.forLanguageTag("es-MX"))

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NoteDetailScreen(
    noteId: Long,
    /** Frase citada en una respuesta: se resalta y la pantalla baja hasta ella. */
    quote: String?,
    viewModel: NoteViewModel,
    studyViewModel: StudyViewModel,
    onBack: () -> Unit,
    onEdit: (Long) -> Unit,
    onReview: () -> Unit,
    onCards: () -> Unit,
    onQuiz: () -> Unit,
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    // remember: cada llamada a observeNote crea un LiveData nuevo; sin él se
    // volvería a suscribir en cada recomposición.
    val note by remember(noteId) { viewModel.observeNote(noteId) }.observeAsState()
    val pages by remember(noteId) { viewModel.observePages(noteId) }.observeAsState(emptyList())
    val summary by viewModel.summary.observeAsState("")
    val isLoading by viewModel.isLoading.observeAsState(false)
    val error by viewModel.errorMessage.observeAsState("")
    val fontSize by AppSettings.get(context).fontSize.collectAsStateWithLifecycle()
    val fontScale = AppSettings.fontScale(fontSize)

    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val scroll = rememberScrollState()
    // El título aparece en la barra superior cuando el del cuerpo sale de la vista.
    val showTitleInBar by remember { derivedStateOf { scroll.value > 180 } }

    var menuOpen by remember { mutableStateOf(false) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    var askReread by rememberSaveable { mutableStateOf(false) }
    var viewingPage by remember { mutableStateOf<NotePageEntity?>(null) }

    // El resumen guardado manda (por ejemplo, al terminar el OCR o al volver de editar).
    LaunchedEffect(note?.summary, note?.id) { note?.let(viewModel::showSavedSummary) }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.action_back)) }
                },
                title = {
                    AnimatedVisibility(showTitleInBar, enter = fadeIn(), exit = fadeOut()) {
                        Text(note?.title.orEmpty(), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                },
                actions = {
                    val current = note
                    IconButton(onClick = { current?.let { onEdit(it.id) } }, enabled = current != null && !current.isProcessingOcr) {
                        Icon(Icons.Filled.Edit, stringResource(R.string.action_edit))
                    }
                    IconButton(onClick = { menuOpen = true }) { Icon(Icons.Filled.MoreVert, stringResource(R.string.action_more)) }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        if (current?.ocrStatus != null && !current.isProcessingOcr) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.action_reread)) },
                                leadingIcon = { Icon(Icons.Filled.Refresh, null) },
                                onClick = { menuOpen = false; askReread = true }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_delete)) },
                            leadingIcon = { Icon(Icons.Filled.Delete, null) },
                            onClick = { menuOpen = false; confirmDelete = true }
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = if (showTitleInBar) MaterialTheme.colorScheme.surfaceContainer else MaterialTheme.colorScheme.background
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        val current = note ?: return@Scaffold   // cargando o recién borrada
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(scroll)
                .padding(bottom = 32.dp)
        ) {
            Column(Modifier.padding(horizontal = 20.dp)) {
                Text(current.title, style = MaterialTheme.typography.headlineMedium)
                Spacer(Modifier.height(10.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusChip(
                        detailDate.format(Date(current.createdAt)),
                        MaterialTheme.colorScheme.surfaceContainerHigh, MaterialTheme.colorScheme.onSurfaceVariant,
                        leading = { Icon(Icons.Filled.DateRange, null, Modifier.size(14.dp)) }
                    )
                    if (current.ocrStatus != null) {
                        StatusChip(
                            stringResource(R.string.badge_scan),
                            MaterialTheme.colorScheme.tertiaryContainer, MaterialTheme.colorScheme.onTertiaryContainer,
                            leading = { Icon(painterResource(R.drawable.ic_scan), null, Modifier.size(14.dp)) }
                        )
                    }
                }

                OcrBanner(current, onReread = { askReread = true })

                Spacer(Modifier.height(20.dp))
                if (current.content.isNotBlank()) {
                    NoteContent(current.content, quote, fontScale, scroll)
                }
            }

            if (pages.isNotEmpty()) {
                Spacer(Modifier.height(28.dp))
                ScanPagesRow(pages, onOpen = { viewingPage = it })
            }

            Spacer(Modifier.height(28.dp))
            SummaryCard(
                summary = summary,
                isLoading = isLoading,
                error = error,
                enabled = !current.isProcessingOcr && current.content.isNotBlank(),
                fontScale = fontScale,
                onGenerate = { viewModel.generateSummary(current) },
                onCopy = {
                    copyToClipboard(context, summary)
                    scope.launch { snackbar.showSnackbar(resources.getString(R.string.copied_to_clipboard)) }
                },
                modifier = Modifier.padding(horizontal = 20.dp)
            )

            Spacer(Modifier.height(16.dp))
            StudySection(
                noteId = noteId,
                viewModel = studyViewModel,
                enabled = !current.isProcessingOcr && current.content.isNotBlank(),
                onReview = onReview,
                onCards = onCards,
                onQuiz = onQuiz,
                onCardsAdded = { added ->
                    scope.launch { snackbar.showSnackbar(resources.getQuantityString(R.plurals.cards_added, added, added)) }
                },
                modifier = Modifier.padding(horizontal = 20.dp)
            )
        }
    }

    viewingPage?.let { PageViewerDialog(it, onDismiss = { viewingPage = null }) }

    if (askReread) {
        OcrModeDialog(
            onDismiss = { askReread = false },
            onConfirm = { mode -> askReread = false; viewModel.rereadScan(noteId, mode) }
        )
    }

    if (confirmDelete) {
        val current = note
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            icon = { Icon(Icons.Filled.Delete, null) },
            title = { Text(stringResource(R.string.delete_title)) },
            text = { Text(stringResource(R.string.delete_message, current?.title.orEmpty())) },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    current?.let {
                        viewModel.delete(it) {
                            Toast.makeText(context.applicationContext, R.string.note_deleted, Toast.LENGTH_SHORT).show()
                            onBack()
                        }
                    }
                }) { Text(stringResource(R.string.action_delete), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.action_cancel)) } }
        )
    }
}

/** Texto del apunte. Si viene de una cita, resalta [quote] y baja una vez hasta ella. */
@Composable
private fun NoteContent(content: String, quote: String?, fontScale: Float, scroll: ScrollState) {
    val highlight = MaterialTheme.colorScheme.secondaryContainer
    val onHighlight = MaterialTheme.colorScheme.onSecondaryContainer
    // Si el apunte cambió y la frase ya no está, se muestra sin resaltar.
    val span = remember(content, quote) { quote?.let { QuoteLocator.find(content, it) } }
    val text = remember(content, span, highlight, onHighlight) {
        buildAnnotatedString {
            append(content)
            span?.let { addStyle(SpanStyle(background = highlight, color = onHighlight, fontWeight = FontWeight.SemiBold), it.start, it.end) }
        }
    }
    // Alto de la frase dentro del contenido desplazable: posición del texto + línea.
    var top by remember { mutableStateOf<Float?>(null) }
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    var shown by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(span, top != null && layout != null) {
        val line = layout?.takeIf { span != null && !shown }?.getBoundingBox(span!!.start) ?: return@LaunchedEffect
        val offset = top ?: return@LaunchedEffect
        // La frase queda a un tercio de la pantalla, con algo de contexto arriba.
        scroll.animateScrollTo((offset + line.top - scroll.viewportSize / 3f).toInt().coerceAtLeast(0))
        shown = true
    }
    SelectionContainer(Modifier.onPlaced { top = it.positionInParent().y }) {
        Text(
            text,
            onTextLayout = { layout = it },
            style = MaterialTheme.typography.bodyLarge.let {
                it.copy(fontSize = it.fontSize * fontScale, lineHeight = it.lineHeight * fontScale)
            }
        )
    }
}

/** Estado del OCR: leyendo, error o aviso de que Gemini no estuvo disponible. */
@Composable
private fun OcrBanner(note: NoteEntity, onReread: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val isError = note.ocrStatus == OcrStatus.ERROR
    val message = when {
        note.ocrStatus == null -> null
        note.isProcessingOcr -> listOfNotNull(stringResource(R.string.ocr_processing), note.ocrError).joinToString("\n")
        isError -> stringResource(R.string.ocr_error_title) + "\n" + note.ocrError.orEmpty()
        else -> note.ocrError   // terminado: solo si hay aviso
    }

    AnimatedVisibility(message != null, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
        Surface(
            color = if (isError) colors.errorContainer else colors.tertiaryContainer,
            contentColor = if (isError) colors.onErrorContainer else colors.onTertiaryContainer,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.padding(top = 16.dp).fillMaxWidth()
        ) {
            Column(Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.Top) {
                    Icon(
                        if (isError) Icons.Filled.Warning else Icons.Filled.Refresh,
                        null, Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(message.orEmpty(), style = MaterialTheme.typography.bodyMedium)
                }
                if (note.isProcessingOcr) {
                    Spacer(Modifier.height(12.dp))
                    LinearProgressIndicator(Modifier.fillMaxWidth(), color = colors.tertiary, trackColor = colors.surface)
                } else {
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(onClick = onReread, modifier = Modifier.align(Alignment.End)) {
                        Text(stringResource(R.string.action_reread))
                    }
                }
            }
        }
    }
}

private fun copyToClipboard(context: Context, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText("Resumen SumAI", text))
}
