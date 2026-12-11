package dev.jvqtil.neva.ui

import android.net.Uri
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.navigation.navDeepLink
import androidx.navigation.navigation
import dev.jvqtil.neva.data.EntryModel
import dev.jvqtil.neva.data.NevaRepository
import dev.jvqtil.neva.reminders.EntryReminder
import dev.jvqtil.neva.ui.screens.EditorScreen
import dev.jvqtil.neva.ui.screens.HomeScreen
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private const val APP_GRAPH = "app"
private const val HOME = "home"
private const val NEW_ENTRY = "new-entry"
private const val EDIT_ENTRY = "entry/{entryId}"
private const val ENTRY_DEEP_LINK = "neva://entry/{entryId}"

private fun editEntryRoute(id: String): String {
    return "entry/${Uri.encode(id)}"
}

@Composable
fun NevaNavHost(repository: NevaRepository) {
    val navController = rememberNavController()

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
        startDestination = APP_GRAPH,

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
        navigation(
            startDestination = HOME,
            route = APP_GRAPH,
        ) {
            composable(HOME) {
                HomeScreen(
                    repository = repository,
                    onAdd = {
                        navController.navigate(NEW_ENTRY)
                    },
                    onOpen = { entry ->
                        navController.navigate(
                            editEntryRoute(entry.id)
                        )
                    },
                )
            }

            composable(NEW_ENTRY) {
                EntryEditorDestination(
                    entry = null,
                    repository = repository,
                    onBack = {
                        navController.popBackStack()
                    },
                )
            }

            composable(
                route = EDIT_ENTRY,
                arguments = listOf(
                    navArgument("entryId") {
                        type = NavType.StringType
                    },
                ),
                deepLinks = listOf(
                    navDeepLink {
                        uriPattern = ENTRY_DEEP_LINK
                    },
                ),
            ) { backStackEntry ->

                val entryId = backStackEntry.arguments
                    ?.getString("entryId")

                if (entryId == null) {
                    LaunchedEffect(backStackEntry) {
                        navController.popBackStack()
                    }
                } else {
                    var entry by remember(entryId) {
                        mutableStateOf<EntryModel?>(null)
                    }

                    var isLoading by remember(entryId) {
                        mutableStateOf(true)
                    }

                    LaunchedEffect(entryId) {
                        entry = repository.observeEntries()
                            .first()
                            .firstOrNull { it.id == entryId }

                        isLoading = false
                    }

                    if (isLoading) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    MaterialTheme.colorScheme.background
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator()
                        }
                    } else {
                        val loadedEntry = entry

                        if (loadedEntry != null) {
                            EntryEditorDestination(
                                entry = loadedEntry,
                                repository = repository,
                                onBack = {
                                    navController.popBackStack()
                                },
                            )
                        } else {
                            LaunchedEffect(entryId) {
                                navController.popBackStack()
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EntryEditorDestination(
    entry: EntryModel?,
    repository: NevaRepository,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    EditorScreen(
        entry = entry,
        onBack = onBack,
        onSave = { title, isTask, isCompleted, notifyAt ->
            scope.launch {
                val savedEntry = if (entry == null) {
                    repository.addEntry(
                        title = title,
                        isTask = isTask,
                        notifyAt = notifyAt,
                    )
                } else {
                    repository.updateEntry(
                        entry = entry,
                        title = title,
                        isTask = isTask,
                        isCompleted = isCompleted,
                        notifyAt = notifyAt,
                    )
                }

                savedEntry?.let {
                    EntryReminder.schedule(context, it)
                    onBack()
                }
            }
        },
        onDelete = {
            entry?.let { targetEntry ->
                scope.launch {
                    repository.deleteEntry(targetEntry.id)
                    EntryReminder.cancel(context, targetEntry.id)
                    onBack()
                }
            }
        },
    )
}