package tachiyomi.domain.history.service

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import tachiyomi.domain.history.model.ReadingSlice
import java.time.LocalDate
import java.time.ZoneId

class ReadingReportTest {
    private val zone = ZoneId.of("Europe/Paris")
    private val day = LocalDate.of(2026, 3, 29)
    private val start = day.atStartOfDay(zone).toInstant().toEpochMilli()
    private val clock = ReadingClock(100)

    private fun slice(from: Long, until: Long) = ReadingSlice(1, 2, start + from, start + until, 3, true)

    private fun report(vararg slices: ReadingSlice) = ReadingReport(slices.toList(), day, day, zone)

    @Test
    fun privatePagesNeverStartTiming() {
        assertNull(clock.show(1, 0, true))
        assertNull(clock.interact(10))
        assertNull(clock.close(20))
    }

    @Test
    fun switchToPrivateStopsClock() {
        assertNull(clock.show(1, 0, false))
        assertEquals(ReadingInterval(1, 0, 40), clock.show(2, 40, true))
        assertNull(clock.close(50))
    }

    @Test
    fun checkpointsDoNotResetInactivity() {
        assertNull(clock.show(1, 0, false))
        assertEquals(ReadingInterval(1, 0, 40), clock.checkpoint(40))
        assertEquals(ReadingInterval(1, 40, 100), clock.checkpoint(150))
        assertNull(clock.checkpoint(160))
        assertNull(clock.interact(200))
        assertEquals(ReadingInterval(1, 200, 210), clock.close(210))
    }

    @Test
    fun inputExtendsTheDeadline() {
        assertNull(clock.show(1, 0, false))
        assertNull(clock.interact(90))
        assertEquals(ReadingInterval(1, 0, 190), clock.close(250))
        assertNull(clock.close(260))
    }

    @Test
    fun overlappingTimesAndGapsDoNotInflateTotals() {
        val data = report(slice(30, 50), slice(0, 20), slice(5, 15), slice(900050, 900060))
        assertEquals(listOf(40L, 10L), data.sessions)
        assertEquals(data.duration, data.days.values.sum())
        assertEquals(data.duration, data.byTitle.values.sum())
    }

    @Test
    fun midnightSplitsTimeWithoutDuplicatingPages() {
        val data = ReadingReport(listOf(slice(-500, 300)), day.minusDays(1), day, zone)
        assertEquals(300L, data.days[day])
        assertEquals(500L, data.days[day.minusDays(1)])
        assertEquals(2, data.streak)
        assertEquals(1, data.pages)
    }

    @Test
    fun springClockChangeHasOnlyTwentyThreeHours() {
        assertEquals(82_800_000L, report(slice(-1, 86_400_000)).duration)
    }

    @Test
    fun autumnClockChangeCountsTheRepeatedHour() {
        val date = LocalDate.of(2026, 10, 25)
        val dawn = date.atStartOfDay(zone).toInstant().toEpochMilli()
        val reading = ReadingSlice(1, 2, dawn, dawn + 93_600_000, 1, false)
        assertEquals(90_000_000L, ReadingReport(listOf(reading), date, date, zone).duration)
    }

    @Test
    fun readingsOutsideTheSelectedRangeAreExcluded() {
        assertEquals(0, report(slice(-100, 0), slice(86_400_000, 86_500_000)).pages)
    }

    @Test
    fun revisitingDoesNotIncrementThePageCount() {
        val data = report(slice(1_000_000, 1_000_300), slice(0, 100))
        assertEquals(1, data.pages)
        assertEquals(1, data.chapters)
        assertEquals(400L, data.duration)
        assertEquals(2, data.sessions.size)
    }

    @Test
    fun repeatedCheckpointsCountOneChapter() {
        val data = report(slice(0, 500), slice(500, 800))
        assertEquals(1, data.chapters)
        assertEquals(800L, data.byTitle[1L])
    }

    @Test
    fun emptyWindowHasNoSessions() {
        assertEquals(0, report().streak)
        assertEquals(0, report().sessions.size)
    }
}
