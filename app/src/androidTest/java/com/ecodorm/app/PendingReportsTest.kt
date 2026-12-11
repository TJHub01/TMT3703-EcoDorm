package com.ecodorm.app

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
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
    @Test
    fun draftsCanBeEditedAndDeletedWithoutChangingTheirIdentity() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val owner = "test-${UUID.randomUUID()}"
        val reports = PendingReports(context, owner)
        val draft = requireNotNull(reports.save("", "", "Lights on", isDraft = true))
        try {
            val reopened = PendingReports(context, owner)
            assertEquals(draft, reopened.entry(draft.id))
            val updated = requireNotNull(reopened.save(
                "Light Left On", "Study room", "Lights on after closing",
                "ecodorm_123.jpg", isDraft = true, draftId = draft.id
            ))
            assertEquals(draft.id, updated.id)
            assertEquals(updated, reports.entries().single())
            assertEquals("ecodorm_123.jpg", updated.photoName)
            assertTrue(requireNotNull(updated.savedAt) > 0)
            assertTrue(reopened.deleteDraft(updated.id))
            assertNull(reports.entry(draft.id))
            assertTrue(reports.entries().isEmpty())
        } finally {
            reports.deleteDraft(draft.id)
        }
    }

    @Test
    fun legacyQueuedReportRemainsPendingAfterUpgrade() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val owner = "test-${UUID.randomUUID()}"
        val id = UUID.randomUUID().toString()
        val key = "$owner:$id"
        val preferences = context.getSharedPreferences("pending_reports", 0)
        val value = """{"issue":"Other","location":"Room 22","description":"Fan left running"}"""
        assertTrue(preferences.edit().putString(key, value).commit())
        try {
            val reports = PendingReports(context, owner)
            val entry = reports.entries().single()
            assertFalse(entry.isDraft)
            assertNull(entry.photoName)
            assertNull(entry.savedAt)
            assertFalse(reports.deleteDraft(id))
            assertEquals(id, reports.entries().single().id)
        } finally {
            preferences.edit().remove(key).commit()
        }
    }
}
