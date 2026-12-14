package com.stan.sumai.ui.detail

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.stan.sumai.R
import com.stan.sumai.ui.theme.aiGradient

private enum class SummaryState { EMPTY, LOADING, READY }

/**
 * Tarjeta del resumen con IA. Pasa entre "vacío", "generando" y "listo" con
 * transiciones; si se regenera, el resumen anterior se queda visible con un
 * indicador hasta que llega el nuevo.
 */
@Composable
fun SummaryCard(
    summary: String,
    isLoading: Boolean,
    error: String,
    enabled: Boolean,
    fontScale: Float,
    onGenerate: () -> Unit,
    onCopy: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val state = when {
        summary.isNotBlank() -> SummaryState.READY
        isLoading -> SummaryState.LOADING
        else -> SummaryState.EMPTY
    }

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
                ) {
                    Icon(painterResource(R.drawable.ic_sparkle), null, tint = Color.White, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.width(12.dp))
                Text(stringResource(R.string.summary_section), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                if (isLoading && state == SummaryState.READY) {
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = colors.secondary)
                }
            }
            Spacer(Modifier.height(14.dp))

            AnimatedContent(
                targetState = state,
                transitionSpec = { fadeIn(tween(300)) togetherWith fadeOut(tween(200)) },
                label = "summary"
            ) { s ->
                when (s) {
                    SummaryState.EMPTY -> Column {
                        Text(
                            stringResource(R.string.summary_placeholder),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant
                        )
                        Spacer(Modifier.height(16.dp))
                        Button(onClick = onGenerate, enabled = enabled, modifier = Modifier.fillMaxWidth().height(50.dp)) {
                            Icon(painterResource(R.drawable.ic_sparkle), null, Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.action_generate_summary))
                        }
                    }

                    SummaryState.LOADING -> Column {
                        SkeletonLines()
                        Spacer(Modifier.height(12.dp))
                        Text(
                            stringResource(R.string.summary_loading),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.secondary
                        )
                    }

                    SummaryState.READY -> Column {
                        SelectionContainer {
                            Text(
                                summary,
                                style = MaterialTheme.typography.bodyLarge.let {
                                    it.copy(fontSize = it.fontSize * fontScale, lineHeight = it.lineHeight * fontScale)
                                },
                                modifier = Modifier.alpha(if (isLoading) 0.5f else 1f)
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            TextButton(onClick = onCopy) {
                                Icon(painterResource(R.drawable.ic_copy), null, Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.action_copy))
                            }
                            TextButton(onClick = onGenerate, enabled = enabled && !isLoading) {
                                Icon(Icons.Filled.Refresh, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.action_regenerate))
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(visible = error.isNotBlank(), enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                Surface(
                    color = colors.errorContainer,
                    contentColor = colors.onErrorContainer,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.padding(top = 12.dp).fillMaxWidth()
                ) {
                    Text(error, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(12.dp))
                }
            }
        }
    }
}

/** Renglones "fantasma" que laten mientras Gemini genera el resumen. */
@Composable
private fun SkeletonLines() {
    val pulse = rememberInfiniteTransition(label = "skeleton").animateFloat(
        initialValue = 0.35f, targetValue = 0.85f,
        animationSpec = infiniteRepeatable(tween(800), RepeatMode.Reverse),
        label = "pulse"
    )
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        listOf(1f, 0.92f, 0.7f).forEach { width ->
            Box(
                Modifier
                    .fillMaxWidth(width)
                    .height(14.dp)
                    .alpha(pulse.value)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondaryContainer)
            )
        }
    }
}
