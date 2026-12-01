package ru.schoolwidget

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.TextStyle
import java.util.Locale

/** Урок вместе со своим звонком. */
data class Slot(val lesson: Lesson, val bell: Bell)

/** Всё, что нужно виджету для отрисовки. */
data class WidgetState(
    val dayLabel: String,      // «Сегодня», «Завтра», «Понедельник»
    val next: Slot,            // ближайший урок
    val indexInDay: Int,       // номер урока в дне (с 0) — для точек
    val totalInDay: Int,       // сколько всего уроков в этот день
    val later: List<Slot>,     // что идёт после него в тот же день
    val refreshAt: LocalDateTime, // когда виджет надо перерисовать
)

object ScheduleEngine {

    private val ru = Locale("ru")

    fun compute(now: LocalDateTime): WidgetState? {
        val today = now.toLocalDate()

        // Ищем ближайший день (до 7 дней вперёд), где ещё есть урок.
        for (offset in 0..7) {
            val date = today.plusDays(offset.toLong())
            val lessons = ScheduleData.week[date.dayOfWeek].orEmpty()
            if (lessons.isEmpty()) continue

            val slots = lessons.mapIndexedNotNull { i, lesson ->
                ScheduleData.bells.getOrNull(i)?.let { Slot(lesson, it) }
            }
            // Сегодня — только те, что ещё не начались; в другие дни — с первого.
            val idx = slots.indexOfFirst { offset > 0 || it.bell.start.isAfter(now.toLocalTime()) }
            if (idx == -1) continue

            val refreshAt = if (offset == 0) {
                // Когда урок начнётся, «следующим» станет уже другой.
                LocalDateTime.of(today, slots[idx].bell.start)
            } else {
                // В другие дни меняется только подпись — после полуночи.
                LocalDateTime.of(today.plusDays(1), LocalTime.of(0, 0, 5))
            }

            return WidgetState(
                dayLabel = dayLabel(offset, date),
                next = slots[idx],
                indexInDay = idx,
                totalInDay = slots.size,
                later = slots.drop(idx + 1),
                refreshAt = refreshAt,
            )
        }
        return null
    }

    /** Когда в следующий раз обновлять виджет (даже если уроков нет вообще). */
    fun nextRefresh(now: LocalDateTime): LocalDateTime =
        compute(now)?.refreshAt
            ?: LocalDateTime.of(now.toLocalDate().plusDays(1), LocalTime.of(0, 0, 5))

    private fun dayLabel(offset: Int, date: LocalDate): String = when (offset) {
        0 -> "Сегодня"
        1 -> "Завтра"
        else -> date.dayOfWeek.getDisplayName(TextStyle.FULL_STANDALONE, ru)
            .replaceFirstChar { it.uppercase(ru) }
    }

    fun time(t: LocalTime): String = "${t.hour}:${t.minute.toString().padStart(2, '0')}"

    fun range(b: Bell): String = "${time(b.start)} – ${time(b.end)}"
}
