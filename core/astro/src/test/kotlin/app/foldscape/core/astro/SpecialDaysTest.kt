package app.foldscape.core.astro

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class SpecialDaysTest {
    private fun at(time: String) = SpecialDays.at(LocalDateTime.parse(time))

    @Test
    fun `lanterns hang from the eve of both Eids`() {
        // 30 March and 6 June 2025 were the first days in the calendar of Umm al-Qura.
        assertNull(at("2025-03-28T12:00"))
        for (day in 29..31) assertEquals(SpecialDay.EID, at("2025-03-${day}T12:00"))
        assertEquals("where the moon was seen a day later", SpecialDay.EID, at("2025-04-02T12:00"))
        assertNull(at("2025-04-03T12:00"))
        assertNull(at("2025-06-04T12:00"))
        for (day in 5..9) assertEquals(SpecialDay.EID, at("2025-06-0${day}T12:00"))
        assertNull(at("2025-06-10T12:00"))
    }

    @Test
    fun `fireworks last from New Year's Eve to the morning after New Year's Day`() {
        assertNull(at("2026-12-31T03:00"))
        assertEquals(SpecialDay.NEW_YEAR, at("2026-12-31T19:00"))
        assertEquals(SpecialDay.NEW_YEAR, at("2027-01-01T00:00"))
        assertEquals(SpecialDay.NEW_YEAR, at("2027-01-02T01:00"))
        assertNull(at("2027-01-02T20:00"))
        assertEquals("in a leap year too", SpecialDay.NEW_YEAR, at("2028-12-31T19:00"))
    }

    @Test
    fun `midnight is short`() {
        assertTrue(SpecialDays.isMidnight(LocalDateTime.parse("2027-01-01T00:05")))
        assertFalse(SpecialDays.isMidnight(LocalDateTime.parse("2027-01-01T00:20")))
        assertFalse(SpecialDays.isMidnight(LocalDateTime.parse("2027-02-01T00:05")))
    }

    @Test
    fun `the next Eid is found, today included`() {
        fun eid(from: String) = SpecialDays.next(SpecialDay.EID, LocalDate.parse(from)).toString()
        assertEquals("2025-03-30", eid("2025-01-01"))
        assertEquals("2025-03-30", eid("2025-03-30"))
        assertEquals("2025-06-06", eid("2025-03-31"))
        assertEquals("2026-12-31", SpecialDays.next(SpecialDay.NEW_YEAR, LocalDate.parse("2026-05-01")).toString())
    }

    @Test
    fun `dates beyond the tables are ordinary days`() {
        assertNull(at("2300-06-05T12:00"))
        assertNull(SpecialDays.next(SpecialDay.EID, LocalDate.parse("2300-01-01")))
    }
}
