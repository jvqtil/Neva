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
import androidx.compose.ui.unit.IntSize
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
    text: String = "",
    isTask: Boolean = true,
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val now = remember(entry?.id) { System.currentTimeMillis() }
    val initialTime = remember(entry?.id) {
        entry?.notifyAt?.takeIf { it > now } ?: (now + 5 * 60 * 1000L)
    }

    var title by rememberSaveable(entry?.id, text) {
        mutableStateOf(entry?.title ?: text)
    }
    var taskMode by rememberSaveable(entry?.id, isTask) {
        mutableStateOf(entry?.isTask ?: isTask)
    }
    var isCompleted by rememberSaveable(entry?.id) {
        mutableStateOf(entry?.isCompleted ?: false)
    }
    var notifyEnabled by rememberSaveable(entry?.id) {
        mutableStateOf(entry?.notifyAt?.let { it > now } == true)
    }
    var reminderAt by rememberSaveable(entry?.id) {
        mutableLongStateOf(initialTime)
    }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var reminderError by remember { mutableStateOf(false) }

    val reminderCalendar = remember(reminderAt) {
        Calendar.getInstance().apply { timeInMillis = reminderAt }
    }
    val selectedDate = remember(reminderAt) { toPickerDateMillis(reminderAt) }
    val hour = reminderCalendar.get(Calendar.HOUR_OF_DAY)
    val minute = reminderCalendar.get(Calendar.MINUTE)

    val settingsSpring = spring<IntSize>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow,
    )

    Scaffold(containerColor = colors.background) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(top = 8.dp, bottom = 12.dp),
        ) {
            Row(
                Modifier.fillMaxWidth().height(48.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack, modifier = Modifier.size(36.dp)) {
                    Box(
                        Modifier.size(40.dp).border(1.dp, colors.outline, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", Modifier.size(24.dp))
                    }
                }

                Spacer(Modifier.weight(1f))

                SingleChoiceSegmentedButtonRow(Modifier.height(36.dp)) {
                    SegmentedButton(
                        selected = !taskMode,
                        onClick = {
                            taskMode = false
                            notifyEnabled = false
                            reminderError = false
                        },
                        shape = SegmentedButtonDefaults.itemShape(0, 2),
                        modifier = Modifier.height(36.dp),
                    ) {
                        Text("Note", style = MaterialTheme.typography.labelMedium)
                    }

                    SegmentedButton(
                        selected = taskMode,
                        onClick = { taskMode = true },
                        shape = SegmentedButtonDefaults.itemShape(1, 2),
                        modifier = Modifier.height(36.dp),
                    ) {
                        Text("Task", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            BasicTextField(
                value = title,
                onValueChange = { title = it },
                modifier = Modifier.fillMaxWidth().weight(1f).padding(top = 24.dp),
                textStyle = MaterialTheme.typography.bodyLarge.copy(
                    color = colors.onBackground,
                    lineHeight = MaterialTheme.typography.bodyLarge.lineHeight,
                ),
                cursorBrush = SolidColor(colors.primary),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                decorationBox = { field ->
                    Box(Modifier.fillMaxSize()) {
                        if (title.isEmpty()) {
                            Text(
                                "Write something...",
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.onSurfaceVariant.copy(alpha = 0.65f),
                            )
                        }
                        field()
                    }
                },
            )

            AnimatedVisibility(
                visible = taskMode,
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
                        Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = colors.surfaceContainerLow,
                    ) {
                        Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                            Row(
                                Modifier.fillMaxWidth().height(48.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    "Notify",
                                    Modifier.weight(1f),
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
                                    HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.5f))

                                    Row(
                                        Modifier.fillMaxWidth().height(64.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        PickerField(
                                            "Date",
                                            formatDate(context, selectedDate),
                                            Modifier.weight(0.72f).clickable { showDatePicker = true }
                                                .padding(end = 12.dp),
                                        )

                                        VerticalDivider(
                                            Modifier.height(36.dp),
                                            color = colors.outlineVariant.copy(alpha = 0.5f),
                                        )

                                        PickerField(
                                            "Time",
                                            formatTime(context, hour, minute),
                                            Modifier.weight(0.28f).clickable { showTimePicker = true }
                                                .padding(start = 12.dp),
                                        )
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
                            "Choose a future date and time",
                            Modifier.padding(top = 8.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.error,
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.5f))
            Spacer(Modifier.height(12.dp))

            Row(
                Modifier.fillMaxWidth().height(48.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                if (entry != null) {
                    TextButton(onClick = onDelete) {
                        Text("Delete", color = colors.error)
                    }
                } else {
                    Spacer(Modifier.width(1.dp))
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    if (entry?.isTask == true && taskMode) {
                        Box(
                            Modifier
                                .size(23.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(if (isCompleted) colors.primary else colors.surface)
                                .border(
                                    if (isCompleted) 0.dp else 1.5.dp,
                                    colors.outline,
                                    RoundedCornerShape(4.dp),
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
                                    Icons.Outlined.Check,
                                    "Completed",
                                    tint = colors.onPrimary,
                                    modifier = Modifier.size(17.dp),
                                )
                            }
                        }
                    }

                    Button(
                        onClick = {
                            val time = reminderAt.takeIf { taskMode && notifyEnabled }
                            if (time != null && time <= System.currentTimeMillis()) {
                                reminderError = true
                            } else {
                                onSave(title.trim(), taskMode, isCompleted, time)
                            }
                        },
                        enabled = title.isNotBlank(),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 28.dp, vertical = 12.dp),
                    ) {
                        Text("Save")
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = selectedDate)

        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let {
                        reminderAt = combineDateAndTime(it, hour, minute)
                    }
                    showDatePicker = false
                    reminderError = false
                }) {
                    Text("Done")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel")
                }
            },
        ) {
            DatePicker(state = state, showModeToggle = false)
        }
    }

    if (showTimePicker) {
        val state = rememberTimePickerState(
            initialHour = hour,
            initialMinute = minute,
            is24Hour = AndroidDateFormat.is24HourFormat(context),
        )

        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("Choose time") },
            text = { TimePicker(state = state) },
            confirmButton = {
                TextButton(onClick = {
                    reminderAt = combineDateAndTime(selectedDate, state.hour, state.minute)
                    showTimePicker = false
                    reminderError = false
                }) {
                    Text("Done")
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text("Cancel")
                }
            },
        )
    }
}

@Composable
private fun PickerField(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier.fillMaxHeight(),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(3.dp))
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private fun toPickerDateMillis(timestamp: Long): Long {
    val date = Calendar.getInstance().apply { timeInMillis = timestamp }
    return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        clear()
        set(date.get(Calendar.YEAR), date.get(Calendar.MONTH), date.get(Calendar.DAY_OF_MONTH))
    }.timeInMillis
}

private fun formatDate(context: Context, utcMillis: Long): String {
    val date = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        timeInMillis = utcMillis
    }
    val local = Calendar.getInstance().apply {
        clear()
        set(date.get(Calendar.YEAR), date.get(Calendar.MONTH), date.get(Calendar.DAY_OF_MONTH), 12, 0, 0)
    }
    return AndroidDateFormat.getMediumDateFormat(context).format(local.time)
}

private fun formatTime(context: Context, hour: Int, minute: Int): String {
    val date = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, hour)
        set(Calendar.MINUTE, minute)
        set(Calendar.SECOND, 0)
    }
    return AndroidDateFormat.getTimeFormat(context).format(date.time)
}

private fun combineDateAndTime(dateUtcMillis: Long, hour: Int, minute: Int): Long {
    val date = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        timeInMillis = dateUtcMillis
    }
    return Calendar.getInstance().apply {
        set(
            date.get(Calendar.YEAR),
            date.get(Calendar.MONTH),
            date.get(Calendar.DAY_OF_MONTH),
            hour,
            minute,
            0,
        )
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
}