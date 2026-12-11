package com.ecodorm.app

import android.content.Intent
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.ListView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.MetadataChanges

class MyReportsActivity : AppCompatActivity() {
    private var registration: ListenerRegistration? = null
    private var stopObservingQueue: (() -> Unit)? = null
    private val retrying = mutableSetOf<String>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_my_reports)
    }

    override fun onStart() {
        super.onStart()
        val auth = FirebaseAuth.getInstance()
        val user = auth.currentUser
        val email = user?.email
        if (user == null || email == null || email == FELO_EMAIL) {
            finish()
            return
        }
        val queue = PendingReports(this, user.uid)
        val list = findViewById<ListView>(R.id.lvReports)
        val empty = findViewById<TextView>(R.id.reportMessage)
        list.emptyView = empty
        var uploaded = emptyList<DocumentSnapshot>()
        var state = "Loading reports…"
        var connected = false

        fun retry(entry: PendingReports.Entry, manual: Boolean, onComplete: () -> Unit) {
            if (auth.currentUser?.uid != user.uid || !retrying.add(entry.id)) return
            queue.upload(entry, email).addOnCompleteListener(this) { result ->
                retrying.remove(entry.id)
                onComplete()
                if (manual) message(if (result.isSuccessful) "Report uploaded."
                    else ReportUploadFailure.from(result.exception).message)
            }
        }

        fun render() {
            val local = queue.entries()
            empty.text = state
            val rows = local.map { entry ->
                val status = when {
                    entry.isDraft -> "Draft · Tap to edit or delete"
                    entry.isRejected -> "Upload Rejected · Tap for options"
                    entry.id in retrying -> "Pending Upload · Trying now…"
                    entry.failure == ReportUploadFailure.CONNECTION -> "Pending Upload · Connection unavailable · Tap to retry"
                    else -> "Pending Upload · Tap to retry"
                }
                val label = if (entry.isDraft) "Saved" else "Reported"
                val issue = entry.issue.ifEmpty { "Untitled report" }
                val location = entry.location.ifEmpty { "Location pending" }
                "$issue\n$location\n$status\n$label: ${reportDate(entry.savedAt)}"
            }
            val queuedIds = local.filterNot { it.isDraft }.map(queue::documentId).toSet()
            val uploadedRows = uploaded.filterNot { it.id in queuedIds }.map {
                "${it.getString("issueType").orEmpty()}\n${it.getString("location").orEmpty()}\n" +
                    "${it.getString("status").orEmpty()} · ${reportDate(it.reportTime())}"
            }
            list.adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, rows + uploadedRows)
            list.setOnItemClickListener { _, _, position, _ ->
                val entry = local.getOrNull(position) ?: return@setOnItemClickListener
                if (entry.hasLocalActions) {
                    showLocalOptions(queue, entry)
                } else {
                    retry(entry, manual = true, onComplete = ::render)
                    render()
                }
            }
        }

        render()
        stopObservingQueue = queue.observe(::render)
        registration = FirebaseFirestore.getInstance().collection("reports")
            .whereEqualTo("userEmail", email)
            .addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
                state = when {
                    error != null -> "Could not load uploaded reports. Reopen this screen to retry."
                    snapshot?.metadata?.isFromCache == true -> "No cached reports. Connect to load uploaded reports."
                    else -> "No reports yet. Submit an energy report from your dashboard."
                }
                uploaded = snapshot?.documents.orEmpty().sortedByDescending { it.reportTime() }
                val serverReached = snapshot?.metadata?.isFromCache == false
                if (serverReached && !connected) {
                    queue.entries().filterNot { it.hasLocalActions }.forEach { retry(it, manual = false, onComplete = ::render) }
                }
                connected = serverReached
                render()
            }
    }

    private fun showLocalOptions(queue: PendingReports, entry: PendingReports.Entry) {
        val rejected = entry.isRejected
        val builder = AlertDialog.Builder(this)
            .setTitle(if (rejected) "Upload rejected" else entry.issue.ifEmpty { "Draft report" })
            .setNegativeButton("Cancel", null)

        fun edit() {
            startActivity(Intent(this, SubmitReportActivity::class.java).putExtra("draftId", entry.id))
        }

        fun confirmDelete() {
            AlertDialog.Builder(this)
                .setTitle(if (rejected) "Discard rejected report?" else "Delete draft?")
                .setMessage(if (rejected) "This removes the local copy only. Any report already received by Firebase stays there."
                    else "This removes the draft from this device.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton(if (rejected) "Discard" else "Delete") { _, _ ->
                    val removed = if (rejected) queue.discardRejected(entry.id) else queue.deleteDraft(entry.id)
                    if (!removed) message("Could not remove the local report.")
                }
                .show()
        }

        if (rejected) {
            builder.setMessage(entry.failure?.message)
            if (entry.canEdit) {
                builder.setPositiveButton("Edit report") { _, _ -> edit() }
                    .setNeutralButton("Discard…") { _, _ -> confirmDelete() }
            } else {
                builder.setPositiveButton("Discard…") { _, _ -> confirmDelete() }
            }
        } else {
            builder.setItems(arrayOf("Edit draft", "Delete draft")) { _, action ->
                if (action == 0) edit() else confirmDelete()
            }
        }
        builder.show()
    }

    private fun message(text: String) = Toast.makeText(this, text, Toast.LENGTH_LONG).show()

    override fun onStop() {
        retrying.clear()
        stopObservingQueue?.invoke()
        stopObservingQueue = null
        registration?.remove()
        registration = null
        super.onStop()
    }
}
