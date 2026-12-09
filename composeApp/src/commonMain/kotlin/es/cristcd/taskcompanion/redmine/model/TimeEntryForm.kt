package es.cristcd.taskcompanion.redmine.model

import kotlinx.serialization.Serializable

@Serializable
data class TimeEntryFormRoot(val timeEntry: TimeEntryForm)

@Serializable
data class TimeEntryForm(
    val issueId: Long,
    val hours: Double,
    val spentOn: String,
    val activityId: Long,
)
