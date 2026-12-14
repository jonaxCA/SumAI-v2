package com.stan.sumai.ui.editor

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.stan.sumai.R
import com.stan.sumai.viewmodel.NoteViewModel

/**
 * Crear (noteId = null) o editar un apunte. Pide confirmación si hay cambios
 * sin guardar al salir, también con el botón físico de atrás.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteEditorScreen(noteId: Long?, viewModel: NoteViewModel, onDone: () -> Unit) {
    val original by viewModel.selectedNote.observeAsState()
    var title by rememberSaveable { mutableStateOf("") }
    var content by rememberSaveable { mutableStateOf("") }
    var loaded by rememberSaveable { mutableStateOf(noteId == null) }
    var submitted by rememberSaveable { mutableStateOf(false) }
    var confirmDiscard by rememberSaveable { mutableStateOf(false) }
    var saving by rememberSaveable { mutableStateOf(false) }

    // Al editar, llena los campos una sola vez (no pisa lo escrito tras rotar).
    LaunchedEffect(noteId) { if (noteId != null) viewModel.loadNoteById(noteId) }
    LaunchedEffect(original) {
        val note = original
        if (!loaded && note != null && note.id == noteId) {
            title = note.title; content = note.content; loaded = true
        }
    }

    val base = if (noteId == null) null else original
    val validation = NoteValidation.validate(title, content)
    val dirty = loaded && NoteValidation.isDirty(base, title, content)
    val exit: () -> Unit = { if (dirty) { confirmDiscard = true } else { onDone() } }
    val save: () -> Unit = {
        submitted = true
        if (validation.isValid && !saving && loaded) {
            saving = true
            viewModel.save(NoteValidation.build(base, title, content)) { onDone() }
        }
    }

    BackHandler(enabled = dirty) { confirmDiscard = true }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = { IconButton(onClick = exit) { Icon(Icons.Filled.Close, stringResource(R.string.action_cancel)) } },
                title = { Text(stringResource(if (noteId == null) R.string.title_create else R.string.title_edit)) },
                actions = {
                    TextButton(onClick = save, enabled = loaded && !saving) { Text(stringResource(R.string.action_save)) }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text(stringResource(R.string.label_title)) },
                placeholder = { Text(stringResource(R.string.title_hint)) },
                singleLine = true,
                isError = submitted && validation.titleError,
                supportingText = if (submitted && validation.titleError) {
                    { Text(stringResource(R.string.error_title_empty)) }
                } else null,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                shape = MaterialTheme.shapes.medium,
                textStyle = MaterialTheme.typography.titleMedium,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))

            // El contador pasa de gris a verde al llegar al mínimo.
            val length = content.trim().length
            val enough = length >= NoteValidation.MIN_CONTENT_LENGTH
            val counterColor by animateColorAsState(
                when {
                    submitted && !enough -> MaterialTheme.colorScheme.error
                    enough -> MaterialTheme.colorScheme.tertiary
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                },
                label = "counter"
            )
            OutlinedTextField(
                value = content,
                onValueChange = { content = it },
                label = { Text(stringResource(R.string.label_content)) },
                placeholder = { Text(stringResource(R.string.content_hint)) },
                minLines = 12,
                isError = submitted && validation.contentError,
                supportingText = {
                    Text(
                        when {
                            submitted && !enough -> stringResource(R.string.error_content_short, NoteValidation.MIN_CONTENT_LENGTH)
                            enough -> stringResource(R.string.char_count_ok, length)
                            else -> stringResource(R.string.char_count, length, NoteValidation.MIN_CONTENT_LENGTH)
                        },
                        color = counterColor
                    )
                },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                shape = MaterialTheme.shapes.medium,
                colors = OutlinedTextFieldDefaults.colors(),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(20.dp))
            Button(onClick = save, enabled = loaded && !saving, modifier = Modifier.fillMaxWidth().height(54.dp)) {
                Icon(Icons.Filled.Check, null)
                Spacer(Modifier.padding(horizontal = 4.dp))
                Text(stringResource(R.string.action_save))
            }
        }
    }

    if (confirmDiscard) {
        AlertDialog(
            onDismissRequest = { confirmDiscard = false },
            title = { Text(stringResource(R.string.discard_title)) },
            text = { Text(stringResource(R.string.discard_message)) },
            confirmButton = {
                TextButton(onClick = { confirmDiscard = false; onDone() }) {
                    Text(stringResource(R.string.discard_confirm), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { confirmDiscard = false }) { Text(stringResource(R.string.action_cancel)) } }
        )
    }
}
