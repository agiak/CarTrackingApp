package com.agcoding.cartrackingapp.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ReminderStepTest {
    private val expires = LocalDate.of(2027, 1, 31)

    private fun on(daysLeft: Long, km: Int? = null, target: Int? = km?.let { 150_000 }) =
        Deadline(date = expires, targetKm = target, remainingKm = km, today = expires.minusDays(daysLeft))

    @Test
    fun `silent until a month before, and again a week after`() {
        assertNull(on(31).reminderStep())
        assertNotNull(on(30).reminderStep())
        assertNotNull(on(-7).reminderStep())
        assertNull(on(-8).reminderStep())
    }

    @Test
    fun `each step is said once, whatever day the phone wakes up`() {
        val said = (30L downTo -7L).map { on(it).reminderStep() }.distinct()
        assertEquals(5, said.size)
        assertEquals(on(30).reminderStep(), on(8).reminderStep())
        assertEquals(on(7).reminderStep(), on(2).reminderStep())
    }

    @Test
    fun `a renewed date starts over`() {
        val renewed = Deadline(date = expires.plusYears(1), today = expires.plusYears(1).minusDays(30))
        assertTrue(renewed.reminderStep() != on(30).reminderStep())
    }

    @Test
    fun `kilometres speak near the target and past it`() {
        assertNull(on(200, km = 501).reminderStep())
        assertNotNull(on(200, km = 500).reminderStep())
        assertTrue(on(200, km = 500).reminderStep() != on(200, km = 0).reminderStep())
    }

    @Test
    fun `last step is the day itself or the target itself`() {
        assertFalse(on(1).isLastStep)
        assertTrue(on(0).isLastStep)
        assertTrue(on(200, km = 0).isLastStep)
    }
}
