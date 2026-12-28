package com.agcoding.cartrackingapp.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

class DeadlineTest {
    private val today = LocalDate.of(2026, 12, 28)
    private val zone = ZoneOffset.UTC

    private fun millis(date: LocalDate) = date.atStartOfDay(zone).toInstant().toEpochMilli()

    private fun car(insurance: LocalDate? = null, kteo: LocalDate? = null) = Car(
        id = 1,
        name = "Corolla",
        licensePlate = "",
        currentOdometer = 145_000.0,
        initialOdometer = 100_000.0,
        insuranceExpirationDate = insurance?.let(::millis),
        kteoExpirationDate = kteo?.let(::millis),
    )

    private fun reminder(
        id: Long,
        carId: Long = 1,
        category: String = "Service",
        date: LocalDate? = null,
        km: Int? = null,
        enabled: Boolean = true,
        dismissed: Boolean = false,
    ) = Expense(
        id = id, carId = carId, category = category, amount = 10.0,
        reminderDate = date?.let(::millis), reminderMileage = km,
        reminderEnabled = enabled, reminderDismissed = dismissed,
        timestamp = id,
    )

    @Test
    fun `each day falls in one level`() {
        fun at(days: Long) = expiryLevel(today.plusDays(days), today)
        assertEquals(ExpiryLevel.EXPIRED, at(-1))
        assertEquals(ExpiryLevel.TODAY, at(0))
        assertEquals(ExpiryLevel.URGENT, at(1))
        assertEquals(ExpiryLevel.URGENT, at(7))
        assertEquals(ExpiryLevel.SOON, at(8))
        assertEquals(ExpiryLevel.SOON, at(30))
        assertEquals(ExpiryLevel.FINE, at(31))
        assertEquals(ExpiryLevel.NONE, expiryLevel(null, today))
    }

    @Test
    fun `kilometres use the same ladder`() {
        assertEquals(ExpiryLevel.EXPIRED, expiryLevelForKm(0))
        assertEquals(ExpiryLevel.URGENT, expiryLevelForKm(500))
        assertEquals(ExpiryLevel.SOON, expiryLevelForKm(1_500))
        assertEquals(ExpiryLevel.FINE, expiryLevelForKm(1_501))
        assertEquals(ExpiryLevel.NONE, expiryLevelForKm(null))
    }

    @Test
    fun `whichever comes first decides`() {
        val byKm = Deadline(date = today.plusDays(200), targetKm = 145_300, remainingKm = 300, today = today)
        assertEquals(ExpiryLevel.URGENT, byKm.level)
        assertTrue(byKm.dueByKm)

        val byDate = Deadline(date = today.minusDays(1), targetKm = 160_000, remainingKm = 15_000, today = today)
        assertEquals(ExpiryLevel.EXPIRED, byDate.level)
        assertFalse(byDate.dueByKm)
    }

    @Test
    fun `most urgent first and unset dates last`() {
        val list = car(insurance = today.plusDays(200), kteo = today.minusDays(2))
            .deadlines(emptyList(), today, zone)
        assertEquals(
            listOf(CarPaper.KTEO, CarPaper.INSURANCE, CarPaper.EMISSIONS, CarPaper.ROAD_TAX),
            list.map { it.paper },
        )
    }

    @Test
    fun `reminders of another car stay out`() {
        val list = car().deadlines(
            listOf(
                reminder(1, carId = 1, date = today.plusDays(3)),
                reminder(2, carId = 2, date = today.plusDays(90)),
            ),
            today, zone,
        )
        assertEquals(listOf(1L), list.mapNotNull { it.reminder?.id })
    }

    @Test
    fun `a later service answers the earlier reminder`() {
        val list = car().deadlines(
            listOf(
                reminder(1, date = today.minusDays(20)),
                reminder(2, date = today.plusDays(340)),
            ),
            today, zone,
        )
        assertEquals(listOf(2L), list.mapNotNull { it.reminder?.id })
    }

    @Test
    fun `dismissed and switched off reminders are not due`() {
        val list = car().deadlines(
            listOf(
                reminder(1, category = "Λάδια", date = today, dismissed = true),
                reminder(2, category = "Λάστιχα", date = today, enabled = false),
            ),
            today, zone,
        )
        assertTrue(list.none { it.reminder != null })
    }

    @Test
    fun `categories fall in one group, in both languages`() {
        assertEquals(CostGroup.SERVICE, ExpenseCategories.groupOf("Αλλαγή λαδιών"))
        assertEquals(CostGroup.PAPERS, ExpenseCategories.groupOf("Ασφάλεια"))
        assertEquals(CostGroup.PAPERS, ExpenseCategories.groupOf("ΚΤΕΟ"))
        assertEquals(CostGroup.PAPERS, ExpenseCategories.groupOf("Τέλη κυκλοφορίας"))
        assertEquals(CostGroup.PAPERS, ExpenseCategories.groupOf("Insurance"))
        assertEquals(CostGroup.OTHER, ExpenseCategories.groupOf("Πλύσιμο"))
        assertEquals(CostGroup.OTHER, ExpenseCategories.groupOf("Taxi"))
    }
}
