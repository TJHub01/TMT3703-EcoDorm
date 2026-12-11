package com.ecodorm.app

import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import java.text.DateFormat

class ReportDetailActivity : AppCompatActivity() {
    private var registration: ListenerRegistration? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_report_detail)
    }

    override fun onStart() {
        super.onStart()
        val id = intent.getStringExtra("documentId")
        if (id.isNullOrBlank() || FirebaseAuth.getInstance().currentUser?.email != FELO_EMAIL) {
            finish()
            return
        }

        val progress = findViewById<Button>(R.id.btnInProgress)
        val done = findViewById<Button>(R.id.btnDone)
        val delete = findViewById<Button>(R.id.btnDelete)
        val issue = findViewById<TextView>(R.id.tvIssueType)
        val firestore = FirebaseFirestore.getInstance()
        val report = firestore.collection("reports").document(id)
        var status: String? = null
        var saving = false
        var exists = false

        fun updateControls() {
            progress.isEnabled = exists && !saving && status == "Pending"
            done.isEnabled = exists && !saving && status == "In Progress"
            delete.isEnabled = exists && !saving
        }

        fun mutate(expected: String?, next: String?) {
            if (saving || FirebaseAuth.getInstance().currentUser?.email != FELO_EMAIL) return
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
            AlertDialog.Builder(this)
                .setTitle("Delete report?")
                .setMessage("This permanently removes the report.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete") { _, _ -> mutate(null, null) }
                .show()
        }

        issue.text = "Loading report…"
        updateControls()
        registration = report.addSnapshotListener { snapshot, error ->
            exists = snapshot?.exists() == true
            if (!exists || snapshot == null) {
                issue.text = if (error != null) "Could not load report." else "Report unavailable."
            } else {
                status = snapshot.getString("status")
                issue.text = snapshot.getString("issueType").orEmpty()
                findViewById<TextView>(R.id.tvLocation).text = "Location: ${snapshot.getString("location").orEmpty()}"
                findViewById<TextView>(R.id.tvDescription).text = "Description: ${snapshot.getString("description").orEmpty()}"
                findViewById<TextView>(R.id.tvStatus).text = "Status: ${status.orEmpty()}"
                val date = snapshot.getTimestamp("createdAt")?.toDate()
                    ?.let(DateFormat.getDateTimeInstance()::format) ?: "Date unavailable"
                findViewById<TextView>(R.id.tvCreatedAt).text = "Submitted: $date"
            }
            updateControls()
        }
    }

    override fun onStop() {
        registration?.remove()
        registration = null
        super.onStop()
    }
}
