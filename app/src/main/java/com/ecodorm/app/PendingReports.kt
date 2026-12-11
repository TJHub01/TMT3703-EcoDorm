package com.ecodorm.app

import android.content.Context
import android.content.SharedPreferences
import com.google.android.gms.tasks.Task
import com.google.android.gms.tasks.Tasks
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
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
        val isDraft: Boolean
    )

    fun entry(id: String): Entry? = read(id, preferences.getString(prefix + id, null))

    fun save(
        issue: String,
        location: String,
        description: String,
        photoName: String? = null,
        isDraft: Boolean = false,
        draftId: String? = null
    ): Entry? {
        if (draftId != null && entry(draftId)?.isDraft != true) return null
        val entry = Entry(
            draftId ?: UUID.randomUUID().toString(),
            issue, location, description, photoName, System.currentTimeMillis(), isDraft
        )
        val value = JSONObject()
            .put("issue", issue)
            .put("location", location)
            .put("description", description)
            .put("photoName", photoName)
            .put("savedAt", entry.savedAt)
            .put("isDraft", isDraft)
        return entry.takeIf {
            preferences.edit().putString(prefix + entry.id, value.toString()).commit()
        }
    }

    fun deleteDraft(id: String): Boolean =
        entry(id)?.isDraft == true && preferences.edit().remove(prefix + id).commit()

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
                data.optBoolean("isDraft")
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
            uploads[documentId]?.let { return it }
            if (entry.isDraft || this.entry(entry.id) != entry) {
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
            entry.savedAt?.let { values["reportedAt"] = Timestamp(Date(it)) }
            entry.photoName?.let {
                values["photoName"] = it
                values["photoPlaceholder"] = PHOTO_PLACEHOLDER
            }

            val task = firestore.runTransaction<Void> { transaction ->
                if (!transaction.get(reference).exists()) transaction.set(reference, values)
                null
            }.continueWith<Void> { completed ->
                if (!completed.isSuccessful) throw requireNotNull(completed.exception)
                check(preferences.edit().remove(prefix + entry.id).commit())
                null
            }
            uploads[documentId] = task
            task.addOnCompleteListener {
                synchronized(uploads) { uploads.remove(documentId) }
            }
            return task
        }
    }

    fun documentId(entry: Entry): String = "${uid}_${entry.id}"

    private companion object {
        val uploads = mutableMapOf<String, Task<Void>>()
    }
}
