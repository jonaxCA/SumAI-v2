package com.stan.sumai.ui.study

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.stan.sumai.R
import com.stan.sumai.study.Sm2
import com.stan.sumai.ui.components.StatusChip
import com.stan.sumai.ui.theme.aiGradient
import com.stan.sumai.viewmodel.StudyViewModel

/**
 * Sección "Estudiar" del detalle de un apunte: tarjetas (cuántas y cuántas
 * tocan hoy), último quiz y accesos a repasar, editar tarjetas y hacer quiz.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudySection(
    noteId: Long,
    viewModel: StudyViewModel,
    enabled: Boolean,
    onReview: () -> Unit,
    onCards: () -> Unit,
    onQuiz: () -> Unit,
    onCardsAdded: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val cards by remember(noteId) { viewModel.observeCards(noteId) }.observeAsState(emptyList())
    val results by remember(noteId) { viewModel.observeQuizResults(noteId) }.observeAsState(emptyList())
    val cutoff = Sm2.endOfDay(System.currentTimeMillis())
    val due = cards.count { it.dueAt <= cutoff }
    val lastQuiz = results.firstOrNull()

    Card(
        modifier = modifier.fillMaxWidth().animateContentSize(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainerLow),
        border = BorderStroke(1.dp, colors.outlineVariant),
    ) {
        Column(Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(34.dp).clip(CircleShape).background(colors.aiGradient),
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Filled.Star, null, tint = Color.White, modifier = Modifier.size(18.dp)) }
                Spacer(Modifier.width(12.dp))
                Text(stringResource(R.string.study_section), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                if (viewModel.generatingCards) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = colors.secondary)
            }
            Spacer(Modifier.height(14.dp))

            AnimatedContent(
                targetState = when {
                    viewModel.generatingCards && cards.isEmpty() -> 0
                    cards.isEmpty() -> 1
                    else -> 2
                },
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "study"
            ) { state ->
                when (state) {
                    0 -> Text(stringResource(R.string.cards_generating), style = MaterialTheme.typography.bodyMedium, color = colors.secondary)

                    1 -> Column {
                        Text(stringResource(R.string.study_empty), style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                        Spacer(Modifier.height(16.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { viewModel.generateCards(noteId, onCardsAdded) },
                                enabled = enabled,
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(painterResource(R.drawable.ic_sparkle), null, Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.action_generate_cards))
                            }
                            OutlinedButton(onClick = onQuiz, enabled = enabled, modifier = Modifier.height(48.dp)) {
                                Text(stringResource(R.string.action_quiz))
                            }
                        }
                    }

                    else -> Column {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            StatusChip(pluralStringResource(R.plurals.study_cards_count, cards.size, cards.size), colors.primaryContainer, colors.onPrimaryContainer)
                            if (due > 0) {
                                StatusChip(pluralStringResource(R.plurals.study_due_count, due, due), colors.secondaryContainer, colors.onSecondaryContainer)
                            }
                            lastQuiz?.let {
                                StatusChip(stringResource(R.string.study_last_quiz, it.correct, it.total), colors.tertiaryContainer, colors.onTertiaryContainer)
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                        // "Repasar" va solo en su fila: con tres botones en una, el texto se cortaba.
                        Button(onClick = onReview, enabled = due > 0, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                            Icon(Icons.Filled.PlayArrow, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.action_review))
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilledTonalButton(onClick = onCards, modifier = Modifier.weight(1f).height(48.dp)) {
                                Icon(Icons.AutoMirrored.Filled.List, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.action_view_cards))
                            }
                            FilledTonalButton(onClick = onQuiz, enabled = enabled, modifier = Modifier.weight(1f).height(48.dp)) {
                                Icon(Icons.Filled.CheckCircle, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.action_quiz))
                            }
                        }
                    }
                }
            }

            val error = viewModel.cardsError
            AnimatedVisibility(error != null, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                Surface(
                    color = colors.errorContainer, contentColor = colors.onErrorContainer,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.padding(top = 12.dp).fillMaxWidth()
                ) { Text(error.orEmpty(), style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(12.dp)) }
            }
        }
    }
}
