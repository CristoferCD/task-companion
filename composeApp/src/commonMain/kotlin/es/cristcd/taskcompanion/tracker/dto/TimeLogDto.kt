package es.cristcd.taskcompanion.tracker.dto

import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours

data class TimeLogDto(
    val totalLocalDuration: Duration = Duration.ZERO,
    val totalRedmineDuration: Duration = Duration.ZERO,
    val localTimeByCategory: List<LocalTimeLogCategoryColor> = listOf(),
    val maxTime: Duration = 8.hours,
)

data class LocalTimeLogCategoryColor(val name: String, val color: Long, val duration: Duration)
