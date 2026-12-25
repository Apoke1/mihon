package tachiyomi.domain.history.service

import tachiyomi.domain.history.model.ReadingSlice
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class ReadingReport(
    source: List<ReadingSlice>,
    firstDay: LocalDate,
    lastDay: LocalDate,
    zone: ZoneId,
) {
    val sessions: List<Long>
    val duration: Long
    val pages: Int
    val chapters: Int
    val byTitle: Map<Long, Long>
    val days: Map<LocalDate, Long>
    val streak: Int

    init {
        val first = firstDay.atStartOfDay(zone).toInstant().toEpochMilli()
        val limit = lastDay.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val totals = mutableMapOf<Long, Long>()
        val daily = mutableMapOf<LocalDate, Long>()
        val viewed = mutableSetOf<Pair<Long, Long>>()
        val finished = mutableSetOf<Long>()
        val active = mutableListOf<Long>()
        var previous = first
        for (slice in source.sortedBy { it.startMs }) {
            var cursor = maxOf(previous, slice.startMs)
            val until = minOf(limit, slice.endMs)
            if (cursor >= until) continue
            viewed += slice.chapterId to slice.page
            if (slice.finished && slice.startMs >= first) finished += slice.chapterId
            if (active.isEmpty() || cursor - previous >= 900_000L) active += 0L
            active[active.lastIndex] += until - cursor
            totals[slice.mangaId] = totals.getOrDefault(slice.mangaId, 0L) + (until - cursor)
            previous = until
            while (cursor < until) {
                val date = Instant.ofEpochMilli(cursor).atZone(zone).toLocalDate()
                val midnight = date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
                val end = minOf(midnight, until)
                daily[date] = daily.getOrDefault(date, 0L) + (end - cursor)
                cursor = end
            }
        }
        days = daily
        byTitle = totals
        sessions = active
        duration = active.sum()
        pages = viewed.size
        chapters = finished.size
        streak = generateSequence(lastDay) { it.minusDays(1) }.takeWhile { it in days }.count()
    }
}
