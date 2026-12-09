package es.cristcd.taskcompanion.ui.screen.tracker

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import es.cristcd.taskcompanion.redmine.RedmineService
import es.cristcd.taskcompanion.redmine.model.TimeEntry
import es.cristcd.taskcompanion.redmine.model.TimeEntryActivity
import es.cristcd.taskcompanion.redmine.model.TimeEntryForm
import es.cristcd.taskcompanion.tracker.TrackerService
import es.cristcd.taskcompanion.tracker.dto.CategoryDto
import es.cristcd.taskcompanion.tracker.dto.LocalTimeLogCategoryColor
import es.cristcd.taskcompanion.tracker.dto.TaskDto
import es.cristcd.taskcompanion.tracker.dto.TimeLogDto
import es.cristcd.taskcompanion.tracker.form.TaskForm
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.datetime.*
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
class TrackerViewmodel : ViewModel() {

    val categories: StateFlow<List<CategoryDto>>
        field = MutableStateFlow(emptyList<CategoryDto>())

    val currentDay: StateFlow<LocalDate>
        field = MutableStateFlow(today())

    val tasks: StateFlow<List<TaskDto>> = currentDay.flatMapLatest { TrackerService.observeByDate(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5.seconds), emptyList())

    val latestTasks: StateFlow<List<TaskDto>> = tasks.filter { it.isEmpty() }.map { TrackerService.listLatestTaskTracked() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5.seconds), emptyList())

    private val timeEntryRevision = MutableStateFlow(0)
    val timeEntries: StateFlow<List<TimeEntry>> = combine(timeEntryRevision, currentDay) { _, day -> RedmineService.listTimeEntries(day) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5.seconds), emptyList())

    val timeLogInfo: StateFlow<TimeLogDto> = combine(tasks, timeEntries) { tasks, timeEntries ->
        var totalLocalDuration = Duration.ZERO
        var totalRedmineDuration = Duration.ZERO
        var localTimeByCategory = emptyList<LocalTimeLogCategoryColor>()

        if (tasks.isNotEmpty()) {
            localTimeByCategory = tasks.groupBy { it.color }.map { (color, taskList) ->
                val durations = taskList.filter { it.end != null && it.isWork == true }.map { it.end!!.minus(it.start) }
                val total = if (durations.isEmpty()) {
                    Duration.ZERO
                } else {
                    durations.reduce { a, b -> a + b }
                }
                LocalTimeLogCategoryColor(taskList.firstOrNull()?.categoryName ?: "", color, total)
            }
            totalLocalDuration = localTimeByCategory.map { it.duration }.reduce { a, b -> a + b }
        }

        if (timeEntries.isNotEmpty()) {
            totalRedmineDuration = timeEntries.sumOf { it.hours }.hours
        }

        val maxTime = maxOf(totalLocalDuration, totalRedmineDuration, 8.hours)

        TimeLogDto(totalLocalDuration, totalRedmineDuration, localTimeByCategory, maxTime)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5.seconds), TimeLogDto())

    val timeEntryActivities: StateFlow<List<TimeEntryActivity>>
        field = MutableStateFlow(emptyList())

    fun load(day: LocalDate) {
        viewModelScope.launch {
            currentDay.emit(day)
            categories.emit(TrackerService.listCategories())
            timeEntryActivities.emit(RedmineService.listTimeEntryActivities())
        }
    }

    fun start(form: TaskForm) {
        viewModelScope.launch {
            TrackerService.start(form)
            currentDay.emit(today())
        }
    }

    fun resume(task: TaskDto) {
        viewModelScope.launch {
            TrackerService.resume(task.id)
            currentDay.emit(today())
        }
    }

    fun stop(task: TaskDto) {
        viewModelScope.launch {
            TrackerService.stop(task.id)
        }
    }

    fun delete(task: TaskDto) {
        viewModelScope.launch {
            TrackerService.delete(task.id)
        }
    }

    private fun today(): LocalDate = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date

    fun nextDay() {
        viewModelScope.launch {
            currentDay.update { it.plus(1, DateTimeUnit.DAY) }
        }
    }

    fun previousDay() {
        viewModelScope.launch {
            currentDay.update { it.minus(1, DateTimeUnit.DAY) }
        }
    }

    fun submitTimeEntries(timeEntryState: List<TimeEntryFormState>) {
        viewModelScope.launch {
            val date = currentDay.value.format(LocalDate.Formats.ISO)
            val timeEntryForm = timeEntryState.map {
                TimeEntryForm(
                    it.task.redmineId!!,
                    it.timeTextState.text.toString().toDouble(),
                    date,
                    it.timeActivity.value!!.id
                )
            }
            RedmineService.updateTimeEntries(timeEntryForm)
            timeEntryRevision.update { it+1 }
        }
    }
}