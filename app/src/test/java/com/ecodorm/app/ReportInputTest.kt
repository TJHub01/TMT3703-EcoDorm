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
}
