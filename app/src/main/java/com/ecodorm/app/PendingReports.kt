package com.ecodorm.app

import android.content.Context
import android.content.SharedPreferences
import com.google.android.gms.tasks.Task
import com.google.android.gms.tasks.Tasks
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import org.json.JSONException
import org.json.JSONObject
import java.util.Date
import java.util.UUID

internal const val FELO_EMAIL = "felo@ecodorm.com"
internal const val PHOTO_PLACEHOLDER = "demo-photo-placeholder"

internal class PendingReports(context: Context, private val uid: String) {
    private val preferences = context.getSharedPreferences("pending_reports", Context.MODE_PRIVATE)
    private val prefix = "$uid:"

    data class Entry(
        val id: String,
        val issue: String,
        val location: String,
        val description: String,
        val photoName: String?,
        val savedAt: Long?,
        val isDraft: Boolean,
        val failure: ReportUploadFailure? = null,
        val date: String? = null,
        val time: String? = null
    ) {
        val isRejected: Boolean get() = failure?.rejected == true
        val hasLocalActions: Boolean get() = isDraft || isRejected
        val canEdit: Boolean get() = hasLocalActions && failure != ReportUploadFailure.ALREADY_SUBMITTED
    }

    fun entry(id: String): Entry? = read(id, preferences.getString(prefix + id, null))

    fun save(
        issue: String,
        location: String,
        description: String,
        photoName: String? = null,
        isDraft: Boolean = false,
        draftId: String? = null,
        date: String? = null,
        time: String? = null
    ): Entry? = synchronized(uploads) {
        if (draftId != null && entry(draftId)?.let { it.canEdit && !isUploading(it) } != true) return null
        val updated = Entry(
            draftId ?: UUID.randomUUID().toString(),
            issue, location, description, photoName, System.currentTimeMillis(), isDraft,
            date = date, time = time
        )
        updated.takeIf(::write)
    }

    fun deleteDraft(id: String): Boolean = deleteLocal(id, rejected = false)

    fun discardRejected(id: String): Boolean = deleteLocal(id, rejected = true)

    private fun deleteLocal(id: String, rejected: Boolean): Boolean = synchronized(uploads) {
        val report = entry(id) ?: return false
        val matches = if (rejected) report.isRejected else report.isDraft
        matches && !isUploading(report) && preferences.edit().remove(prefix + id).commit()
    }

    private fun isUploading(report: Entry): Boolean =
        uploads[documentId(report)]?.isComplete == false

    internal fun recordUploadFailure(report: Entry, failure: ReportUploadFailure): Boolean =
        synchronized(uploads) {
            if (report.isDraft || report.isRejected || entry(report.id) != report) return false
            write(report.copy(failure = failure))
        }

    private fun write(report: Entry): Boolean {
        val value = JSONObject()
            .put("date", report.date)
            .put("time", report.time)
            .put("issue", report.issue)
            .put("location", report.location)
            .put("description", report.description)
            .put("photoName", report.photoName)
            .put("savedAt", report.savedAt)
            .put("isDraft", report.isDraft)
            .put("uploadFailure", report.failure?.name)
        return preferences.edit().putString(prefix + report.id, value.toString()).commit()
    }

    fun entries(): List<Entry> = preferences.all.mapNotNull { (key, value) ->
        if (key.startsWith(prefix)) read(key.removePrefix(prefix), value as? String) else null
    }.sortedByDescending { it.savedAt }

    private fun read(id: String, value: String?): Entry? {
        if (value == null) return null
        return try {
            val data = JSONObject(value)
            Entry(
                id, data.getString("issue"), data.getString("location"), data.getString("description"),
                data.optString("photoName").ifEmpty { null },
                data.optLong("savedAt").takeIf { it > 0 },
                data.optBoolean("isDraft"),
                ReportUploadFailure.entries.firstOrNull { it.name == data.optString("uploadFailure") },
                data.optString("date").ifBlank { null },
                data.optString("time").ifBlank { null }
            )
        } catch (_: JSONException) {
            null
        }
    }

    fun observe(onChange: () -> Unit): () -> Unit {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key?.startsWith(prefix) == true) onChange()
        }
        preferences.registerOnSharedPreferenceChangeListener(listener)
        return { preferences.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    fun upload(entry: Entry, email: String): Task<Void> {
        val documentId = documentId(entry)
        synchronized(uploads) {
            uploads[documentId]?.takeUnless { it.isComplete }?.let { return it }
            if (entry.hasLocalActions || this.entry(entry.id) != entry) {
                return Tasks.forException(IllegalStateException("Report is no longer pending"))
            }

            val firestore = FirebaseFirestore.getInstance()
            val reference = firestore.collection("reports").document(documentId)
            val values = mutableMapOf<String, Any>(
                "issueType" to entry.issue,
                "location" to entry.location,
                "description" to entry.description,
                "userEmail" to email,
                "userId" to uid,
                "status" to "Pending",
                "createdAt" to FieldValue.serverTimestamp()
            )
            if (entry.date != null && entry.time != null) {
                values["date"] = entry.date
                values["time"] = entry.time
            }
            entry.savedAt?.let { values["reportedAt"] = Timestamp(Date(it)) }
            entry.photoName?.let {
                values["photoName"] = it
                values["photoPlaceholder"] = PHOTO_PLACEHOLDER
            }

            val task = firestore.runTransaction<Void> { transaction ->
                val existing = transaction.get(reference)
                if (!existing.exists()) {
                    transaction.set(reference, values)
                } else if (existing.get("issueType") != entry.issue ||
                    existing.get("location") != entry.location ||
                    existing.get("description") != entry.description ||
                    existing.get("date") != entry.date ||
                    existing.get("time") != entry.time ||
                    existing.get("photoName") != entry.photoName) {
                    throw FirebaseFirestoreException(
                        "This report ID already has different submitted content",
                        FirebaseFirestoreException.Code.ALREADY_EXISTS
                    )
                }
                null
            }.continueWith<Void> { completed ->
                if (!completed.isSuccessful) {
                    val error = requireNotNull(completed.exception)
                    recordUploadFailure(entry, ReportUploadFailure.from(error))
                    throw error
                }
                check(preferences.edit().remove(prefix + entry.id).commit())
                null
            }
            uploads[documentId] = task
            task.addOnCompleteListener {
                synchronized(uploads) {
                    if (uploads[documentId] === task) uploads.remove(documentId)
                }
            }
            return task
        }
    }

    fun documentId(entry: Entry): String = "${uid}_${entry.id}"

    private companion object {
        val uploads = mutableMapOf<String, Task<Void>>()
    }
}
