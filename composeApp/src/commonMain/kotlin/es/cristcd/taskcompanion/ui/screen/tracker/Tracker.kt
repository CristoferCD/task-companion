package es.cristcd.taskcompanion.ui.screen.tracker

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.onPointerEvent
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import es.cristcd.taskcompanion.redmine.model.TimeEntry
import es.cristcd.taskcompanion.redmine.model.TimeEntryActivity
import es.cristcd.taskcompanion.tracker.dto.CategoryDto
import es.cristcd.taskcompanion.tracker.dto.TaskDto
import es.cristcd.taskcompanion.tracker.dto.TimeLogDto
import es.cristcd.taskcompanion.tracker.form.TaskForm
import es.cristcd.taskcompanion.ui.Screen
import es.cristcd.taskcompanion.ui.common.SnackbarController
import es.cristcd.taskcompanion.ui.icons.schedule
import es.cristcd.taskcompanion.util.toStringAtLeastMinutes
import kotlinx.datetime.*
import kotlinx.datetime.format.char
import org.jetbrains.compose.resources.painterResource
import task_companion.composeapp.generated.resources.*
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.DurationUnit

@Composable
fun Tracker(
    day: LocalDate,
    navController: NavHostController,
    viewmodel: TrackerViewmodel = viewModel { TrackerViewmodel() },
) {
    LaunchedEffect(day) {
        viewmodel.load(day)
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.align(Alignment.CenterHorizontally)) {
            IconButton(onClick = viewmodel::previousDay) {
                Icon(painterResource(Res.drawable.arrow_left_24px), contentDescription = null)
            }
            val currentDay = viewmodel.currentDay.collectAsState()
            Text(currentDay.value.toString())
            IconButton(onClick = viewmodel::nextDay) {
                Icon(painterResource(Res.drawable.arrow_right_24px), contentDescription = null)
            }
        }

        val latestTasks = viewmodel.latestTasks.collectAsState()
        val tasks = viewmodel.tasks.collectAsState()
        val timeEntries = viewmodel.timeEntries.collectAsState()
        val timeLogInfo = viewmodel.timeLogInfo.collectAsState()

        var showTimeLogForm by remember { mutableStateOf(false) }

        if (showTimeLogForm) {
            val timeEntryActivities = viewmodel.timeEntryActivities.collectAsState()
            TimeLogForm(tasks.value, timeEntries.value, timeEntryActivities.value, onSubmit = { viewmodel.submitTimeEntries(it); showTimeLogForm = false }, onCancel = { showTimeLogForm = false})
        } else {

            if (tasks.value.isEmpty() && latestTasks.value.isNotEmpty()) {
                LatestTaskSelection(
                    latestTasks.value,
                    onSelection = { task -> viewmodel.resume(task) },
                    modifier = Modifier.weight(1f)
                )
            } else {
                TimeTracker(timeLogInfo.value, onShowRedmineTimeForm = { showTimeLogForm = true })
                Spacer(modifier = Modifier.height(12.dp))
                LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    items(tasks.value) { task ->
                        TaskEntry(
                            task,
                            { navController.navigate(Screen.Issue(it)) },
                            viewmodel::resume,
                            viewmodel::stop,
                            viewmodel::delete
                        )
                    }
                }
            }
            NewTaskForm(viewmodel.categories.collectAsState().value, onSubmit = { viewmodel.start(it) })
        }
    }
}

