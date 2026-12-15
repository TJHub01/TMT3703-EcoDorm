package com.ecodorm.app

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.ecodorm.app.ui.bindStatusPill
import com.ecodorm.app.ui.setupEdgeToEdge
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.firebase.firestore.FirebaseFirestore

class ReportDetailActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_report_detail)
        setupEdgeToEdge(findViewById(R.id.rootReportDetail))

        findViewById<View>(R.id.btnBack).setOnClickListener { finish() }

        val tvIssueType = findViewById<TextView>(R.id.tvIssueType)
        val tvLocation = findViewById<TextView>(R.id.tvLocation)
        val tvDateTime = findViewById<TextView>(R.id.tvDateTime)
        val tvDescription = findViewById<TextView>(R.id.tvDescription)
        val tvStatus = findViewById<TextView>(R.id.tvStatus)
        val layoutReporter = findViewById<View>(R.id.layoutReporter)
        val tvReporter = findViewById<TextView>(R.id.tvReporter)

        val btnInProgress = findViewById<Button>(R.id.btnInProgress)
        val btnDone = findViewById<Button>(R.id.btnDone)
        val btnDelete = findViewById<Button>(R.id.btnDelete)

        val documentId = intent.getStringExtra("documentId") ?: ""
        val issueType = intent.getStringExtra("issueType").orEmpty()
        val location = intent.getStringExtra("location").orEmpty()
        val date = intent.getStringExtra("date").orEmpty()
        val time = intent.getStringExtra("time").orEmpty()
        val description = intent.getStringExtra("description").orEmpty()
        val status = intent.getStringExtra("status").orEmpty()
        val userEmail = intent.getStringExtra("userEmail").orEmpty()

        tvIssueType.text = issueType.ifBlank { "Energy Report" }
        tvLocation.text = location.ifBlank { "-" }
        val dateTimeLabel = listOf(date, time).filter { it.isNotBlank() }.joinToString(" · ")
        tvDateTime.text = dateTimeLabel.ifBlank { "-" }
        tvDescription.text = description.ifBlank { "-" }
        tvStatus.bindStatusPill(status)

        if (userEmail.isNotBlank()) {
            tvReporter.text = userEmail
            layoutReporter.visibility = View.VISIBLE
        }

        val firestore = FirebaseFirestore.getInstance()

        fun updateStatus(newStatus: String) {
            firestore.collection("reports")
                .document(documentId)
                .update("status", newStatus)
                .addOnSuccessListener {
                    tvStatus.bindStatusPill(newStatus)
                    Toast.makeText(this, "Status updated", Toast.LENGTH_SHORT).show()
                }
                .addOnFailureListener {
                    Toast.makeText(this, "Failed to update status", Toast.LENGTH_SHORT).show()
                }
        }

        btnInProgress.setOnClickListener { updateStatus("In Progress") }
        btnDone.setOnClickListener { updateStatus("Done") }

        btnDelete.setOnClickListener {
            MaterialAlertDialogBuilder(this)
                .setTitle(R.string.delete_confirm_title)
                .setMessage(R.string.delete_confirm_message)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.delete) { _, _ ->
                    firestore.collection("reports")
                        .document(documentId)
                        .delete()
                        .addOnSuccessListener {
                            Toast.makeText(this, "Report deleted", Toast.LENGTH_SHORT).show()
                            finish()
                        }
                        .addOnFailureListener {
                            Toast.makeText(this, "Failed to delete report", Toast.LENGTH_SHORT).show()
                        }
                }
                .show()
        }
    }
}
