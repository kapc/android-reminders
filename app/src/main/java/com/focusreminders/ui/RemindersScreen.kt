package com.focusreminders.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import android.app.Activity
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material3.HorizontalDivider
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.Button
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.focusreminders.R
import com.focusreminders.alert.AlertSounds
import com.focusreminders.data.Reminder
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun RemindersScreen(viewModel: RemindersViewModel) {
    val upcomingReminders by viewModel.upcomingReminders.collectAsStateWithLifecycle()
    val doneReminders by viewModel.doneReminders.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    var showComposer by remember { mutableStateOf(false) }
    val appVersion = rememberAppVersionName()
    val feedbackAdded = stringResource(R.string.feedback_added)
    val feedbackSaved = stringResource(R.string.feedback_saved)
    val feedbackDone = stringResource(R.string.feedback_done)
    val feedbackDeleted = stringResource(R.string.feedback_deleted)
    val scheduleWarning = stringResource(R.string.schedule_warning)

    var draftTitle by rememberSaveable { mutableStateOf("") }
    var draftTrigger by rememberSaveable { mutableStateOf(RemindersViewModel.defaultTrigger()) }
    var draftAlertSoundUri by rememberSaveable { mutableStateOf<String?>(null) }
    var editingReminder by remember { mutableStateOf<Reminder?>(null) }
    var selectedDayStartMillis by rememberSaveable { mutableStateOf<Long?>(null) }

    val zone = remember { ZoneId.systemDefault() }
    val today = remember { LocalDate.now(zone) }
    val upcomingDayGroups = remember(upcomingReminders, zone) {
        groupUpcomingByDay(upcomingReminders, zone)
    }
    val selectedDayReminders = remember(upcomingReminders, selectedDayStartMillis, zone) {
        selectedDayStartMillis?.let { dayStart ->
            remindersOnDay(upcomingReminders, dayStart, zone)
        }.orEmpty()
    }
    val selectedDayTitle = remember(selectedDayStartMillis, upcomingDayGroups, today, zone) {
        selectedDayStartMillis?.let { dayStart ->
            upcomingDayGroups.find { it.dayStartEpochMillis == dayStart }
                ?.dayLabel(today, zone)
                ?: Instant.ofEpochMilli(dayStart).atZone(zone).toLocalDate()
                    .atStartOfDay(zone)
                    .format(DateTimeFormatter.ofPattern("EEE, MMM d"))
        }
    }

    LaunchedEffect(upcomingReminders, selectedDayStartMillis) {
        val dayStart = selectedDayStartMillis ?: return@LaunchedEffect
        if (remindersOnDay(upcomingReminders, dayStart, zone).isEmpty()) {
            selectedDayStartMillis = null
        }
    }

    val isEditing = editingReminder != null
    val activeTrigger = if (isEditing) editingReminder!!.triggerAtMillis else draftTrigger
    val activeAlertSound = if (isEditing) editingReminder!!.alertSoundUri else draftAlertSoundUri

    LaunchedEffect(Unit) {
        showComposer = false
        editingReminder = null
        if (draftTrigger <= System.currentTimeMillis()) {
            draftTrigger = RemindersViewModel.defaultTrigger()
        }
        focusManager.clearFocus()
    }

    val composerVisible = showComposer || isEditing

    fun dismissComposer() {
        editingReminder = null
        showComposer = false
        draftTitle = ""
        draftAlertSoundUri = null
        draftTrigger = RemindersViewModel.defaultTrigger()
        focusManager.clearFocus()
    }

    fun showError(message: String) {
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        scope.launch {
            snackbarHostState.showSnackbar(
                message = message,
                duration = SnackbarDuration.Long,
            )
        }
    }

    fun showBrief(message: String) {
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        scope.launch {
            snackbarHostState.showSnackbar(
                message = message,
                duration = SnackbarDuration.Short,
            )
        }
    }

    fun showScheduleWarning() {
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        scope.launch {
            snackbarHostState.showSnackbar(
                message = scheduleWarning,
                duration = SnackbarDuration.Long,
            )
        }
    }

    fun save() {
        val title = if (isEditing) editingReminder!!.title.trim() else draftTitle.trim()
        if (title.isEmpty()) {
            showError("Type what you want to remember")
            return
        }
        if (activeTrigger <= System.currentTimeMillis()) {
            showError("Pick a time in the future")
            return
        }
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        if (isEditing) {
            viewModel.saveChanges(
                editingReminder!!.copy(
                    title = title,
                    triggerAtMillis = activeTrigger,
                    alertSoundUri = activeAlertSound,
                ),
                onScheduleWarning = { showScheduleWarning() },
            )
            dismissComposer()
            showBrief(feedbackSaved)
        } else {
            viewModel.addReminder(
                title = title,
                triggerAtMillis = activeTrigger,
                alertSoundUri = activeAlertSound,
                onSuccess = {
                    draftTitle = ""
                    draftTrigger = RemindersViewModel.defaultTrigger()
                    draftAlertSoundUri = null
                    showComposer = false
                    focusManager.clearFocus()
                    showBrief(feedbackAdded)
                },
                onScheduleWarning = { showScheduleWarning() },
                onError = { showError(it) },
            )
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                navigationIcon = {
                    if (selectedDayStartMillis != null) {
                        IconButton(onClick = { selectedDayStartMillis = null }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.back_to_upcoming),
                            )
                        }
                    }
                },
                title = {
                    Text(
                        text = selectedDayTitle ?: stringResource(R.string.home_title),
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                actions = {
                    Text(
                        text = "v$appVersion",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
                        modifier = Modifier.padding(end = 16.dp),
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
        floatingActionButton = {
            androidx.compose.animation.AnimatedVisibility(visible = !composerVisible) {
                ExtendedFloatingActionButton(
                    onClick = { showComposer = true },
                    icon = {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = null,
                        )
                    },
                    text = { Text(stringResource(R.string.new_reminder)) },
                )
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (upcomingReminders.isNotEmpty() && selectedDayStartMillis == null) {
                item(key = "upcoming_header") {
                    SectionHeader(title = stringResource(R.string.section_upcoming))
                }
            }

            if (upcomingReminders.isEmpty() && !composerVisible) {
                item(key = "empty") {
                    Text(
                        text = stringResource(R.string.empty_state),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f),
                        modifier = Modifier.padding(top = 4.dp, bottom = 4.dp),
                    )
                }
            }

            if (selectedDayStartMillis == null) {
                items(upcomingDayGroups, key = { "day-${it.dayStartEpochMillis}" }) { group ->
                    UpcomingDayRow(
                        dayLabel = group.dayLabel(today, zone),
                        reminderCount = group.reminders.size,
                        onOpen = { selectedDayStartMillis = group.dayStartEpochMillis },
                        modifier = Modifier.animateItem(
                            fadeInSpec = spring(stiffness = Spring.StiffnessMediumLow),
                            fadeOutSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        ),
                    )
                }
            } else if (selectedDayReminders.isNotEmpty()) {
                item(key = "day_detail_subtitle") {
                    Text(
                        text = stringResource(
                            R.string.upcoming_day_detail_subtitle,
                            selectedDayReminders.size,
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f),
                        modifier = Modifier.padding(bottom = 4.dp),
                    )
                }
                items(selectedDayReminders, key = { "upcoming-${it.id}" }) { reminder ->
                    AnimatedVisibility(
                        visible = editingReminder?.id != reminder.id,
                        enter = fadeIn() + slideInVertically { it / 3 },
                        exit = fadeOut(),
                    ) {
                        ReminderCompactRow(
                            reminder = reminder,
                            onEdit = {
                                editingReminder = reminder
                                showComposer = true
                            },
                            onDone = {
                                viewModel.markDone(reminder)
                                showBrief(feedbackDone)
                            },
                            onDelete = {
                                viewModel.delete(reminder)
                                showBrief(feedbackDeleted)
                            },
                            modifier = Modifier.animateItem(
                                fadeInSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                fadeOutSpec = spring(stiffness = Spring.StiffnessMediumLow),
                            ),
                        )
                    }
                }
            }

            if (doneReminders.isNotEmpty()) {
                item(key = "done_divider") {
                    Spacer(modifier = Modifier.height(8.dp))
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 8.dp),
                        color = MaterialTheme.colorScheme.outlineVariant,
                    )
                }
                item(key = "done_header") {
                    SectionHeader(title = stringResource(R.string.section_done))
                }
            }

            items(doneReminders, key = { "done-${it.id}" }) { reminder ->
                DoneReminderCard(
                    reminder = reminder,
                    onDelete = {
                        viewModel.delete(reminder)
                        showBrief(feedbackDeleted)
                    },
                    modifier = Modifier.animateItem(
                        fadeInSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        fadeOutSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    ),
                )
            }

            if (composerVisible) {
                item(key = "composer") {
                    ReminderComposer(
                        title = if (isEditing) editingReminder!!.title else draftTitle,
                        onTitleChange = {
                            if (isEditing) {
                                editingReminder = editingReminder!!.copy(title = it)
                            } else {
                                draftTitle = it
                            }
                        },
                        triggerAtMillis = activeTrigger,
                        onTriggerChange = { millis ->
                            if (isEditing) {
                                editingReminder = editingReminder!!.copy(triggerAtMillis = millis)
                            } else {
                                draftTrigger = millis
                            }
                        },
                        alertSoundUri = activeAlertSound,
                        onAlertSoundChange = { uri ->
                            if (isEditing) {
                                editingReminder = editingReminder!!.copy(alertSoundUri = uri)
                            } else {
                                draftAlertSoundUri = uri
                            }
                        },
                        isEditing = isEditing,
                        onSave = { save() },
                        onCancelEdit = { dismissComposer() },
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 4.dp, bottom = 4.dp),
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReminderComposer(
    title: String,
    onTitleChange: (String) -> Unit,
    triggerAtMillis: Long,
    onTriggerChange: (Long) -> Unit,
    alertSoundUri: String?,
    onAlertSoundChange: (String?) -> Unit,
    isEditing: Boolean,
    onSave: () -> Unit,
    onCancelEdit: () -> Unit,
) {
    val context = LocalContext.current
    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    var showTimePicker by rememberSaveable { mutableStateOf(false) }
    val alertLabel = AlertSounds.displayLabel(context, alertSoundUri)
    val ringtoneLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode != Activity.RESULT_OK) return@rememberLauncherForActivityResult
        val data = result.data ?: return@rememberLauncherForActivityResult
        val picked = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            data.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
        } else {
            @Suppress("DEPRECATION")
            data.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
        }
        onAlertSoundChange(picked?.toString())
    }

    fun openRingtonePicker() {
        val existing = alertSoundUri?.let(Uri::parse) ?: AlertSounds.defaultAlarmUri()
        val pickerIntent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
            putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM)
            putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
            putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
            putExtra(RingtoneManager.EXTRA_RINGTONE_DEFAULT_URI, AlertSounds.defaultAlarmUri())
            putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, existing)
        }
        ringtoneLauncher.launch(pickerIntent)
    }

    val voicePrompt = stringResource(R.string.voice_input_reminder)
    val voiceLabel = stringResource(R.string.voice_input)
    val startVoiceInput = rememberVoiceInputHandler(voicePrompt) { spoken ->
        onTitleChange(VoiceInput.merge(title, spoken, multiline = false))
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)),
        shadowElevation = 3.dp,
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                text = if (isEditing) {
                    stringResource(R.string.edit_reminder)
                } else {
                    stringResource(R.string.new_reminder_hint)
                },
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = title,
                onValueChange = onTitleChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp),
                placeholder = {
                    Text(
                        text = stringResource(R.string.composer_placeholder),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                },
                textStyle = MaterialTheme.typography.bodyLarge,
                singleLine = false,
                minLines = 1,
                maxLines = 4,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { onSave() }),
                trailingIcon = {
                    VoiceInputMicButton(
                        onClick = startVoiceInput,
                        contentDescription = voiceLabel,
                    )
                },
                shape = RoundedCornerShape(16.dp),
            )

            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = formatTrigger(triggerAtMillis),
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.alert_sound_label, alertLabel),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
            )
            if (!alertSoundUri.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                FilterChip(
                    selected = false,
                    onClick = { onAlertSoundChange(null) },
                    label = { Text(stringResource(R.string.use_auto_alert)) },
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedButton(
                    onClick = { showDatePicker = true },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp),
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Text(
                        text = stringResource(R.string.pick_date_time),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
                OutlinedButton(
                    onClick = { openRingtonePicker() },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp),
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Text(
                        text = stringResource(R.string.pick_alert),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                TextButton(
                    onClick = onCancelEdit,
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp),
                ) {
                    Text(stringResource(R.string.cancel))
                }
                Button(
                    onClick = onSave,
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp),
                ) {
                    Icon(
                        imageVector = if (isEditing) Icons.Default.Check else Icons.Outlined.Add,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(if (isEditing) R.string.save else R.string.add_reminder),
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
            }
        }
    }

    if (showDatePicker) {
        val zone = ZoneId.systemDefault()
        val initialDate = Instant.ofEpochMilli(triggerAtMillis).atZone(zone).toLocalDate()
        val dateState = rememberDatePickerState(
            initialSelectedDateMillis = TriggerDateTime.datePickerUtcMillis(initialDate),
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val picked = dateState.selectedDateMillis
                        if (picked != null) {
                            val merged = TriggerDateTime.ensureFuture(
                                TriggerDateTime.applyPickedDate(triggerAtMillis, picked, zone),
                                zone,
                            )
                            onTriggerChange(merged)
                            showDatePicker = false
                            showTimePicker = true
                        }
                    },
                ) {
                    Text(stringResource(R.string.next))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        ) {
            DatePicker(state = dateState)
        }
    }

    if (showTimePicker) {
        val zone = ZoneId.systemDefault()
        val initial = Instant.ofEpochMilli(triggerAtMillis).atZone(zone)
        val timeState = rememberTimePickerState(
            initialHour = initial.hour,
            initialMinute = initial.minute,
            is24Hour = false,
        )
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showTimePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        onTriggerChange(
                            TriggerDateTime.applyPickedTime(
                                triggerAtMillis,
                                timeState.hour,
                                timeState.minute,
                                zone,
                            ),
                        )
                        showTimePicker = false
                    },
                ) {
                    Text(stringResource(R.string.save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
            text = {
                TimePicker(state = timeState)
            },
        )
    }
}

