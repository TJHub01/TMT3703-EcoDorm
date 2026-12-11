package com.ecodorm.app

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class PendingReportsTest {
    @Test
    fun savedReportCanBeReopenedByItsOwner() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val owner = "test-${UUID.randomUUID()}"
        val other = "test-${UUID.randomUUID()}"
        val preferences = context.getSharedPreferences("pending_reports", 0)
        val saved = requireNotNull(
            PendingReports(context, owner).save("Light Left On", "Study room", "Lights on after closing")
        )
        try {
            val reopened = PendingReports(context, owner).entries().single()
            assertEquals(saved.id, reopened.id)
            assertEquals("Light Left On", reopened.issue)
            assertEquals("Study room", reopened.location)
            assertEquals("Lights on after closing", reopened.description)
            assertTrue(PendingReports(context, other).entries().isEmpty())
        } finally {
            preferences.edit().remove("$owner:${saved.id}").commit()
        }
    }
}
