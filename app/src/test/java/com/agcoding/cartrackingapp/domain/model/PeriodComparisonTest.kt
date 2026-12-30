package com.agcoding.cartrackingapp.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PeriodComparisonTest {

    private val year2025 = DateFilter.of(2025)
    private val year2026 = DateFilter.of(2026)

    private fun total(primary: DateFilter, secondary: DateFilter, a: Double, b: Double) = PeriodComparison(
        primary = PeriodStatistics(totalCost = a),
        secondary = PeriodStatistics(totalCost = b),
        primaryIsOlder = primary.isOlderThan(secondary),
    ).metrics.first { it.key == PeriodMetricKey.TOTAL_COST }

    @Test
    fun `growth is measured from the older period whichever side it is on`() {
        assertEquals(54.07, total(year2025, year2026, 15_862.0, 24_438.0).percentChange!!, 0.01)
        assertEquals(54.07, total(year2026, year2025, 24_438.0, 15_862.0).percentChange!!, 0.01)
    }

    @Test
    fun `nothing in the older period leaves no percentage`() {
        assertNull(total(year2025, year2026, 0.0, 100.0).percentChange)
        assertEquals(-100.0, total(year2025, year2026, 100.0, 0.0).percentChange!!, 0.0)
    }

    @Test
    fun `a rate that fell with time is an improvement from either side`() {
        val metric = PeriodMetric(PeriodMetricKey.AVG_CONSUMPTION, 7.5, 6.8, lowerIsBetter = true, primaryIsOlder = true)
        assertTrue(metric.isImprovement!!)
        assertTrue(metric.copy(primary = 6.8, secondary = 7.5, primaryIsOlder = false).isImprovement!!)
    }

    @Test
    fun `months decide within a year`() {
        val spring = DateFilter(setOf(2026), setOf(3, 4))
        val autumn = DateFilter(setOf(2026), setOf(9, 10))
        assertTrue(spring.isOlderThan(autumn))
        assertFalse(autumn.isOlderThan(spring))
        assertTrue(DateFilter(setOf(2026), setOf(1)).isOlderThan(year2026))
        assertFalse(year2026.isOlderThan(year2026))
        assertTrue(DateFilter.None.isOlderThan(year2025))
    }
}
