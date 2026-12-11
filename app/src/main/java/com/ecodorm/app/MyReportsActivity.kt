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
                    else "Upload failed. Your report is still saved here.")
            }
        }

        fun render() {
            val local = queue.entries()
            empty.text = state
            val rows = local.map { entry ->
                val status = when {
                    entry.isDraft -> "Draft · Tap to edit or delete"
                    entry.id in retrying -> "Pending Upload · Trying now…"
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
                if (entry.isDraft) {
                    showDraftOptions(queue, entry)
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
                    queue.entries().filterNot { it.isDraft }.forEach { retry(it, manual = false, onComplete = ::render) }
                }
                connected = serverReached
                render()
            }
    }

    private fun showDraftOptions(queue: PendingReports, entry: PendingReports.Entry) {
        AlertDialog.Builder(this)
            .setTitle(entry.issue.ifEmpty { "Draft report" })
            .setItems(arrayOf("Edit draft", "Delete draft")) { _, action ->
                if (action == 0) {
                    startActivity(Intent(this, SubmitReportActivity::class.java).putExtra("draftId", entry.id))
                } else {
                    AlertDialog.Builder(this)
                        .setTitle("Delete draft?")
                        .setMessage("This removes the draft from this device.")
                        .setNegativeButton("Cancel", null)
                        .setPositiveButton("Delete") { _, _ ->
                            if (!queue.deleteDraft(entry.id)) message("Could not delete the draft.")
                        }
                        .show()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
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
