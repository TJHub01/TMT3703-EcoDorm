package com.ecodorm.app

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.core.view.isVisible
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.ecodorm.app.model.ReportItem
import com.ecodorm.app.ui.ReportAdapter
import com.ecodorm.app.ui.setupEdgeToEdge
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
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
        setupEdgeToEdge(findViewById(R.id.rootMyReports))
        findViewById<View>(R.id.btnBack).setOnClickListener { finish() }
        findViewById<RecyclerView>(R.id.rvReports).layoutManager = LinearLayoutManager(this)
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
        val list = findViewById<RecyclerView>(R.id.rvReports)
        val empty = findViewById<View>(R.id.emptyState)
        val progress = findViewById<View>(R.id.progressBar)
        val notice = findViewById<TextView>(R.id.reportMessage)
        var uploaded = emptyList<ReportItem>()
        var loading = true
        var connected = false
        lateinit var adapter: ReportAdapter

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
            val rows = local.map { entry ->
                val (status, action) = when {
                    entry.isDraft -> "Draft" to "Edit or delete draft"
                    entry.isRejected -> "Rejected" to "Review upload options"
                    entry.id in retrying -> "Uploading" to "Trying now…"
                    entry.failure == ReportUploadFailure.CONNECTION ->
                        "Pending upload" to "Connection unavailable · Tap to retry"
                    else -> "Pending upload" to "Tap to retry"
                }
                val label = if (entry.isDraft) "Saved" else "Filed"
                ReportItem(
                    documentId = queue.documentId(entry),
                    issueType = entry.issue.ifEmpty { "Untitled report" },
                    location = entry.location,
                    description = entry.description,
                    status = status,
                    userEmail = email,
                    localId = entry.id,
                    date = entry.date.orEmpty(),
                    time = entry.time.orEmpty(),
                    actionHint = "$label ${reportDate(entry.savedAt)} · $action"
                )
            }
            val localIds = rows.map { it.documentId }.toSet()
            val items = rows + uploaded.filterNot { it.documentId in localIds }
            adapter.submitList(items)
            progress.isVisible = loading && items.isEmpty()
            empty.isVisible = !loading && items.isEmpty() && !notice.isVisible
        }

        adapter = ReportAdapter(showReporter = false) { item ->
            if (auth.currentUser?.uid != user.uid) return@ReportAdapter
            val id = item.localId
            if (id == null) {
                startActivity(Intent(this, ReportDetailActivity::class.java)
                    .putExtra("documentId", item.documentId))
            } else {
                val entry = queue.entry(id) ?: return@ReportAdapter
                if (entry.hasLocalActions) {
                    showLocalOptions(queue, entry)
                } else {
                    retry(entry, manual = true, onComplete = ::render)
                    render()
                }
            }
        }
        list.adapter = adapter
        notice.isVisible = false
        render()
        stopObservingQueue = queue.observe(::render)
        registration = FirebaseFirestore.getInstance().collection("reports")
            .whereEqualTo("userEmail", email)
            .addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
                loading = false
                notice.isVisible = error != null || snapshot?.metadata?.isFromCache == true
                notice.setText(if (error != null) R.string.reports_unavailable else R.string.reports_cached)
                uploaded = snapshot?.documents.orEmpty().reportItems()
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
        val builder = MaterialAlertDialogBuilder(this)
            .setTitle(if (rejected) "Upload rejected" else entry.issue.ifEmpty { "Draft report" })
            .setNegativeButton("Cancel", null)

        fun edit() {
            startActivity(Intent(this, SubmitReportActivity::class.java).putExtra("draftId", entry.id))
        }

        fun confirmDelete() {
            MaterialAlertDialogBuilder(this)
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
