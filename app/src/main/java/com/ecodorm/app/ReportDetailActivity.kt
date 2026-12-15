package com.ecodorm.app

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import com.ecodorm.app.ui.bindStatusPill
import com.ecodorm.app.ui.setupEdgeToEdge
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.MetadataChanges

class ReportDetailActivity : AppCompatActivity() {
    private var registration: ListenerRegistration? = null
    private var deleteDialog: AlertDialog? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_report_detail)
        setupEdgeToEdge(findViewById(R.id.rootReportDetail))
        findViewById<View>(R.id.btnBack).setOnClickListener { finish() }
    }

    override fun onStart() {
        super.onStart()
        val auth = FirebaseAuth.getInstance()
        val email = auth.currentUser?.email
        val id = intent.getStringExtra("documentId")
        if (email == null || id.isNullOrBlank() || '/' in id) {
            finish()
            return
        }

        val felo = email == FELO_EMAIL
        val firestore = FirebaseFirestore.getInstance()
        val report = firestore.collection("reports").document(id)
        val content = findViewById<View>(R.id.detailContent)
        val message = findViewById<TextView>(R.id.detailMessage)
        val progress = findViewById<Button>(R.id.btnInProgress)
        val done = findViewById<Button>(R.id.btnDone)
        val delete = findViewById<Button>(R.id.btnDelete)
        var status: String? = null
        var saving = false

        fun updateControls() {
            val actionable = felo && status in listOf("Pending", "In Progress")
            findViewById<View>(R.id.updateTitle).isVisible = actionable
            findViewById<View>(R.id.statusActions).isVisible = actionable
            progress.isVisible = felo && status == "Pending"
            done.isVisible = felo && status == "In Progress"
            delete.isVisible = felo
            for (button in listOf(progress, done, delete)) {
                button.isEnabled = !saving && content.isVisible && felo
            }
        }

        fun mutate(expected: String?, next: String?) {
            if (saving || !content.isVisible || !felo || auth.currentUser?.email != FELO_EMAIL) return
            saving = true
            updateControls()
            firestore.runTransaction<Void> { transaction ->
                val current = transaction.get(report)
                check(current.exists() && current.get("status") == expected)
                if (next == null) transaction.delete(report)
                else transaction.update(report, "status", next)
                null
            }.addOnCompleteListener(this) { result ->
                saving = false
                updateControls()
                if (!result.isSuccessful) {
                    Toast.makeText(this, "Could not save. Check the connection and current status.",
                        Toast.LENGTH_LONG).show()
                } else if (next == null) {
                    finish()
                }
            }
        }

        progress.setOnClickListener { mutate("Pending", "In Progress") }
        done.setOnClickListener { mutate("In Progress", "Done") }
        delete.setOnClickListener {
            if (deleteDialog?.isShowing == true) return@setOnClickListener
            val expected = status
            deleteDialog = MaterialAlertDialogBuilder(this)
                .setTitle(R.string.delete_confirm_title)
                .setMessage(R.string.delete_confirm_message)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.delete) { _, _ -> mutate(expected, null) }
                .show()
        }

        content.isVisible = false
        message.isVisible = true
        message.text = "Loading report…"
        registration = report.addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
            val allowed = snapshot?.exists() == true && auth.currentUser?.email == email &&
                (felo || snapshot.get("userEmail") == email)
            content.isVisible = allowed
            message.isVisible = !allowed || snapshot.metadata.isFromCache
            message.setText(when {
                error != null -> R.string.reports_retry
                allowed -> R.string.reports_cached
                else -> R.string.reports_error
            })
            if (allowed) {
                status = snapshot.get("status") as? String
                display(snapshot, felo)
            } else {
                deleteDialog?.dismiss()
            }
            updateControls()
        }
    }

    private fun display(snapshot: DocumentSnapshot, felo: Boolean) {
        val item = snapshot.toReportItem()
        findViewById<TextView>(R.id.tvIssueType).text = item.issueType.ifBlank { "Energy report" }
        findViewById<TextView>(R.id.tvLocation).text = item.location
        findViewById<TextView>(R.id.tvDescription).text = item.description
        findViewById<TextView>(R.id.tvStatus).bindStatusPill(item.status)
        findViewById<TextView>(R.id.tvDateTime).text = listOf(item.date, item.time)
            .filter { it.isNotBlank() }.joinToString(" · ").ifEmpty { "Date unavailable" }
        findViewById<View>(R.id.layoutReporter).isVisible = felo && item.userEmail.isNotBlank()
        findViewById<TextView>(R.id.tvReporter).text = item.userEmail
        val filed = snapshot.get("reportedAt") as? Timestamp
        val uploaded = snapshot.get("createdAt") as? Timestamp
        findViewById<TextView>(R.id.tvCreatedAt).apply {
            isVisible = filed != null
            text = getString(R.string.reported_at, reportDate(filed?.toDate()?.time))
        }
        findViewById<TextView>(R.id.tvUploadedAt).apply {
            isVisible = uploaded != null
            text = getString(R.string.uploaded_at, reportDate(uploaded?.toDate()?.time))
        }
        val name = snapshot.get("photoName") as? String
        findViewById<TextView>(R.id.tvPhotoName).apply {
            isVisible = name != null && snapshot.get("photoPlaceholder") == PHOTO_PLACEHOLDER
            text = name?.let { getString(R.string.demo_photo_attachment, it) }
        }
    }

    override fun onStop() {
        deleteDialog?.dismiss()
        registration?.remove()
        super.onStop()
    }
}
