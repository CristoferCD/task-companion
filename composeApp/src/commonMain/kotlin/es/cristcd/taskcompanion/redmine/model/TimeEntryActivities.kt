package es.cristcd.taskcompanion.redmine.model

import kotlinx.serialization.Serializable

@Serializable
data class TimeEntryActivitiesList(val timeEntryActivities: List<TimeEntryActivity>) {
}

@Serializable
data class TimeEntryActivity(
    val id: Long,
    val name: String,
    val isDefault: Boolean,
    val active: Boolean,
)