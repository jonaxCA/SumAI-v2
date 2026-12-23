package com.stan.sumai.ui.ask

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.stan.sumai.R
import com.stan.sumai.ask.Answer
import com.stan.sumai.ask.AskContent
import com.stan.sumai.ask.AskStage
import com.stan.sumai.ask.Citation
import com.stan.sumai.data.NoteEntity
import com.stan.sumai.ui.components.BrandIllustration
import com.stan.sumai.viewmodel.AskViewModel
import com.stan.sumai.viewmodel.Exchange
import com.stan.sumai.viewmodel.ExchangeState

/** Pregunta a los apuntes: cada respuesta cita la frase del apunte en la que se apoya. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AskScreen(
    viewModel: AskViewModel,
    initialQuestion: String,
    onBack: () -> Unit,
    onOpenCitation: (Citation) -> Unit,
) {
    val enabled by viewModel.enabled.collectAsStateWithLifecycle()
    val notes by viewModel.notes.observeAsState(emptyList())
    var draft by rememberSaveable { mutableStateOf(initialQuestion.take(AskContent.MAX_QUESTION)) }
    val keyboard = LocalSoftwareKeyboardController.current
    val listState = rememberLazyListState()
    val exchanges = viewModel.exchanges

    val send: () -> Unit = {
        if (draft.isNotBlank() && !viewModel.busy) {
            viewModel.ask(draft)
            draft = ""
            keyboard?.hide()
        }
    }

    // Baja a la última pregunta al hacerla y cuando llega su respuesta.
    LaunchedEffect(exchanges.size, exchanges.lastOrNull()?.state is ExchangeState.Working) {
        if (exchanges.isNotEmpty()) listState.animateScrollToItem(exchanges.lastIndex)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.action_back)) }
                },
                title = { Text(stringResource(R.string.ask_title)) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        bottomBar = {
            if (enabled) QuestionBar(draft, viewModel.busy, onChange = { draft = it.take(AskContent.MAX_QUESTION) }, onSend = send)
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        // Permiso → sugerencias → conversación, con fundido entre estados.
        val stage = when {
            !enabled -> 0
            exchanges.isEmpty() -> 1
            else -> 2
        }
        AnimatedContent(
            targetState = stage,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            modifier = Modifier.padding(padding),
            label = "ask"
        ) { s ->
            when (s) {
                0 -> Intro(R.string.ask_consent_title, R.string.ask_consent_body) {
                    Button(onClick = viewModel::enable, modifier = Modifier.height(48.dp)) {
                        Text(stringResource(R.string.ask_consent_accept))
                    }
                }
                1 -> Intro(R.string.ask_empty_title, R.string.ask_empty_body) {
                    Suggestions(notes, onPick = { viewModel.ask(it) })
                }
                else -> LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(24.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(exchanges, key = { it.id }) { exchange ->
                        ExchangeItem(
                            exchange,
                            canRetry = !viewModel.busy,
                            onRetry = { viewModel.retry(exchange) },
                            onOpenCitation = onOpenCitation,
                            modifier = Modifier.animateItem()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuestionBar(draft: String, busy: Boolean, onChange: (String) -> Unit, onSend: () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
        Row(
            Modifier
                .windowInsetsPadding(WindowInsets.ime.union(WindowInsets.navigationBars))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            OutlinedTextField(
                value = draft,
                onValueChange = onChange,
                placeholder = { Text(stringResource(R.string.ask_hint)) },
                shape = RoundedCornerShape(26.dp),
                maxLines = 4,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { onSend() }),
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            FilledIconButton(
                onClick = onSend,
                enabled = draft.isNotBlank() && !busy,
                modifier = Modifier.padding(bottom = 4.dp).size(48.dp)
            ) { Icon(Icons.AutoMirrored.Filled.Send, stringResource(R.string.ask_send), Modifier.size(20.dp)) }
        }
    }
}

/** Ilustración, título, texto y una acción debajo. */
@Composable
private fun Intro(title: Int, body: Int, action: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 28.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        BrandIllustration(painterResource(R.drawable.ic_sparkle), size = 104.dp)
        Spacer(Modifier.height(28.dp))
        Text(stringResource(title), style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        Spacer(Modifier.height(10.dp))
        Text(
            stringResource(body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(24.dp))
        action()
    }
}

/** Preguntas de ejemplo con los apuntes más recientes que tienen un título propio. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Suggestions(notes: List<NoteEntity>, onPick: (String) -> Unit) {
    val titles = remember(notes) {
        notes.filter { it.content.isNotBlank() && !it.title.startsWith("Escaneo ") }
            .map { it.title.trim() }.filter { it.length in 3..40 }.distinct().take(3)
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
        titles.forEach { title ->
            val question = stringResource(R.string.ask_suggestion, title)
            SuggestionChip(onClick = { onPick(question) }, label = { Text(question) })
        }
    }
}

@Composable
private fun ExchangeItem(
    exchange: Exchange,
    canRetry: Boolean,
    onRetry: () -> Unit,
    onOpenCitation: (Citation) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(
            color = colors.primary, contentColor = colors.onPrimary,
            shape = RoundedCornerShape(20.dp, 20.dp, 4.dp, 20.dp),
            modifier = Modifier.align(Alignment.End).widthIn(max = 320.dp)
        ) { Text(exchange.question, Modifier.padding(horizontal = 16.dp, vertical = 10.dp), style = MaterialTheme.typography.bodyLarge) }

        Card(
            // Sin animateContentSize: la lista no podría bajar hasta el final de la respuesta mientras crece.
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(4.dp, 20.dp, 20.dp, 20.dp),
            colors = CardDefaults.cardColors(containerColor = colors.surfaceContainerLow),
            border = BorderStroke(1.dp, colors.outlineVariant)
        ) {
            Column(Modifier.padding(18.dp)) {
                when (val state = exchange.state) {
                    is ExchangeState.Working -> Working(state.stage)
                    is ExchangeState.Answered -> AnswerBody(state.answer, onOpenCitation)
                    ExchangeState.NotFound -> {
                        Text(stringResource(R.string.ask_not_found_title), style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(4.dp))
                        Text(stringResource(R.string.ask_not_found_body), style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                    }
                    is ExchangeState.Failed -> {
                        Text(state.message, style = MaterialTheme.typography.bodyMedium, color = colors.error)
                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(onClick = onRetry, enabled = canRetry) { Text(stringResource(R.string.action_retry)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun Working(stage: AskStage) {
    val text = when (stage) {
        is AskStage.Indexing -> stringResource(R.string.ask_stage_indexing, stage.done, stage.total)
        AskStage.Searching -> stringResource(R.string.ask_stage_searching)
        AskStage.Answering -> stringResource(R.string.ask_stage_answering)
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.secondary)
        Spacer(Modifier.width(12.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.secondary)
    }
}

/** Texto con sus números de cita y, debajo, la frase original de cada una. */
@Composable
private fun AnswerBody(answer: Answer, onOpenCitation: (Citation) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val uncited = stringResource(R.string.ask_uncited)
    val linkStyles = TextLinkStyles(SpanStyle(color = colors.secondary, fontWeight = FontWeight.Bold))

    SelectionContainer {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            answer.parts.forEach { part ->
                Text(
                    buildAnnotatedString {
                        append(part.text)
                        part.citations.forEach { index ->
                            append(" ")
                            withLink(LinkAnnotation.Clickable("cita", linkStyles) { onOpenCitation(answer.citations[index]) }) {
                                append("[${index + 1}]")
                            }
                        }
                        if (part.citations.isEmpty()) {
                            withStyle(SpanStyle(color = colors.onSurfaceVariant, fontStyle = FontStyle.Italic)) { append(" $uncited") }
                        }
                    },
                    style = MaterialTheme.typography.bodyLarge
                )
            }
        }
    }

    Spacer(Modifier.height(16.dp))
    Text(stringResource(R.string.ask_sources), style = MaterialTheme.typography.labelLarge, color = colors.onSurfaceVariant)
    Spacer(Modifier.height(8.dp))
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        answer.citations.forEachIndexed { index, citation ->
            Surface(
                onClick = { onOpenCitation(citation) },
                color = colors.secondaryContainer, contentColor = colors.onSecondaryContainer,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(Modifier.padding(12.dp)) {
                    Surface(color = colors.secondary, contentColor = colors.onSecondary, shape = CircleShape, modifier = Modifier.size(22.dp)) {
                        Box(contentAlignment = Alignment.Center) { Text("${index + 1}", style = MaterialTheme.typography.labelMedium) }
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(citation.noteTitle, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            stringResource(R.string.ask_quote, citation.quote.replace(Regex("\\s+"), " ")),
                            style = MaterialTheme.typography.bodySmall, maxLines = 3, overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
