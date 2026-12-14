package com.stan.sumai.ui.study

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.stan.sumai.R
import com.stan.sumai.data.FlashcardEntity
import com.stan.sumai.study.Sm2
import com.stan.sumai.viewmodel.StudyViewModel
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val cardDate = SimpleDateFormat("d MMM", Locale.forLanguageTag("es-MX"))

/** Lista editable de las tarjetas de un apunte. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CardsScreen(noteId: Long, viewModel: StudyViewModel, onBack: () -> Unit) {
    val cards by remember(noteId) { viewModel.observeCards(noteId) }.observeAsState(emptyList())
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val resources = LocalResources.current
    var editing by remember { mutableStateOf<FlashcardEntity?>(null) }
    var deleting by remember { mutableStateOf<FlashcardEntity?>(null) }

    LaunchedEffect(viewModel.cardsError) {
        viewModel.cardsError?.let { snackbar.showSnackbar(it); viewModel.clearCardsError() }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.action_back)) } },
                title = { Text(stringResource(R.string.cards_title) + if (cards.isNotEmpty()) " · ${cards.size}" else "") },
                actions = {
                    if (viewModel.generatingCards) {
                        CircularProgressIndicator(Modifier.padding(end = 16.dp).size(22.dp), strokeWidth = 2.dp)
                    } else {
                        TextButton(onClick = {
                            viewModel.generateCards(noteId) { added ->
                                scope.launch { snackbar.showSnackbar(resources.getQuantityString(R.plurals.cards_added, added, added)) }
                            }
                        }) {
                            Icon(painterResource(R.drawable.ic_sparkle), null, Modifier.size(18.dp))
                            Text(" " + stringResource(R.string.action_generate_more))
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { editing = FlashcardEntity(noteId = noteId, front = "", back = "") },
                icon = { Icon(Icons.Filled.Add, null) },
                text = { Text(stringResource(R.string.action_add_card)) }
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        if (cards.isEmpty()) {
            Text(
                stringResource(R.string.cards_empty),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxSize().padding(padding).padding(40.dp)
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = padding.calculateTopPadding() + 4.dp, bottom = 120.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(cards, key = { it.id }) { card ->
                    FlashcardRow(card, onEdit = { editing = card }, onDelete = { deleting = card }, modifier = Modifier.animateItem())
                }
            }
        }
    }

    editing?.let { card ->
        CardEditorDialog(card, onDismiss = { editing = null }, onSave = { viewModel.saveCard(it); editing = null })
    }
    deleting?.let { card ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text(stringResource(R.string.card_delete_title)) },
            text = { Text(card.front) },
            confirmButton = {
                TextButton(onClick = { viewModel.deleteCard(card.id); deleting = null }) {
                    Text(stringResource(R.string.action_delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text(stringResource(R.string.action_cancel)) } }
        )
    }
}

@Composable
private fun FlashcardRow(card: FlashcardEntity, onEdit: () -> Unit, onDelete: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val due = card.dueAt <= Sm2.endOfDay(System.currentTimeMillis())
    Card(
        onClick = onEdit,
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainerLow),
        border = BorderStroke(1.dp, colors.outlineVariant),
    ) {
        Row(Modifier.padding(start = 18.dp, top = 14.dp, bottom = 14.dp, end = 4.dp), verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                Text(card.front, style = MaterialTheme.typography.titleSmall)
                HorizontalDivider(Modifier.padding(vertical = 8.dp), color = colors.outlineVariant)
                Text(card.back, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                Text(
                    stringResource(R.string.card_next_review, if (due) stringResource(R.string.card_due_now) else cardDate.format(Date(card.dueAt))),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (due) colors.secondary else colors.onSurfaceVariant
                )
            }
            IconButton(onClick = onDelete) { Icon(Icons.Filled.Delete, stringResource(R.string.action_delete), tint = colors.onSurfaceVariant) }
        }
    }
}

/** Crear o editar una tarjeta. Editar el texto conserva su estado de repaso. */
@Composable
private fun CardEditorDialog(card: FlashcardEntity, onDismiss: () -> Unit, onSave: (FlashcardEntity) -> Unit) {
    var front by rememberSaveable(card.id) { mutableStateOf(card.front) }
    var back by rememberSaveable(card.id) { mutableStateOf(card.back) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (card.id == 0L) R.string.card_new else R.string.card_edit)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(front, { front = it }, label = { Text(stringResource(R.string.card_front)) }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(back, { back = it }, label = { Text(stringResource(R.string.card_back)) }, minLines = 3, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(card.copy(front = front.trim(), back = back.trim())) },
                enabled = front.isNotBlank() && back.isNotBlank()
            ) { Text(stringResource(R.string.action_save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } }
    )
}