@Composable
fun LatestTaskSelection(latestTasks: List<TaskDto>, onSelection: (TaskDto) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text(text = "Continue where you left off", style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(20.dp))
        latestTasks.forEach { task ->
            Row(
                modifier = Modifier.height(IntrinsicSize.Max).fillMaxWidth()
                    .clip(MaterialTheme.shapes.small).background(MaterialTheme.colorScheme.surface)
                    .clickable(enabled = true, onClick = { onSelection(task) }),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(modifier = Modifier.fillMaxHeight().width(6.dp).clip(MaterialTheme.shapes.extraLarge).background(Color(task.color)))
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = task.code,
                        style = MaterialTheme.typography.labelMediumEmphasized
                    )
                    Text(
                        text = task.description,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
fun TaskEntry(task: TaskDto,
              onClick: (redmineId: Long) -> Unit,
              onResumeTask: (TaskDto) -> Unit,
              onStopTask: (TaskDto) -> Unit,
              onDelete: (TaskDto) -> Unit) {
    Row(
        modifier = Modifier.height(IntrinsicSize.Max).fillMaxWidth()
            .clip(MaterialTheme.shapes.small).background(MaterialTheme.colorScheme.surface)
            .let {
                if (task.redmineId != null) {
                    it.clickable(enabled = true, onClick = { onClick(task.redmineId) })
                } else {
                    it
                }
            },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.fillMaxHeight().width(6.dp).clip(MaterialTheme.shapes.extraLarge).background(Color(task.color)))
        Column(Modifier.weight(1f).padding(vertical = 0.dp, horizontal = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (task.redmineId != null) {
                    Icon(painterResource(Res.drawable.redmine), contentDescription = null, modifier = Modifier.size(12.dp))
                }
                Text(
                    modifier = Modifier.padding(0.dp),
                    fontSize = .7.em,
                    fontWeight = FontWeight.Light,
                    color = MaterialTheme.colorScheme.onBackground,
                    text = task.code,
                )
            }
            Text(modifier = Modifier.padding(bottom = 4.dp, top = 0.dp), fontSize = .9.em, color = MaterialTheme.colorScheme.onBackground, text = task.description)
        }
        BadgeDuration(task, modifier = Modifier.padding(end = 8.dp))

        ListItemActions(task, onResumeTask, onStopTask, onDelete)
    }
    Spacer(Modifier.height(4.dp))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewTaskForm(categories: List<CategoryDto>, onSubmit: (TaskForm) -> Unit) {
    val state = rememberTaskFormState()

    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.height(IntrinsicSize.Min)) {
        var expanded by remember { mutableStateOf(false) }
        ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }, modifier = Modifier.widthIn(max = 150.dp)) {
            OutlinedTextField(
                label = { Text("Category") },
                value = state.category.value?.name ?: "",
                onValueChange = {},
                readOnly = true,
                singleLine = true,
                trailingIcon = {
                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
                },
                colors = ExposedDropdownMenuDefaults.textFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
            )

            ExposedDropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                categories.forEach { category ->
                    DropdownMenuItem(
                        text = { Text(category.name) },
                        onClick = { state.updateCategory(category); expanded = false },
                    )
                }
            }
        }

        OutlinedTextField(label = { Text("Code") }, value = state.code.value, onValueChange = { state.updateCode(it) }, singleLine = true, modifier = Modifier.widthIn(max = 100.dp))
        OutlinedTextField(label = { Text("Description") }, value = state.description.value, onValueChange = { state.updateDescription(it) }, singleLine = true, modifier = Modifier.weight(1f))

        FilledIconButton(
            onClick = { state.getValidatedTaskForm()?.let { onSubmit(it); state.clear() } },
            shape = MaterialTheme.shapes.extraSmall,
            modifier = Modifier.height(60.dp).width(54.dp).padding(top = 6.dp)
        ) {
            Icon(painterResource(Res.drawable.add_24px), contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary)
        }
    }
}

class TaskFormState {
    val category = mutableStateOf<CategoryDto?>(null)
    val code = mutableStateOf("")
    val description = mutableStateOf("")

    fun updateCategory(newCategory: CategoryDto) {
        category.value = newCategory
    }

    fun updateCode(newCode: String) {
        code.value = newCode
    }

    fun updateDescription(newDescription: String) {
        description.value = newDescription
    }

    fun getValidatedTaskForm(): TaskForm? {
        try {
            checkNotNull(category.value)
            check(code.value.isNotBlank())
            check(description.value.isNotBlank())
        } catch (e: IllegalStateException) {
            SnackbarController.showMessage(e.message ?: "Invalid form")
            return null
        }


        return TaskForm(
            category.value!!.id,
            code.value,
            description.value
        )
    }

    fun clear() {
        category.value = null
        code.value = ""
        description.value = ""
    }
}

@Composable
fun rememberTaskFormState() = remember { TaskFormState() }

