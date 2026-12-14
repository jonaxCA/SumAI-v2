package com.stan.sumai.ui.study

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.stan.sumai.R
import com.stan.sumai.data.FlashcardEntity
import com.stan.sumai.study.Grade
import com.stan.sumai.study.Sm2
import com.stan.sumai.ui.components.BrandIllustration
import com.stan.sumai.viewmodel.StudyViewModel

/**
 * Sesión de repaso con SM-2: tarjetas que se voltean, cuatro botones con el
 * intervalo que daría cada uno y una pantalla final. [noteId] null repasa
 * las tarjetas de todos los apuntes ("Repaso de hoy").
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReviewScreen(noteId: Long?, viewModel: StudyViewModel, onBack: () -> Unit) {
    LaunchedEffect(noteId) { viewModel.startSession(noteId) }
    val total = viewModel.session.size
    val index = viewModel.sessionIndex
    val progress by animateFloatAsState(if (total == 0) 0f else index.toFloat() / total, label = "progress")

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Filled.Close, stringResource(R.string.action_close)) } },
                title = {
                    Column {
                        Text(stringResource(R.string.review_title))
                        if (total > 0 && index < total) {
                            Text(
                                stringResource(R.string.review_progress, index + 1, total),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp))
            when {
                !viewModel.sessionLoaded -> Unit
                total == 0 -> EndMessage(
                    R.string.review_nothing_title, stringResource(R.string.review_nothing_subtitle), onBack
                )
                index >= total -> EndMessage(
                    R.string.review_done_title,
                    pluralStringResource(R.plurals.review_done_subtitle, viewModel.reviewedCount, viewModel.reviewedCount),
                    onBack,
                    celebrate = true
                )
                else -> AnimatedContent(
                    targetState = index,
                    transitionSpec = {
                        (slideInHorizontally(tween(300)) { it / 3 } + fadeIn(tween(300))) togetherWith
                            (slideOutHorizontally(tween(250)) { -it / 3 } + fadeOut(tween(200)))
                    },
                    label = "card"
                ) { i ->
                    viewModel.session.getOrNull(i)?.let { card ->
                        CardStep(card, onGrade = viewModel::grade)
                    }
                }
            }
        }
    }
}

@Composable
private fun CardStep(card: FlashcardEntity, onGrade: (Grade) -> Unit) {
    // Clave por tarjeta: una tarjeta repetida con "Otra vez" vuelve a empezar volteada al frente.
    var flipped by rememberSaveable(card.id, card.dueAt) { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().padding(20.dp)) {
        FlipCard(card, flipped, onFlip = { flipped = !flipped }, modifier = Modifier.weight(1f))
        Spacer(Modifier.height(16.dp))
        Box(Modifier.height(88.dp)) {
            if (!flipped) {
                Text(
                    stringResource(R.string.review_tap_to_flip),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().align(Alignment.Center)
                )
            }
            // Los botones suben al voltear la tarjeta. Nombre completo: dentro del Box
            // Kotlin elegiría la versión de ColumnScope del Column de afuera.
            androidx.compose.animation.AnimatedVisibility(
                visible = flipped,
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut()
            ) {
                GradeButtons(card, onGrade)
            }
        }
    }
}

/** Tarjeta que gira sobre el eje Y: frente de 0° a 90°, reverso de 90° a 180°. */
@Composable
private fun FlipCard(card: FlashcardEntity, flipped: Boolean, onFlip: () -> Unit, modifier: Modifier = Modifier) {
    val rotation by animateFloatAsState(if (flipped) 180f else 0f, tween(450), label = "flip")
    val showBack = rotation > 90f
    val colors = MaterialTheme.colorScheme

    Card(
        onClick = onFlip,
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                rotationY = rotation
                cameraDistance = 14f * density
            },
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(
            containerColor = if (showBack) colors.secondaryContainer else colors.surfaceContainerHigh
        ),
        border = BorderStroke(1.dp, colors.outlineVariant),
    ) {
        Column(
            Modifier
                .fillMaxSize()
                // El reverso se gira otros 180° para que el texto no se vea en espejo.
                .graphicsLayer { if (showBack) rotationY = 180f }
                .verticalScroll(rememberScrollState())
                .padding(28.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                stringResource(if (showBack) R.string.review_answer else R.string.review_question).uppercase(),
                style = MaterialTheme.typography.labelMedium,
                color = if (showBack) colors.onSecondaryContainer else colors.primary
            )
            Spacer(Modifier.height(16.dp))
            Text(
                if (showBack) card.back else card.front,
                style = if (showBack) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center,
                color = if (showBack) colors.onSecondaryContainer else colors.onSurface
            )
        }
    }
}

@Composable
private fun GradeButtons(card: FlashcardEntity, onGrade: (Grade) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val options = listOf(
        Triple(Grade.AGAIN, R.string.grade_again, colors.errorContainer to colors.onErrorContainer),
        Triple(Grade.HARD, R.string.grade_hard, colors.surfaceContainerHighest to colors.onSurface),
        Triple(Grade.GOOD, R.string.grade_good, colors.primaryContainer to colors.onPrimaryContainer),
        Triple(Grade.EASY, R.string.grade_easy, colors.tertiaryContainer to colors.onTertiaryContainer),
    )
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { (grade, label, palette) ->
            GradeButton(label, Sm2.intervalLabel(card, grade), palette.first, palette.second, Modifier.weight(1f)) { onGrade(grade) }
        }
    }
}

@Composable
private fun GradeButton(@StringRes label: Int, interval: String, container: Color, content: Color, modifier: Modifier, onClick: () -> Unit) {
    FilledTonalButton(
        onClick = onClick,
        modifier = modifier.height(72.dp),
        shape = MaterialTheme.shapes.medium,
        colors = androidx.compose.material3.ButtonDefaults.filledTonalButtonColors(containerColor = container, contentColor = content),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(4.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(stringResource(label), style = MaterialTheme.typography.labelLarge, maxLines = 1)
            Text(interval, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun EndMessage(@StringRes title: Int, subtitle: String, onDone: () -> Unit, celebrate: Boolean = false) {
    Column(
        Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Al terminar, la ilustración entra con un pequeño rebote (el estado
        // empieza oculto para que la animación de entrada sí se vea).
        val appear = remember { MutableTransitionState(false).apply { targetState = true } }
        AnimatedVisibility(appear, enter = scaleIn(spring(dampingRatio = 0.45f)) + fadeIn()) {
            BrandIllustration(
                androidx.compose.ui.graphics.vector.rememberVectorPainter(Icons.Filled.CheckCircle),
                size = 120.dp,
                floating = celebrate
            )
        }
        Spacer(Modifier.height(28.dp))
        Text(stringResource(title), style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        Spacer(Modifier.height(28.dp))
        Button(onClick = onDone) { Text(stringResource(R.string.action_finish)) }
    }
}
