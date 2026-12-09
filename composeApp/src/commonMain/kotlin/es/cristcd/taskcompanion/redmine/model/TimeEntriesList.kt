package es.cristcd.taskcompanion.redmine.model

import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable
import kotlin.time.Instant

@Serializable
data class TimeEntriesList(
    val timeEntries: List<TimeEntry>,
    val totalCount: Long,
    val offset: Long,
    val limit: Long,
)

@Serializable
data class TimeEntry(
    val id: Long,
    val project: IdString,
    val issue: IdString?,
    val user: IdString,
    val activity: IdString,
    val hours: Double,
    val comments: String?,
    val spentOn: LocalDate,
    val createdOn: Instant,
    val updatedOn: Instant,
) {

}