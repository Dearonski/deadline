package io.github.dearonski.deadline.ui.format

import io.github.dearonski.deadline.data.ReminderOffset
import io.github.dearonski.deadline.data.TaskStatus
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

private val MONTHS_SHORT = listOf(
    "янв", "фев", "мар", "апр", "мая", "июн", "июл", "авг", "сен", "окт", "ноя", "дек",
)
private val MONTHS_GENITIVE = listOf(
    "января", "февраля", "марта", "апреля", "мая", "июня",
    "июля", "августа", "сентября", "октября", "ноября", "декабря",
)
private val WEEKDAYS = listOf(
    "Понедельник", "Вторник", "Среда", "Четверг", "Пятница", "Суббота", "Воскресенье",
)

enum class Urgency(val label: String) {
    OVERDUE("Просрочено"),
    TODAY("Сегодня"),
    TOMORROW("Завтра"),
    PLANNED("По плану"),
    DONE("Сдано"),
}

fun Long.toLocalDateTime(zone: ZoneId = ZoneId.systemDefault()): LocalDateTime =
    LocalDateTime.ofInstant(Instant.ofEpochMilli(this), zone)

fun LocalDateTime.toEpochMillis(zone: ZoneId = ZoneId.systemDefault()): Long =
    atZone(zone).toInstant().toEpochMilli()

fun urgencyOf(
    deadlineAt: Long,
    status: TaskStatus,
    now: Long,
    zone: ZoneId = ZoneId.systemDefault(),
): Urgency {
    if (status == TaskStatus.DONE) return Urgency.DONE
    if (deadlineAt < now) return Urgency.OVERDUE
    val today = now.toLocalDateTime(zone).toLocalDate()
    return when (deadlineAt.toLocalDateTime(zone).toLocalDate()) {
        today -> Urgency.TODAY
        today.plusDays(1) -> Urgency.TOMORROW
        else -> Urgency.PLANNED
    }
}

fun formatTime(time: LocalTime): String =
    "${time.hour.toString().padStart(2, '0')}:${time.minute.toString().padStart(2, '0')}"

fun formatDate(date: LocalDate): String =
    "${date.dayOfMonth.toString().padStart(2, '0')}.${date.monthValue.toString().padStart(2, '0')}.${date.year}"

private fun shortDate(date: LocalDate, today: LocalDate): String {
    val base = "${date.dayOfMonth} ${MONTHS_SHORT[date.monthValue - 1]}"
    return if (date.year == today.year) base else "$base ${date.year}"
}

fun formatShortDeadline(deadlineAt: Long, now: Long, zone: ZoneId = ZoneId.systemDefault()): String {
    val deadline = deadlineAt.toLocalDateTime(zone)
    val today = now.toLocalDateTime(zone).toLocalDate()
    val time = formatTime(deadline.toLocalTime())
    return when (val date = deadline.toLocalDate()) {
        today -> "Сегодня, $time"
        today.plusDays(1) -> "Завтра, $time"
        today.minusDays(1) -> "Вчера, $time"
        else -> "${shortDate(date, today)}, $time"
    }
}

fun formatCardDeadline(deadlineAt: Long, now: Long, zone: ZoneId = ZoneId.systemDefault()): String {
    val deadline = deadlineAt.toLocalDateTime(zone)
    val today = now.toLocalDateTime(zone).toLocalDate()
    return "${shortDate(deadline.toLocalDate(), today)}, ${formatTime(deadline.toLocalTime())}"
}

fun formatFullDeadline(deadlineAt: Long, zone: ZoneId = ZoneId.systemDefault()): String {
    val deadline = deadlineAt.toLocalDateTime(zone)
    val date = deadline.toLocalDate()
    return "${date.dayOfMonth} ${MONTHS_GENITIVE[date.monthValue - 1]} ${date.year}, " +
        formatTime(deadline.toLocalTime())
}

fun formatDayHeader(now: Long, zone: ZoneId = ZoneId.systemDefault()): String {
    val date = now.toLocalDateTime(zone).toLocalDate()
    return "${WEEKDAYS[date.dayOfWeek.value - 1]}, ${date.dayOfMonth} ${MONTHS_GENITIVE[date.monthValue - 1]}"
}

val ReminderOffset.label: String
    get() = when (this) {
        ReminderOffset.NONE -> "Без напоминания"
        ReminderOffset.HOUR_1 -> "За 1 час"
        ReminderOffset.HOURS_3 -> "За 3 часа"
        ReminderOffset.DAY_1 -> "За сутки"
    }

fun reminderAt(deadlineAt: Long, reminder: ReminderOffset): Long? =
    if (reminder == ReminderOffset.NONE) null else deadlineAt - reminder.minutes * 60_000

fun formatReminder(
    deadlineAt: Long,
    reminder: ReminderOffset,
    zone: ZoneId = ZoneId.systemDefault(),
): String {
    val at = reminderAt(deadlineAt, reminder) ?: return "Не задано"
    val remind = at.toLocalDateTime(zone)
    val deadlineDate = deadlineAt.toLocalDateTime(zone).toLocalDate()
    val time = formatTime(remind.toLocalTime())
    return if (remind.toLocalDate() == deadlineDate) {
        "${reminder.label}, в $time"
    } else {
        "${reminder.label}, ${shortDate(remind.toLocalDate(), deadlineDate)} в $time"
    }
}

val TaskStatus.label: String
    get() = when (this) {
        TaskStatus.NOT_STARTED -> "Не начато"
        TaskStatus.IN_PROGRESS -> "В работе"
        TaskStatus.DONE -> "Сдано"
    }

fun pluralRu(count: Int, one: String, few: String, many: String): String {
    val mod10 = count % 10
    val mod100 = count % 100
    return when {
        mod10 == 1 && mod100 != 11 -> one
        mod10 in 2..4 && mod100 !in 12..14 -> few
        else -> many
    }
}

fun currentWeekRange(now: Long, zone: ZoneId = ZoneId.systemDefault()): LongRange {
    val monday = now.toLocalDateTime(zone).toLocalDate()
        .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    val start = monday.atStartOfDay(zone).toInstant().toEpochMilli()
    val end = monday.plusWeeks(1).atStartOfDay(zone).toInstant().toEpochMilli()
    return start until end
}
