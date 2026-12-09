package es.cristcd.taskcompanion.util

import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.format
import kotlinx.datetime.format.char
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

fun Instant.toRelativeHumanReadableString(): String {
    return when (val duration = Clock.System.now() - this) {
        in 0.milliseconds ..< 1.minutes ->  "Ahora"
        in 1.minutes ..< 1.hours ->  "Hace ${duration.inWholeMinutes.toInt()} minutos"
        in 1.hours ..< 1.days ->  "Hace ${duration.inWholeHours.toInt()} horas"
        in 1.days ..< 30.days ->  "Hace ${duration.inWholeDays.toInt()} dias"
        else -> this.toDefaultFormatString()
    }
}

fun Instant.toRelativeDayString(): String {
    val currentDate = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
    val thisDate = this.toLocalDateTime(TimeZone.currentSystemDefault()).date
    return if (currentDate == thisDate) {
        "Hoy"
    } else {
        thisDate.toString()
    }
}

fun Instant.toDefaultFormatString(): String {
    return this.toLocalDateTime(TimeZone.currentSystemDefault()).format(
        LocalDateTime.Format { year(); char('-'); monthNumber(); char('-'); day(); char(' '); hour(); char(':'); minute()}
    )
}

fun Duration.toStringAtLeastMinutes() = if (this < 1.minutes) {
    "0m"
} else if (isInfinite()) {
    "Infinity"
} else {
    val isNegative = isNegative()
    buildString {
        if (isNegative) append('-')
        absoluteValue.toComponents { days, hours, minutes, _, _ ->
            val hasDays = days != 0L
            val hasHours = hours != 0
            val hasMinutes = minutes != 0
            var components = 0
            if (hasDays) {
                append(days).append('d')
                components++
            }
            if (hasHours || (hasDays && hasMinutes)) {
                if (components++ > 0) append(' ')
                append(hours).append('h')
            }
            if (hasMinutes || hasHours || hasDays) {
                if (components++ > 0) append(' ')
                append(minutes).append('m')
            }
            if (isNegative && components > 1) insert(1, '(').append(')')
        }
    }
}
