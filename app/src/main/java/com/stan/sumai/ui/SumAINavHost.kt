package com.stan.sumai.ui

import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.stan.sumai.data.AppSettings
import com.stan.sumai.ui.detail.NoteDetailScreen
import com.stan.sumai.ui.editor.NoteEditorScreen
import com.stan.sumai.ui.notes.NotesListScreen
import com.stan.sumai.ui.onboarding.OnboardingScreen
import com.stan.sumai.ui.search.SearchScreen
import com.stan.sumai.ui.settings.SettingsScreen
import com.stan.sumai.ui.study.CardsScreen
import com.stan.sumai.ui.study.QuizScreen
import com.stan.sumai.ui.study.ReviewScreen
import com.stan.sumai.viewmodel.NoteViewModel
import com.stan.sumai.viewmodel.StudyViewModel

private object Routes {
    const val ONBOARDING = "onboarding"
    const val LIST = "list"
    const val SEARCH = "search"
    const val SETTINGS = "settings"
    const val DETAIL = "detail/{noteId}"
    const val EDITOR = "editor?noteId={noteId}"
    const val CARDS = "cards/{noteId}"
    const val REVIEW = "review?noteId={noteId}"
    const val QUIZ = "quiz/{noteId}"
    fun detail(id: Long) = "detail/$id"
    fun editor(id: Long? = null) = if (id == null) "editor" else "editor?noteId=$id"
    fun cards(id: Long) = "cards/$id"
    /** Sin [id]: repaso de hoy de todos los apuntes. */
    fun review(id: Long? = null) = if (id == null) "review" else "review?noteId=$id"
    fun quiz(id: Long) = "quiz/$id"
}

private const val DURATION = 320

/**
 * Navegación de la app. Cada destino tiene su propio NoteViewModel (como los
 * Fragments de antes). Transiciones: deslizamiento + fundido entre pantallas.
 */
@Composable
fun SumAINavHost() {
    val nav = rememberNavController()
    val settings = AppSettings.get(LocalContext.current)
    val start = if (settings.onboardingDone) Routes.LIST else Routes.ONBOARDING

    NavHost(
        navController = nav,
        startDestination = start,
        enterTransition = { slideIntoContainer(SlideDirection.Start, tween(DURATION, easing = FastOutSlowInEasing)) { it / 5 } + fadeIn(tween(DURATION)) },
        exitTransition = { fadeOut(tween(DURATION / 2)) },
        popEnterTransition = { fadeIn(tween(DURATION)) + scaleIn(tween(DURATION), initialScale = 0.96f) },
        popExitTransition = { slideOutOfContainer(SlideDirection.End, tween(DURATION, easing = FastOutSlowInEasing)) { it / 5 } + fadeOut(tween(DURATION)) },
    ) {
        composable(Routes.ONBOARDING) {
            OnboardingScreen(onFinish = {
                settings.setOnboardingDone()
                nav.navigate(Routes.LIST) { popUpTo(Routes.ONBOARDING) { inclusive = true } }
            })
        }
        composable(Routes.LIST) {
            NotesListScreen(
                viewModel = viewModel<NoteViewModel>(),
                studyViewModel = viewModel<StudyViewModel>(),
                onOpenNote = { nav.navigate(Routes.detail(it)) },
                onNewNote = { nav.navigate(Routes.editor()) },
                onSearch = { nav.navigate(Routes.SEARCH) },
                onSettings = { nav.navigate(Routes.SETTINGS) },
                onReviewToday = { nav.navigate(Routes.review()) },
            )
        }
        composable(Routes.SEARCH) {
            SearchScreen(
                viewModel = viewModel<NoteViewModel>(),
                onBack = { nav.popBackStack() },
                onOpenNote = { nav.navigate(Routes.detail(it)) },
            )
        }
        composable(Routes.SETTINGS) {
            SettingsScreen(onBack = { nav.popBackStack() })
        }
        composable(Routes.DETAIL, arguments = listOf(navArgument("noteId") { type = NavType.LongType })) { entry ->
            val id = entry.arguments?.getLong("noteId") ?: return@composable
            NoteDetailScreen(
                noteId = id,
                viewModel = viewModel<NoteViewModel>(),
                studyViewModel = viewModel<StudyViewModel>(),
                onBack = { nav.popBackStack() },
                onEdit = { nav.navigate(Routes.editor(it)) },
                onReview = { nav.navigate(Routes.review(id)) },
                onCards = { nav.navigate(Routes.cards(id)) },
                onQuiz = { nav.navigate(Routes.quiz(id)) },
            )
        }
        composable(Routes.CARDS, arguments = listOf(navArgument("noteId") { type = NavType.LongType })) { entry ->
            val id = entry.arguments?.getLong("noteId") ?: return@composable
            CardsScreen(noteId = id, viewModel = viewModel<StudyViewModel>(), onBack = { nav.popBackStack() })
        }
        composable(
            Routes.REVIEW,
            arguments = listOf(navArgument("noteId") { type = NavType.LongType; defaultValue = -1L })
        ) { entry ->
            val id = entry.arguments?.getLong("noteId")?.takeIf { it > 0 }
            ReviewScreen(noteId = id, viewModel = viewModel<StudyViewModel>(), onBack = { nav.popBackStack() })
        }
        composable(Routes.QUIZ, arguments = listOf(navArgument("noteId") { type = NavType.LongType })) { entry ->
            val id = entry.arguments?.getLong("noteId") ?: return@composable
            QuizScreen(noteId = id, viewModel = viewModel<StudyViewModel>(), onBack = { nav.popBackStack() })
        }
        composable(
            Routes.EDITOR,
            arguments = listOf(navArgument("noteId") { type = NavType.LongType; defaultValue = -1L })
        ) { entry ->
            val id = entry.arguments?.getLong("noteId")?.takeIf { it > 0 }
            NoteEditorScreen(noteId = id, viewModel = viewModel<NoteViewModel>(), onDone = { nav.popBackStack() })
        }
    }
}
