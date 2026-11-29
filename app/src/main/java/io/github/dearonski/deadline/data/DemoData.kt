package io.github.dearonski.deadline.data

import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

object DemoData {
    suspend fun fill(repository: TaskRepository, now: LocalDateTime = LocalDateTime.now()) {
        repository.deleteEverything()
        val databases = repository.findOrCreateSubject("Базы данных")
        val modeling = repository.findOrCreateSubject("Моделирование систем")
        val ui = repository.findOrCreateSubject("Разработка интерфейсов")
        val english = repository.findOrCreateSubject("Английский язык")
        val today = now.toLocalDate()
        val todayEvening = LocalDateTime.of(today, LocalTime.of(23, 0)).takeIf { it.isAfter(now.plusHours(1)) }
            ?: now.plusHours(2).withSecond(0).withNano(0)

        fun millis(dateTime: LocalDateTime) = dateTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

        listOf(
            TaskEntity(
                subjectId = databases,
                title = "Лабораторная работа № 4",
                deadlineAt = millis(LocalDateTime.of(today.minusDays(1), LocalTime.of(23, 59))),
                reminder = ReminderOffset.DAY_1,
                note = "Загрузить отчёт и скрипт в СДО.",
            ),
            TaskEntity(
                subjectId = ui,
                title = "Макет экрана в Figma",
                deadlineAt = millis(todayEvening),
                status = TaskStatus.IN_PROGRESS,
                reminder = ReminderOffset.HOUR_1,
                note = "Ссылка на Figma и отчёт в формате DOCX.",
            ),
            TaskEntity(
                subjectId = modeling,
                title = "Практическая работа № 2",
                deadlineAt = millis(LocalDateTime.of(today.plusDays(1), LocalTime.of(12, 0))),
                reminder = ReminderOffset.HOURS_3,
            ),
            TaskEntity(
                subjectId = english,
                title = "Эссе о технологиях в образовании",
                deadlineAt = millis(LocalDateTime.of(today.plusDays(4), LocalTime.of(10, 0))),
                reminder = ReminderOffset.DAY_1,
            ),
            TaskEntity(
                subjectId = databases,
                title = "Запросы SQL",
                deadlineAt = millis(LocalDateTime.of(today.minusDays(2), LocalTime.of(18, 0))),
                status = TaskStatus.DONE,
            ),
        ).forEach { repository.saveTask(it) }
    }
}
