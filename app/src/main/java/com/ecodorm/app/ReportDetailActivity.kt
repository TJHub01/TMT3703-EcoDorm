package com.ecodorm.app

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration

class ReportDetailActivity : AppCompatActivity() {
    private var deleteDialog: AlertDialog? = null
    private var registration: ListenerRegistration? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_report_detail)
    }

    override fun onStart() {
        super.onStart()
        val id = intent.getStringExtra("documentId")
        if (id.isNullOrBlank() || id.contains('/') || FirebaseAuth.getInstance().currentUser?.email != FELO_EMAIL) {
            finish()
            return
        }

        val progress = findViewById<Button>(R.id.btnInProgress)
        val done = findViewById<Button>(R.id.btnDone)
        val delete = findViewById<Button>(R.id.btnDelete)
        val issue = findViewById<TextView>(R.id.tvIssueType)
        val location = findViewById<TextView>(R.id.tvLocation)
        val description = findViewById<TextView>(R.id.tvDescription)
        val statusView = findViewById<TextView>(R.id.tvStatus)
        val reportedAt = findViewById<TextView>(R.id.tvCreatedAt)
        val uploadedAt = findViewById<TextView>(R.id.tvUploadedAt)
        val photoName = findViewById<TextView>(R.id.tvPhotoName)
        val placeholder = findViewById<View>(R.id.reportPhotoPlaceholder)
        val firestore = FirebaseFirestore.getInstance()
        val report = firestore.collection("reports").document(id)
        var status: String? = null
        var place = ""
        var saving = false
        var exists = false

        fun updateControls() {
            progress.isEnabled = exists && !saving && status == "Pending"
            done.isEnabled = exists && !saving && status == "In Progress"
            delete.isEnabled = exists && !saving
        }

        fun mutate(expected: String?, next: String?) {
            if (!exists || saving || FirebaseAuth.getInstance().currentUser?.email != FELO_EMAIL) return
            saving = true
            updateControls()
            firestore.runTransaction<Void> { transaction ->
                val current = transaction.get(report)
                check(current.exists())
                if (next == null) {
                    transaction.delete(report)
                } else {
                    check(current.getString("status") == expected)
                    transaction.update(report, "status", next)
                }
                null
            }.addOnCompleteListener(this) { result ->
                saving = false
                updateControls()
                if (!result.isSuccessful) {
                    Toast.makeText(this, "Could not save the change. Check the connection and try again.",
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
            deleteDialog = AlertDialog.Builder(this)
                .setTitle("Delete report?")
                .setMessage(if (place.isBlank()) "This permanently removes the report."
                    else "The report for $place will be permanently removed.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete") { _, _ -> mutate(null, null) }
                .show()
        }

        issue.text = "Loading report…"
        updateControls()
        registration = report.addSnapshotListener { snapshot, error ->
            exists = snapshot?.exists() == true
            if (!exists || snapshot == null) {
                issue.text = when {
                    error != null -> "Could not load report."
                    snapshot?.metadata?.isFromCache == true -> "Report is unavailable offline."
                    else -> "Report unavailable."
                }
                status = null
                place = ""
                listOf(location, description, statusView, reportedAt, uploadedAt, photoName).forEach {
                    it.text = ""
                }
                photoName.visibility = View.GONE
                uploadedAt.visibility = View.GONE
                placeholder.visibility = View.GONE
            } else {
                status = snapshot.getString("status")
                place = snapshot.getString("location").orEmpty()
                issue.text = snapshot.getString("issueType").orEmpty()
                location.text = "Location: $place"
                description.text = "Description: ${snapshot.getString("description").orEmpty()}"
                statusView.text = "Status: ${status.orEmpty()}"
                val hasReportedTime = snapshot.get("reportedAt") is Timestamp
                reportedAt.text = getString(
                    if (hasReportedTime) R.string.reported_at else R.string.submitted_at,
                    reportDate(snapshot.reportTime())
                )
                val received = (snapshot.get("createdAt") as? Timestamp)?.toDate()?.time
                uploadedAt.visibility = if (hasReportedTime && received != null) View.VISIBLE else View.GONE
                uploadedAt.text = getString(R.string.uploaded_at, reportDate(received))

                val attachment = (snapshot.get("photoName") as? String)
                    ?.takeIf { snapshot.get("photoPlaceholder") == PHOTO_PLACEHOLDER }
                photoName.text = attachment?.let { getString(R.string.demo_photo_attachment, it) }
                photoName.visibility = if (attachment == null) View.GONE else View.VISIBLE
                placeholder.visibility = photoName.visibility
            }
            updateControls()
        }
    }

    override fun onStop() {
        deleteDialog?.dismiss()
        deleteDialog = null
        registration?.remove()
        registration = null
        super.onStop()
    }
}
