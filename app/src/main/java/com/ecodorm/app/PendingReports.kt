package com.ecodorm.app

import android.content.Context
import android.content.SharedPreferences
import com.google.android.gms.tasks.Task
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import org.json.JSONObject
import java.util.UUID

internal const val FELO_EMAIL = "felo@ecodorm.com"

internal class PendingReports(context: Context, private val uid: String) {
    private val preferences = context.getSharedPreferences("pending_reports", Context.MODE_PRIVATE)
    private val prefix = "$uid:"

    data class Entry(
        val id: String,
        val issue: String,
        val location: String,
        val description: String
    )

    fun save(issue: String, location: String, description: String): Entry? {
        val entry = Entry(UUID.randomUUID().toString(), issue, location, description)
        val value = JSONObject()
            .put("issue", issue)
            .put("location", location)
            .put("description", description)
        return entry.takeIf {
            preferences.edit().putString(prefix + entry.id, value.toString()).commit()
        }
    }

    fun entries(): List<Entry> = preferences.all.mapNotNull { (key, value) ->
        if (!key.startsWith(prefix)) return@mapNotNull null
        val data = JSONObject(value as String)
        Entry(key.removePrefix(prefix), data.getString("issue"), data.getString("location"),
            data.getString("description"))
    }

    fun observe(onChange: () -> Unit): () -> Unit {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key?.startsWith(prefix) == true) onChange()
        }
        preferences.registerOnSharedPreferenceChangeListener(listener)
        return { preferences.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    fun upload(entry: Entry, email: String): Task<Void> {
        val firestore = FirebaseFirestore.getInstance()
        val reference = firestore.collection("reports").document("${uid}_${entry.id}")
        return firestore.runTransaction<Void> { transaction ->
            if (!transaction.get(reference).exists()) {
                transaction.set(reference, mapOf(
                    "issueType" to entry.issue,
                    "location" to entry.location,
                    "description" to entry.description,
                    "userEmail" to email,
                    "userId" to uid,
                    "status" to "Pending",
                    "createdAt" to FieldValue.serverTimestamp()
                ))
            }
            null
        }.continueWith { completed ->
            if (!completed.isSuccessful) throw requireNotNull(completed.exception)
            check(preferences.edit().remove(prefix + entry.id).commit())
            null
        }
    }
}
