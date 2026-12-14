package com.stan.sumai.ui.study

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.stan.sumai.R
import com.stan.sumai.study.QuizQuestion
import com.stan.sumai.ui.components.BrandIllustration
import com.stan.sumai.viewmodel.StudyViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val quizDate = SimpleDateFormat("d MMM, HH:mm", Locale.forLanguageTag("es-MX"))

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuizScreen(noteId: Long, viewModel: StudyViewModel, onBack: () -> Unit) {
    LaunchedEffect(noteId) { viewModel.startQuiz(noteId) }
    val questions = viewModel.quiz
    val index = viewModel.quizIndex
    val progress by animateFloatAsState(
        if (questions.isEmpty()) 0f else (index.coerceAtMost(questions.size)).toFloat() / questions.size,
        label = "quizProgress"
    )

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Filled.Close, stringResource(R.string.action_close)) } },
                title = { Text(stringResource(R.string.quiz_title)) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            if (questions.isNotEmpty()) {
                LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp))
            }
            when {
                viewModel.quizLoading -> Centered {
                    BrandIllustration(painterResource(R.drawable.ic_sparkle), size = 104.dp)
                    Spacer(Modifier.height(24.dp))
                    Text(stringResource(R.string.quiz_loading), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.secondary, textAlign = TextAlign.Center)
                }
                viewModel.quizError != null -> Centered {
                    Text(viewModel.quizError.orEmpty(), color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(16.dp))
                    Button(onClick = { viewModel.startQuiz(noteId, force = true) }) { Text(stringResource(R.string.action_retry)) }
                }
                viewModel.quizFinished -> QuizResult(noteId, viewModel, onBack)
                questions.isNotEmpty() -> AnimatedContent(
                    targetState = index,
                    transitionSpec = {
                        (slideInHorizontally(tween(300)) { it / 3 } + fadeIn()) togetherWith
                            (slideOutHorizontally(tween(250)) { -it / 3 } + fadeOut())
                    },
                    label = "question"
                ) { i ->
                    questions.getOrNull(i)?.let { q ->
                        QuestionStep(
                            question = q,
                            number = i + 1,
                            total = questions.size,
                            selected = viewModel.quizAnswers.getOrNull(i),
                            onAnswer = viewModel::answer,
                            onNext = { viewModel.nextQuestion(noteId) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuestionStep(
    question: QuizQuestion,
    number: Int,
    total: Int,
    selected: Int?,
    onAnswer: (Int) -> Unit,
    onNext: () -> Unit,
) {
    val answered = selected != null
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(stringResource(R.string.quiz_question_of, number, total), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        Text(question.question, style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(4.dp))
        question.options.forEachIndexed { i, option ->
            OptionCard(
                text = option,
                state = when {
                    !answered -> OptionState.IDLE
                    i == question.correctIndex -> OptionState.CORRECT
                    i == selected -> OptionState.WRONG
                    else -> OptionState.DIMMED
                },
                enabled = !answered,
                onClick = { onAnswer(i) }
            )
        }
        // La explicación y el botón aparecen después de contestar.
        AnimatedVisibility(answered, enter = expandVertically() + fadeIn()) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (question.explanation.isNotBlank()) {
                    Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh, shape = MaterialTheme.shapes.medium) {
                        Text(question.explanation, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(16.dp))
                    }
                }
                Button(onClick = onNext, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                    Text(stringResource(if (number == total) R.string.quiz_see_result else R.string.quiz_next))
                }
            }
        }
    }
}

private enum class OptionState { IDLE, CORRECT, WRONG, DIMMED }

/** Opción del quiz: al contestar, se pinta verde (correcta) o rojo (la elegida si falló). */
@Composable
private fun OptionCard(text: String, state: OptionState, enabled: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val container by animateColorAsState(
        when (state) {
            OptionState.CORRECT -> colors.tertiaryContainer
            OptionState.WRONG -> colors.errorContainer
            else -> colors.surfaceContainerLow
        },
        label = "optionBg"
    )
    val content by animateColorAsState(
        when (state) {
            OptionState.CORRECT -> colors.onTertiaryContainer
            OptionState.WRONG -> colors.onErrorContainer
            OptionState.DIMMED -> colors.onSurfaceVariant.copy(alpha = 0.6f)
            OptionState.IDLE -> colors.onSurface
        },
        label = "optionFg"
    )
    Card(
        onClick = onClick,
        enabled = enabled,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = container, contentColor = content,
            disabledContainerColor = container, disabledContentColor = content
        ),
        border = BorderStroke(1.dp, if (state == OptionState.IDLE) colors.outlineVariant else container),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(text, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            when (state) {
                OptionState.CORRECT -> Icon(Icons.Filled.Check, null)
                OptionState.WRONG -> Icon(Icons.Filled.Close, null)
                else -> Unit
            }
        }
    }
}

@Composable
private fun QuizResult(noteId: Long, viewModel: StudyViewModel, onBack: () -> Unit) {
    val total = viewModel.quiz.size
    val correct = viewModel.quizCorrect
    // El puntaje y el anillo se llenan con animación al llegar a esta pantalla.
    val shown by animateIntAsState(correct, tween(900), label = "score")
    val ring by animateFloatAsState(if (total == 0) 0f else correct.toFloat() / total, tween(900), label = "ring")
    val history by remember(noteId) { viewModel.observeQuizResults(noteId) }.observeAsState(emptyList())
    val message = when {
        correct == total -> R.string.quiz_perfect
        correct * 2 >= total -> R.string.quiz_good
        else -> R.string.quiz_low
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(stringResource(R.string.quiz_result_title), style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(24.dp))
        Box(contentAlignment = Alignment.Center) {
            CircularProgressIndicator(
                progress = { ring },
                modifier = Modifier.size(170.dp),
                strokeWidth = 12.dp,
                color = MaterialTheme.colorScheme.tertiary,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            )
            Text(stringResource(R.string.quiz_score, shown, total), style = MaterialTheme.typography.headlineMedium)
        }
        Spacer(Modifier.height(20.dp))
        Text(stringResource(message), style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
        Spacer(Modifier.height(24.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = { viewModel.startQuiz(noteId, force = true) }) { Text(stringResource(R.string.quiz_retry)) }
            Button(onClick = onBack) { Text(stringResource(R.string.action_finish)) }
        }
        if (history.isNotEmpty()) {
            Spacer(Modifier.height(32.dp))
            Text(stringResource(R.string.quiz_history), style = MaterialTheme.typography.titleSmall, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            history.forEach { r ->
                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(quizDate.format(Date(r.takenAt)), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                    LinearProgressIndicator(
                        progress = { r.correct.toFloat() / r.total.coerceAtLeast(1) },
                        modifier = Modifier.width(90.dp),
                        color = MaterialTheme.colorScheme.tertiary
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(stringResource(R.string.quiz_score, r.correct, r.total), style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun Centered(content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) { content() }
}
