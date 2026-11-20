package io.github.dearonski.deadline.ui.format

import io.github.dearonski.deadline.data.ReminderOffset
import io.github.dearonski.deadline.data.TaskStatus
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

class FormattingTest {
    private val zone = ZoneId.of("Europe/Moscow")
    private val now = at(2026, 12, 16, 12, 0)

    private fun at(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long =
        LocalDateTime.of(year, month, day, hour, minute).toEpochMillis(zone)

    @Test
    fun `urgency reflects deadline relative to now`() {
        assertEquals(Urgency.OVERDUE, urgencyOf(at(2026, 12, 16, 11, 59), TaskStatus.NOT_STARTED, now, zone))
        assertEquals(Urgency.TODAY, urgencyOf(at(2026, 12, 16, 23, 59), TaskStatus.IN_PROGRESS, now, zone))
        assertEquals(Urgency.TOMORROW, urgencyOf(at(2026, 12, 17, 0, 0), TaskStatus.NOT_STARTED, now, zone))
        assertEquals(Urgency.PLANNED, urgencyOf(at(2026, 12, 20, 10, 0), TaskStatus.NOT_STARTED, now, zone))
    }

    @Test
    fun `submitted task is never overdue`() {
        assertEquals(Urgency.DONE, urgencyOf(at(2026, 12, 1, 10, 0), TaskStatus.DONE, now, zone))
    }

    @Test
    fun `short deadline uses relative day names and russian month abbreviations`() {
        assertEquals("Сегодня, 18:00", formatShortDeadline(at(2026, 12, 16, 18, 0), now, zone))
        assertEquals("Завтра, 09:05", formatShortDeadline(at(2026, 12, 17, 9, 5), now, zone))
        assertEquals("Вчера, 23:59", formatShortDeadline(at(2026, 12, 15, 23, 59), now, zone))
        assertEquals("2 ноя, 18:00", formatShortDeadline(at(2026, 11, 2, 18, 0), now, zone))
        assertEquals("10 янв 2027, 10:00", formatShortDeadline(at(2027, 1, 10, 10, 0), now, zone))
    }

    @Test
    fun `card deadline is absolute and adds the year only outside the current one`() {
        assertEquals("16 дек, 18:00", formatCardDeadline(at(2026, 12, 16, 18, 0), now, zone))
        assertEquals("10 янв 2027, 10:00", formatCardDeadline(at(2027, 1, 10, 10, 0), now, zone))
    }

    @Test
    fun `full deadline and day header use genitive month`() {
        assertEquals("2 ноября 2026, 18:00", formatFullDeadline(at(2026, 11, 2, 18, 0), zone))
        assertEquals("Среда, 16 декабря", formatDayHeader(now, zone))
    }

    @Test
    fun `reminder text shows when it fires`() {
        val deadline = at(2026, 12, 18, 10, 40)
        assertEquals("Не задано", formatReminder(deadline, ReminderOffset.NONE, zone))
        assertEquals("За 3 часа, в 07:40", formatReminder(deadline, ReminderOffset.HOURS_3, zone))
        assertEquals("За сутки, 17 дек в 10:40", formatReminder(deadline, ReminderOffset.DAY_1, zone))
    }

    @Test
    fun `russian plural forms`() {
        val forms = listOf(1, 2, 5, 11, 12, 21, 22, 25, 111).map { pluralRu(it, "предмет", "предмета", "предметов") }
        assertEquals(
            listOf("предмет", "предмета", "предметов", "предметов", "предметов", "предмет", "предмета", "предметов", "предметов"),
            forms,
        )
    }

    @Test
    fun `week range starts on monday midnight`() {
        val range = currentWeekRange(now, zone)
        assertEquals(at(2026, 12, 14, 0, 0), range.first)
        assertEquals(at(2026, 12, 21, 0, 0), range.last + 1)
    }
}
