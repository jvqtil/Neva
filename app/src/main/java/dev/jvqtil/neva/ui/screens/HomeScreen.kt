package dev.jvqtil.neva.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import dev.jvqtil.neva.data.EntryModel
import dev.jvqtil.neva.data.NevaRepository
import dev.jvqtil.neva.reminders.EntryReminder
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
    repository: NevaRepository,
    onAdd: () -> Unit,
    onOpen: (EntryModel) -> Unit,
) {
    val context = LocalContext.current

    val entries by remember(repository) {
        repository.observeEntries()
    }.collectAsState(initial = emptyList())

    val scope = rememberCoroutineScope()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing.only(
            WindowInsetsSides.Top + WindowInsetsSides.Horizontal
        ),
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAdd,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.padding(bottom = 16.dp),
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Add entry",
                )
            }
        },
    ) { padding ->
        if (entries.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Nothing here yet",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = 20.dp),
                contentPadding = PaddingValues(
                    top = 8.dp,
                    bottom = 96.dp,
                ),
            ) {
                items(
                    items = entries,
                    key = { it.id },
                ) { entry ->
                    EntryRow(
                        entry = entry,
                        modifier = Modifier.animateItem(),
                        onClick = {
                            onOpen(entry)
                        },
                        onComplete = {
                            scope.launch {
                                repository.completeEntry(entry)

                                if (entry.isCompleted) {
                                    EntryReminder.schedule(
                                        context,
                                        entry.copy(isCompleted = false),
                                    )
                                } else {
                                    EntryReminder.cancel(
                                        context,
                                        entry.id,
                                    )
                                }
                            }
                        },
                    )

                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant
                            .copy(alpha = 0.4f),
                        thickness = 0.7.dp,
                    )
                }
            }
        }
    }
}

@Composable
private fun EntryRow(
    entry: EntryModel,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onComplete: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(4.dp)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp),
        verticalAlignment = Alignment.Top,
    ) {
        if (entry.isTask) {
            Box(
                modifier = Modifier
                    .padding(top = 18.dp)
                    .size(23.dp)
                    .clip(shape)
                    .background(
                        if (entry.isCompleted) colors.primary
                        else colors.surface
                    )
                    .border(
                        width = if (entry.isCompleted) 0.dp else 1.5.dp,
                        color = colors.outline,
                        shape = shape,
                    )
                    .toggleable(
                        value = entry.isCompleted,
                        role = Role.Checkbox,
                        onValueChange = { onComplete() },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (entry.isCompleted) {
                    Icon(
                        imageVector = Icons.Outlined.Check,
                        contentDescription = "Completed",
                        tint = colors.onPrimary,
                        modifier = Modifier.size(17.dp),
                    )
                }
            }

            Spacer(Modifier.width(14.dp))
        }

        Text(
            text = entry.title,
            modifier = Modifier
                .weight(1f)
                .clickable(onClick = onClick)
                .padding(vertical = 18.dp),
            style = MaterialTheme.typography.bodyLarge,
            color = if (entry.isTask && entry.isCompleted) {
                colors.onSurfaceVariant
            } else {
                colors.onSurface
            },
            textDecoration = if (entry.isTask && entry.isCompleted) {
                TextDecoration.LineThrough
            } else {
                TextDecoration.None
            },
        )
    }
}