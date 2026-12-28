package com.agcoding.cartrackingapp.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RefillCheckTest {
    @Test
    fun `an ordinary refill passes`() = assertNull(checkRefill(33.5, 492.0, 6.9, 494.0))

    @Test
    fun `two trips on one meter are recognised`() {
        val check = checkRefill(33.5, 986.0, 6.9, 494.0)
        assertEquals(494.0, (check as RefillCheck.TripNotReset).previousTrip, 0.0)
    }

    @Test
    fun `half the usual without a second trip is only odd`() =
        assertTrue(checkRefill(15.0, 520.0, 6.9, 500.0) is RefillCheck.OddConsumption)

    @Test
    fun `far above the usual is odd`() =
        assertTrue(checkRefill(33.5, 50.0, 6.9, 494.0) is RefillCheck.OddConsumption)

    @Test
    fun `the first refill is judged by plausibility alone`() {
        assertNull(checkRefill(60.0, 400.0, null, null))
        assertTrue(checkRefill(40.0, 40.0, null, null) is RefillCheck.OddConsumption)
    }

    @Test
    fun `an unfinished form is not judged`() = assertNull(checkRefill(33.5, null, 6.9, 494.0))
}
