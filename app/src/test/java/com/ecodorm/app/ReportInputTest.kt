package com.ecodorm.app

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReportInputTest {
    @Test
    fun locationRequiresMeaningfulLengthAfterTrimming() {
        assertFalse(ReportInput.validLocation("  "))
        assertFalse(ReportInput.validLocation(" A "))
        assertTrue(ReportInput.validLocation(" B12 "))
        assertTrue(ReportInput.validLocation("x".repeat(100)))
        assertFalse(ReportInput.validLocation("x".repeat(101)))
    }

    @Test
    fun descriptionRejectsBlankShortAndOversizedText() {
        assertFalse(ReportInput.validDescription("  lights  "))
        assertTrue(ReportInput.validDescription(" Lights on after closing "))
        assertTrue(ReportInput.validDescription("x".repeat(1000)))
        assertFalse(ReportInput.validDescription("x".repeat(1001)))
    }

    @Test
    fun incidentMustBeARealLocalDateAndTimeUpToTheCurrentMinute() {
        val now = java.util.Calendar.getInstance().apply {
            clear()
            set(2026, 9, 5, 18, 30)
        }.timeInMillis
        assertTrue(validIncident("2026-10-05", "18:30", now))
        assertTrue(validIncident("2026-10-04", "23:59", now))
        assertFalse(validIncident("2026-10-05", "18:31", now))
        assertFalse(validIncident("2026-10-06", "00:00", now))
        assertFalse(validIncident("2026-02-30", "08:00", now))
        assertFalse(validIncident("2026-10-04", "24:00", now))
    }
}
