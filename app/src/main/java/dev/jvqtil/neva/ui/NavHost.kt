package dev.jvqtil.neva.ui

import androidx.activity.BackEventCompat
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import dev.jvqtil.neva.data.EntryModel
import dev.jvqtil.neva.data.NevaRepository
import dev.jvqtil.neva.reminders.EntryReminder
import dev.jvqtil.neva.ui.screens.EditorScreen
import dev.jvqtil.neva.ui.screens.HomeScreen
import kotlinx.coroutines.launch

private const val HOME = "home"
private const val EDITOR = "editor"

@Composable
fun NevaNavHost(repository: NevaRepository) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var editingEntry by remember {
        mutableStateOf<EntryModel?>(null)
    }

    val slideSpec = tween<IntOffset>(
        durationMillis = 280,
        easing = FastOutSlowInEasing,
    )

    val fadeSpec = tween<Float>(
        durationMillis = 280,
        easing = FastOutSlowInEasing,
    )

    NavHost(
        navController = navController,
        startDestination = HOME,

        enterTransition = {
            slideInHorizontally(
                initialOffsetX = { it },
                animationSpec = slideSpec,
            ) + fadeIn(
                initialAlpha = 0.92f,
                animationSpec = fadeSpec,
            )
        },

        exitTransition = {
            slideOutHorizontally(
                targetOffsetX = { -it },
                animationSpec = slideSpec,
            ) + fadeOut(
                targetAlpha = 0.92f,
                animationSpec = fadeSpec,
            )
        },

        popEnterTransition = {
            slideInHorizontally(
                initialOffsetX = { -it },
                animationSpec = slideSpec,
            ) + fadeIn(
                initialAlpha = 0.92f,
                animationSpec = fadeSpec,
            )
        },

        popExitTransition = {
            slideOutHorizontally(
                targetOffsetX = { it },
                animationSpec = slideSpec,
            ) + fadeOut(
                targetAlpha = 0.92f,
                animationSpec = fadeSpec,
            )
        },

        predictivePopEnterTransition = {
            slideInHorizontally(
                initialOffsetX = { -it },
                animationSpec = slideSpec,
            ) + fadeIn(
                initialAlpha = 0.92f,
                animationSpec = fadeSpec,
            )
        },

        predictivePopExitTransition = {
            slideOutHorizontally(
                targetOffsetX = { it },
                animationSpec = slideSpec,
            ) + fadeOut(
                targetAlpha = 0.92f,
                animationSpec = fadeSpec,
            )
        },
    ) {
        composable(HOME) {
            HomeScreen(
                repository = repository,
                onAdd = {
                    editingEntry = null
                    navController.navigate(EDITOR)
                },
                onOpen = { entry ->
                    editingEntry = entry
                    navController.navigate(EDITOR)
                },
            )
        }

        composable(EDITOR) {
            EditorScreen(
                entry = editingEntry,
                onBack = {
                    navController.popBackStack()
                },
                onSave = { title, isTask, notifyAt ->
                    val targetEntry = editingEntry

                    navController.popBackStack()

                    scope.launch {
                        val savedEntry = if (targetEntry == null) {
                            repository.addEntry(
                                title = title,
                                isTask = isTask,
                                notifyAt = notifyAt,
                            )
                        } else {
                            repository.updateEntry(
                                entry = targetEntry,
                                title = title,
                                isTask = isTask,
                                notifyAt = notifyAt,
                            )
                        }

                        savedEntry?.let {
                            EntryReminder.schedule(context, it)
                        }
                    }
                },
                onDelete = {
                    val targetEntry = editingEntry

                    if (targetEntry != null) {
                        navController.popBackStack()

                        scope.launch {
                            repository.deleteEntry(targetEntry.id)
                            EntryReminder.cancel(context, targetEntry.id)
                        }
                    }
                },
            )
        }
    }
}