@Composable
fun BadgeDuration(task: TaskDto, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.border(1.dp, Color.LightGray, MaterialTheme.shapes.small).padding(vertical = 2.dp, horizontal = 8.dp),
    ) {
        ProvideTextStyle(TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Light)) {
            val formatter = LocalDateTime.Format { hour(); char(':'); minute() }
            val startedAt = task.start.toLocalDateTime(TimeZone.currentSystemDefault()).format(formatter)
            if (task.end == null) {
                Text(text = "Started at $startedAt")
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(text = "${(task.end - task.start)}")
                    Spacer(Modifier.width(8.dp))

                    val finishedAt = task.end.toLocalDateTime(TimeZone.currentSystemDefault()).format(formatter)
                    Text(text = startedAt)
                    Icon(painterResource(Res.drawable.arrow_right_alt_24px), "today", Modifier.size(16.dp), tint = Color.Gray)
                    Text(text = finishedAt)

                }
            }
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun ListItemActions(
    it: TaskDto,
    onResumeTask: (TaskDto) -> Unit,
    onStopTask: (TaskDto) -> Unit,
    onDelete: (TaskDto) -> Unit
) {
    var showOptions by remember { mutableStateOf(false) }
    Row(
        Modifier.height(IntrinsicSize.Min).animateContentSize()
            .onPointerEvent(PointerEventType.Enter) { showOptions = true }
            .onPointerEvent(PointerEventType.Exit) { showOptions = false },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.End
    ) {
        if (showOptions) {
            VerticalDivider()
            if (it.end != null) {
                TooltipBox(
                    tooltip = { PlainTooltip { Text("Resume") } },
                    positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
                    state = rememberTooltipState()
                ) {
                    IconButton(onClick = { onResumeTask(it) }) {
                        Icon(painterResource(Res.drawable.play_arrow_24px), "resume")
                    }
                }
            }
            if (it.end == null) {
                TooltipBox(
                    tooltip = { PlainTooltip { Text("Stop") } },
                    positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
                    state = rememberTooltipState()
                ) {
                    IconButton(onClick = { onStopTask(it) }) {
                        Icon(painterResource(Res.drawable.stop_24px), "stop")
                    }
                }
            }
            TooltipBox(
                tooltip = { PlainTooltip { Text("Delete") } },
                positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
                state = rememberTooltipState()
            ) {
                IconButton(onClick = { onDelete(it) }) {
                    Icon(painterResource(Res.drawable.delete_24px), "delete")
                }
            }
        }
        IconButton(modifier = Modifier.fillMaxHeight().width(16.dp), onClick = { showOptions = !showOptions }) {
            Icon(painterResource(Res.drawable.more_vert_24px), "options")
        }
    }
}

@Composable
fun TimeTracker(timeLogInfo: TimeLogDto, onShowRedmineTimeForm: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(horizontal = 4.dp)) {
            Icon(schedule, contentDescription = null, modifier = Modifier.size(16.dp))
            Text(text = timeLogInfo.totalLocalDuration.toStringAtLeastMinutes(), style = MaterialTheme.typography.labelSmall)
        }
        BoxWithConstraints(Modifier.weight(1f)) {
            val barWidth = maxWidth
            val barBackgroundColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
            Row(Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).border(1.dp, barBackgroundColor, shape = MaterialTheme.shapes.medium).background(barBackgroundColor.copy(alpha = 0.2f))) {
                timeLogInfo.localTimeByCategory.forEach { (name, color, time) ->
                    TooltipBox(
                        tooltip = { PlainTooltip { Text("$name - $time [fraction: ${time.div(timeLogInfo.maxTime)}]") } },
                        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
                        state = rememberTooltipState()
                    ) {
                        Box(Modifier.height(12.dp).width(barWidth * time.div(timeLogInfo.maxTime).toFloat()).background(Color(color)))
                    }
                }
            }
        }

        val redmineWarningColor = if (timeLogInfo.totalLocalDuration - timeLogInfo.totalRedmineDuration > 1.hours) Color(0xccf3722c) else MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
        IconButton(onClick = onShowRedmineTimeForm, colors = IconButtonDefaults.iconButtonColors(containerColor = redmineWarningColor), modifier = Modifier.size(28.dp)) {
            Icon(painterResource(Res.drawable.redmine), contentDescription = null, modifier = Modifier.size(16.dp))
        }
    }
}

class TimeEntryFormState(val task: TaskDto, val totalLocalDuration: Duration, defaultActivity: TimeEntryActivity?) {
    val timeActivity = mutableStateOf(defaultActivity)
    val activityTextState = TextFieldState(defaultActivity?.name ?: "")
    val timeTextState = TextFieldState(((totalLocalDuration.toDouble(DurationUnit.HOURS) * 2).toInt() / 2f).coerceAtLeast(0.5f).toString())

    fun updateActivity(activity: TimeEntryActivity) {
        timeActivity.value = activity
        activityTextState.setTextAndPlaceCursorAtEnd(activity.name)
    }
}

