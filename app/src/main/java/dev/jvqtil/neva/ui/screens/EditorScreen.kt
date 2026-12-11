package dev.jvqtil.neva.ui.screens

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.jvqtil.neva.data.EntryModel
import java.util.Calendar
import java.util.TimeZone
import android.text.format.DateFormat as AndroidDateFormat

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorScreen(
    entry: EntryModel?,
    onBack: () -> Unit,
    onSave: (String, Boolean, Boolean, Long?) -> Unit,
    onDelete: () -> Unit,
) {
    val context = LocalContext.current

    val now = remember(entry?.id) {
        System.currentTimeMillis()
    }

    val initialTime = remember(entry?.id) {
        entry?.notifyAt?.takeIf { it > now }
            ?: (now + 5 * 60 * 1000L)
    }

    val initialDate = remember(entry?.id) {
        toPickerDateMillis(initialTime)
    }

    var title by rememberSaveable(entry?.id) {
        mutableStateOf(entry?.title.orEmpty())
    }

    var isTask by rememberSaveable(entry?.id) {
        mutableStateOf(entry?.isTask ?: true)
    }

    var isCompleted by rememberSaveable(entry?.id) {
        mutableStateOf(entry?.isCompleted ?: false)
    }

    var notifyEnabled by rememberSaveable(entry?.id) {
        mutableStateOf(
            entry?.notifyAt?.let { it > now } == true
        )
    }

    var selectedDate by rememberSaveable(entry?.id) {
        mutableLongStateOf(initialDate)
    }

    var selectedHour by rememberSaveable(entry?.id) {
        mutableIntStateOf(
            Calendar.getInstance().apply {
                timeInMillis = initialTime
            }.get(Calendar.HOUR_OF_DAY)
        )
    }

    var selectedMinute by rememberSaveable(entry?.id) {
        mutableIntStateOf(
            Calendar.getInstance().apply {
                timeInMillis = initialTime
            }.get(Calendar.MINUTE)
        )
    }

    var showDatePicker by remember {
        mutableStateOf(false)
    }

    var showTimePicker by remember {
        mutableStateOf(false)
    }

    var reminderError by remember {
        mutableStateOf(false)
    }

    val colors = MaterialTheme.colorScheme

    val settingsSpring = spring<androidx.compose.ui.unit.IntSize>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow,
    )

    Scaffold(
        containerColor = colors.background,
    ) { padding ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(top = 8.dp, bottom = 12.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.size(36.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .border(
                                width = 1.dp,
                                color = MaterialTheme.colorScheme.outline,
                                shape = CircleShape,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }

                Spacer(Modifier.weight(1f))

                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier.height(36.dp),
                ) {
                    SegmentedButton(
                        selected = !isTask,
                        onClick = {
                            isTask = false
                            notifyEnabled = false
                            reminderError = false
                        },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = 0,
                            count = 2,
                        ),
                        modifier = Modifier.height(36.dp),
                    ) {
                        Text(
                            "Note",
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }

                    SegmentedButton(
                        selected = isTask,
                        onClick = {
                            isTask = true
                        },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = 1,
                            count = 2,
                        ),
                        modifier = Modifier.height(36.dp),
                    ) {
                        Text(
                            "Task",
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                }
            }

            BasicTextField(
                value = title,
                onValueChange = { title = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(top = 24.dp),
                textStyle = MaterialTheme.typography.bodyLarge.copy(
                    color = colors.onBackground,
                    lineHeight = MaterialTheme.typography.bodyLarge.lineHeight,
                ),
                cursorBrush = SolidColor(colors.primary),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                ),
                decorationBox = { innerTextField ->
                    Box(Modifier.fillMaxSize()) {
                        if (title.isEmpty()) {
                            Text(
                                text = "Write something...",
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.onSurfaceVariant.copy(
                                    alpha = 0.65f
                                ),
                            )
                        }

                        innerTextField()
                    }
                },
            )

            AnimatedVisibility(
                visible = isTask,
                enter = fadeIn(tween(220)) + expandVertically(
                    expandFrom = Alignment.Top,
                    animationSpec = settingsSpring,
                ),
                exit = fadeOut(tween(180)) + shrinkVertically(
                    shrinkTowards = Alignment.Top,
                    animationSpec = settingsSpring,
                ),
            ) {
                Column {
                    Spacer(Modifier.height(20.dp))

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = colors.surfaceContainerLow,
                    ) {
                        Column(
                            modifier = Modifier.padding(
                                horizontal = 16.dp,
                                vertical = 8.dp,
                            ),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Notify",
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = colors.onSurface,
                                )

                                Switch(
                                    checked = notifyEnabled,
                                    onCheckedChange = {
                                        notifyEnabled = it
                                        reminderError = false
                                    },
                                )
                            }

                            AnimatedVisibility(
                                visible = notifyEnabled,
                                enter = fadeIn(tween(200)) + expandVertically(
                                    expandFrom = Alignment.Top,
                                    animationSpec = settingsSpring,
                                ),
                                exit = fadeOut(tween(160)) + shrinkVertically(
                                    shrinkTowards = Alignment.Top,
                                    animationSpec = settingsSpring,
                                ),
                            ) {
                                Column {
                                    HorizontalDivider(
                                        color = colors.outlineVariant.copy(
                                            alpha = 0.5f
                                        ),
                                    )

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(64.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .weight(0.72f)
                                                .fillMaxHeight()
                                                .clickable {
                                                    showDatePicker = true
                                                }
                                                .padding(end = 12.dp),
                                            verticalArrangement = Arrangement.Center,
                                        ) {
                                            Text(
                                                text = "Date",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.onSurfaceVariant,
                                            )

                                            Spacer(Modifier.height(3.dp))

                                            Text(
                                                text = formatDate(
                                                    context,
                                                    selectedDate,
                                                ),
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = colors.primary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }

                                        VerticalDivider(
                                            modifier = Modifier.height(36.dp),
                                            color = colors.outlineVariant.copy(
                                                alpha = 0.5f
                                            ),
                                        )

                                        Column(
                                            modifier = Modifier
                                                .weight(0.28f)
                                                .fillMaxHeight()
                                                .clickable {
                                                    showTimePicker = true
                                                }
                                                .padding(start = 12.dp),
                                            verticalArrangement = Arrangement.Center,
                                        ) {
                                            Text(
                                                text = "Time",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.onSurfaceVariant,
                                            )

                                            Spacer(Modifier.height(3.dp))

                                            Text(
                                                text = formatTime(
                                                    context,
                                                    selectedHour,
                                                    selectedMinute,
                                                ),
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = colors.primary,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = reminderError,
                        enter = fadeIn(tween(160)) + expandVertically(),
                        exit = fadeOut(tween(120)) + shrinkVertically(),
                    ) {
                        Text(
                            text = "Choose a future date and time",
                            modifier = Modifier.padding(top = 8.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.error,
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            HorizontalDivider(
                color = colors.outlineVariant.copy(alpha = 0.5f),
            )

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                if (entry != null) {
                    TextButton(onClick = onDelete) {
                        Text(
                            text = "Delete",
                            color = colors.error,
                        )
                    }
                } else {
                    Spacer(Modifier.width(1.dp))
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    if (entry != null && entry.isTask && isTask) {
                        Box(
                            modifier = Modifier
                                .size(23.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(
                                    if (isCompleted) colors.primary
                                    else colors.surface
                                )
                                .border(
                                    width = if (isCompleted) 0.dp else 1.5.dp,
                                    color = colors.outline,
                                    shape = RoundedCornerShape(4.dp),
                                )
                                .toggleable(
                                    value = isCompleted,
                                    role = Role.Checkbox,
                                    onValueChange = { isCompleted = it },
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (isCompleted) {
                                Icon(
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = "Completed",
                                    tint = colors.onPrimary,
                                    modifier = Modifier.size(17.dp),
                                )
                            }
                        }
                    }

                    Button(
                        onClick = {
                            val reminderTime = if (isTask && notifyEnabled) {
                                combineDateAndTime(
                                    selectedDate,
                                    selectedHour,
                                    selectedMinute,
                                )
                            } else {
                                null
                            }

                            if (
                                reminderTime != null &&
                                reminderTime <= System.currentTimeMillis()
                            ) {
                                reminderError = true
                            } else {
                                onSave(
                                    title.trim(),
                                    isTask,
                                    isCompleted,
                                    reminderTime,
                                )
                            }
                        },
                        enabled = title.isNotBlank(),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(
                            horizontal = 28.dp,
                            vertical = 12.dp,
                        ),
                    ) {
                        Text("Save")
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        val dateState = rememberDatePickerState(
            initialSelectedDateMillis = selectedDate,
        )

        DatePickerDialog(
            onDismissRequest = {
                showDatePicker = false
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        dateState.selectedDateMillis?.let {
                            selectedDate = it
                        }

                        showDatePicker = false
                        reminderError = false
                    },
                ) {
                    Text("Done")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showDatePicker = false
                    },
                ) {
                    Text("Cancel")
                }
            },
        ) {
            DatePicker(
                state = dateState,
                showModeToggle = false,
            )
        }
    }

    if (showTimePicker) {
        val timeState = rememberTimePickerState(
            initialHour = selectedHour,
            initialMinute = selectedMinute,
            is24Hour = AndroidDateFormat.is24HourFormat(context),
        )

        AlertDialog(
            onDismissRequest = {
                showTimePicker = false
            },
            title = {
                Text("Choose time")
            },
            text = {
                TimePicker(state = timeState)
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        selectedHour = timeState.hour
                        selectedMinute = timeState.minute
                        showTimePicker = false
                        reminderError = false
                    },
                ) {
                    Text("Done")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showTimePicker = false
                    },
                ) {
                    Text("Cancel")
                }
            },
        )
    }
}

private fun toPickerDateMillis(timestamp: Long): Long {
    val local = Calendar.getInstance().apply {
        timeInMillis = timestamp
    }

    return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        clear()
        set(
            local.get(Calendar.YEAR),
            local.get(Calendar.MONTH),
            local.get(Calendar.DAY_OF_MONTH),
        )
    }.timeInMillis
}

private fun formatDate(
    context: Context,
    utcMillis: Long,
): String {
    val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        timeInMillis = utcMillis
    }

    val local = Calendar.getInstance().apply {
        clear()
        set(
            utc.get(Calendar.YEAR),
            utc.get(Calendar.MONTH),
            utc.get(Calendar.DAY_OF_MONTH),
            12,
            0,
            0,
        )
    }

    return AndroidDateFormat
        .getMediumDateFormat(context)
        .format(local.time)
}

private fun formatTime(
    context: Context,
    hour: Int,
    minute: Int,
): String {
    val calendar = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, hour)
        set(Calendar.MINUTE, minute)
        set(Calendar.SECOND, 0)
    }

    return AndroidDateFormat
        .getTimeFormat(context)
        .format(calendar.time)
}

private fun combineDateAndTime(
    dateUtcMillis: Long,
    hour: Int,
    minute: Int,
): Long {
    val date = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        timeInMillis = dateUtcMillis
    }

    return Calendar.getInstance().apply {
        set(Calendar.YEAR, date.get(Calendar.YEAR))
        set(Calendar.MONTH, date.get(Calendar.MONTH))
        set(Calendar.DAY_OF_MONTH, date.get(Calendar.DAY_OF_MONTH))
        set(Calendar.HOUR_OF_DAY, hour)
        set(Calendar.MINUTE, minute)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
}