@Composable
private fun DoneReminderCard(
    reminder: Reminder,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val completedAt = reminder.completedAtMillis ?: reminder.triggerAtMillis
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        tonalElevation = 0.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = reminder.title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.completed_label) +
                        " · ${formatTrigger(completedAt)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
                )
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(48.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = stringResource(R.string.delete),
                    tint = MaterialTheme.colorScheme.error.copy(alpha = 0.8f),
                )
            }
        }
    }
}

@Composable
private fun UpcomingDayRow(
    dayLabel: String,
    reminderCount: Int,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        onClick = onOpen,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 1.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .padding(start = 16.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = dayLabel,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(R.string.upcoming_day_count, reminderCount),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            IconButton(onClick = onOpen) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = stringResource(R.string.upcoming_open_day),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ReminderCompactRow(
    reminder: Reminder,
    onEdit: () -> Unit,
    onDone: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 1.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = reminder.title,
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = formatTimeOnly(reminder.triggerAtMillis),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                    maxLines = 1,
                )
            }
            IconButton(onClick = onDone, modifier = Modifier.size(44.dp)) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = stringResource(R.string.mark_done),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp),
                )
            }
            IconButton(onClick = onEdit, modifier = Modifier.size(44.dp)) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = stringResource(R.string.edit),
                    modifier = Modifier.size(22.dp),
                )
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(44.dp)) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = stringResource(R.string.delete),
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

private val TriggerFormat: DateTimeFormatter =
    DateTimeFormatter.ofPattern("EEE, MMM d · h:mm a")

private val TimeOnlyFormat: DateTimeFormatter =
    DateTimeFormatter.ofPattern("h:mm a")

private fun formatTrigger(millis: Long): String =
    Instant.ofEpochMilli(millis)
        .atZone(ZoneId.systemDefault())
        .format(TriggerFormat)

private fun formatTimeOnly(millis: Long): String =
    Instant.ofEpochMilli(millis)
        .atZone(ZoneId.systemDefault())
        .format(TimeOnlyFormat)