package com.agcoding.cartrackingapp.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/**
 * The window, as tests.
 *
 * [RecentPeriod.lastDays] decides which refills count towards the figures the
 * car screen shows, and it is pure except for the clock. The thing worth
 * pinning down is the off-by-one — is today one of the thirty days? — and the
 * assertions are written in calendar days rather than hours on purpose: a
 * window that crosses a daylight-saving change is still thirty days, but it is
 * not thirty times twenty-four hours, and a test that said otherwise would
 * pass all year and fail twice.
 */
class RecentPeriodTest {

    private val athens: ZoneId = ZoneId.of("Europe/Athens")

    private fun RecentPeriod.startDate(zone: ZoneId) =
        Instant.ofEpochMilli(startMillis).atZone(zone).toLocalDate()

    private fun RecentPeriod.endDate(zone: ZoneId) =
        Instant.ofEpochMilli(endMillis).atZone(zone).toLocalDate()

    @Test
    fun `covers exactly the requested number of calendar days`() {
        val period = RecentPeriod.lastDays(days = 30, zone = athens)

        val covered = ChronoUnit.DAYS.between(period.startDate(athens), period.endDate(athens)) + 1
        assertEquals(30L, covered)
        assertEquals(30, period.days)
    }

    @Test
    fun `today is one of the days, not the day after the window`() {
        val period = RecentPeriod.lastDays(days = 30, zone = athens)
        val today = LocalDate.now(athens)

        assertEquals(today, period.endDate(athens))
        assertEquals(today.minusDays(29), period.startDate(athens))
    }

    @Test
    fun `starts at midnight and ends one millisecond before the next one`() {
        val period = RecentPeriod.lastDays(days = 30, zone = athens)

        val start = Instant.ofEpochMilli(period.startMillis).atZone(athens)
        assertEquals(LocalTime.MIDNIGHT, start.toLocalTime())

        // The first millisecond that is no longer in the window is tomorrow's
        // midnight — which is what makes the window whole days rather than a
        // span measured from whatever time it happens to be now.
        val afterEnd = Instant.ofEpochMilli(period.endMillis + 1).atZone(athens)
        assertEquals(LocalTime.MIDNIGHT, afterEnd.toLocalTime())
        assertEquals(period.endDate(athens).plusDays(1), afterEnd.toLocalDate())
    }

    @Test
    fun `a refill recorded now counts, and the edges are inclusive`() {
        val period = RecentPeriod.lastDays(days = 30, zone = athens)

        assertTrue(System.currentTimeMillis() in period.range)
        assertTrue(period.startMillis in period.range)
        assertTrue(period.endMillis in period.range)
        assertTrue(period.startMillis - 1 !in period.range)
        assertTrue(period.endMillis + 1 !in period.range)
    }

    @Test
    fun `a single day window is today alone`() {
        val period = RecentPeriod.lastDays(days = 1, zone = athens)

        assertEquals(LocalDate.now(athens), period.startDate(athens))
        assertEquals(period.startDate(athens), period.endDate(athens))
    }

    @Test
    fun `a shorter window is still whole days`() {
        val period = RecentPeriod.lastDays(days = 7, zone = athens)

        val covered = ChronoUnit.DAYS.between(period.startDate(athens), period.endDate(athens)) + 1
        assertEquals(7L, covered)
    }

    @Test
    fun `a window that crosses a daylight-saving change is still whole days`() {
        // Athens moves its clocks on the last Sunday of March and of October,
        // so a thirty-day window ending in either month contains a day that is
        // 23 or 25 hours long. The maths is in LocalDate, so this holds.
        val period = RecentPeriod.lastDays(days = 30, zone = athens)

        val afterEnd = Instant.ofEpochMilli(period.endMillis + 1).atZone(athens)
        val start = Instant.ofEpochMilli(period.startMillis).atZone(athens)
        assertEquals(30L, ChronoUnit.DAYS.between(start.toLocalDate(), afterEnd.toLocalDate()))
    }
}