@Composable
fun TimeLogForm(tasks: List<TaskDto>, timeEntries: List<TimeEntry>, timeEntryActivities: List<TimeEntryActivity>, onSubmit: (List<TimeEntryFormState>) -> Unit, onCancel: () -> Unit) {
    var timeEntryFormList by remember(tasks) {
        val defaultActivity = timeEntryActivities.firstOrNull { it.isDefault }
        val groupedTasks = tasks.filter { it.redmineId != null }.groupBy { it.redmineId }.map { (_, value) ->
            val durations = value.filter { it.end != null && it.isWork == true }.map { it.end!!.minus(it.start) }
            value.first() to if (durations.isEmpty()) Duration.ZERO else durations.reduce { a, b -> a + b }
        }
        mutableStateOf(groupedTasks.map { (task, duration) -> TimeEntryFormState(task, duration, defaultActivity) })
    }
    val timeEntriesGrouped = timeEntries.groupBy { it.issue?.id }.map { it.value.first().issue to it.value.sumOf { timeEntry -> timeEntry.hours } }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(timeEntryFormList) { form ->
            Column(modifier = Modifier.height(IntrinsicSize.Max).fillMaxWidth().clip(MaterialTheme.shapes.small)) {
                Row(modifier = Modifier.height(IntrinsicSize.Max).fillMaxWidth().background(MaterialTheme.colorScheme.surface),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.fillMaxHeight().width(6.dp).clip(MaterialTheme.shapes.extraLarge).background(Color(form.task.color)))
                    Column(Modifier.weight(1f).padding(vertical = 0.dp, horizontal = 8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                modifier = Modifier.padding(0.dp),
                                fontSize = .7.em,
                                fontWeight = FontWeight.Light,
                                color = MaterialTheme.colorScheme.onBackground,
                                text = form.task.code,
                            )
                        }
                        Text(modifier = Modifier.padding(bottom = 4.dp, top = 0.dp), fontSize = .9.em, color = MaterialTheme.colorScheme.onBackground, text = form.task.description)

                        FlowRow(
                            modifier = Modifier.height(IntrinsicSize.Max).fillMaxWidth().padding(bottom = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ProvideTextStyle(MaterialTheme.typography.labelSmall) {
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f), shape = MaterialTheme.shapes.extraSmall)
                                        .padding(vertical = 2.dp, horizontal = 6.dp)
                                ) {
                                    Icon(schedule, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Text("${form.totalLocalDuration}")
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f), shape = MaterialTheme.shapes.extraSmall)
                                        .padding(vertical = 2.dp, horizontal = 6.dp)
                                ) {
                                    Icon(painterResource(Res.drawable.redmine), contentDescription = null, modifier = Modifier.size(14.dp))
                                    Text("${timeEntriesGrouped.find { it.first?.id == form.task.redmineId }?.second?.hours ?: "0m"}")
                                }
                            }
                        }
                    }
                    TimeEntryActivityDropdown(timeEntryActivities, state = form.activityTextState, onSelection = { form.updateActivity(it) })
                    OutlinedTextField(
                        state = form.timeTextState,
                        textStyle = MaterialTheme.typography.bodySmall,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier.width(100.dp).padding(8.dp).height(32.dp),
                        inputTransformation = InputTransformation {
                            if (!asCharSequence().all { it.isDigit() || it == '.' }) {
                                revertAllChanges()
                            }
                        }
                    )
                    VerticalDivider()
                    Spacer(Modifier.width(4.dp))
                    IconButton(onClick = { timeEntryFormList = timeEntryFormList + TimeEntryFormState(form.task, form.totalLocalDuration, form.timeActivity.value)}, modifier = Modifier.size(28.dp)) {
                        Icon(painterResource(Res.drawable.content_copy_24px), contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                    IconButton(onClick = { timeEntryFormList = timeEntryFormList - form }, modifier = Modifier.size(28.dp)) {
                        Icon(painterResource(Res.drawable.delete_24px), contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        timeEntriesGrouped.filter { redmineEntry -> tasks.none { it.redmineId == redmineEntry.first?.id } }?.let { redmineOnlyEntries ->
            if (redmineOnlyEntries.isNotEmpty()) {
                item {
                    Text("Entries only on redmine", style = MaterialTheme.typography.titleSmall)
                }
                items(redmineOnlyEntries) { (issue, hourTotal) ->
                    Text("#${issue?.id} - ${hourTotal.hours} ", style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        item {
            Text("Redmine total: ${timeEntries.sumOf { it.hours }.hours.toStringAtLeastMinutes()}", style = MaterialTheme.typography.titleMedium)
        }
    }

    Row (modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
        Button(onClick = { onSubmit(timeEntryFormList) }, shape = MaterialTheme.shapes.extraSmall) {
            Text("Ok")
        }
        Spacer(Modifier.width(6.dp))
        OutlinedButton(onClick = onCancel, shape = MaterialTheme.shapes.extraSmall, colors = ButtonDefaults.outlinedButtonColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Text("Cancel")
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimeEntryActivityDropdown(timeEntryActivities: List<TimeEntryActivity>, state: TextFieldState, onSelection: (TimeEntryActivity) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }) {
        OutlinedTextField(
            state = state,
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
            readOnly = true,
            textStyle = MaterialTheme.typography.bodySmall,
            trailingIcon = {
                ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
            },
            colors = ExposedDropdownMenuDefaults.textFieldColors(),
            modifier = Modifier
                .widthIn(min = 100.dp)
                .padding(8.dp).height(32.dp)
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
        )

        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.width(IntrinsicSize.Min)
        ) {
            timeEntryActivities.forEach { activity ->
                DropdownMenuItem(
                    text = { Text(activity.name) },
                    onClick = { onSelection(activity); expanded = false },
                )
            }
        }
    }
}