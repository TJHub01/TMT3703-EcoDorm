package com.ecodorm.app

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.ecodorm.app.model.ReportItem
import com.ecodorm.app.ui.ReportAdapter
import com.ecodorm.app.ui.setupEdgeToEdge
import com.google.firebase.firestore.FirebaseFirestore

class ViewReportsActivity : AppCompatActivity() {

    private lateinit var adapter: ReportAdapter
    private lateinit var progressBar: View
    private lateinit var emptyState: View

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_view_reports)
        setupEdgeToEdge(findViewById(R.id.rootViewReports))

        findViewById<View>(R.id.btnBack).setOnClickListener { finish() }

        progressBar = findViewById(R.id.progressBar)
        emptyState = findViewById(R.id.emptyState)

        val rvAllReports = findViewById<RecyclerView>(R.id.rvAllReports)
        adapter = ReportAdapter(showReporter = true) { selectedReport ->
            val intent = Intent(this, ReportDetailActivity::class.java).apply {
                putExtra("documentId", selectedReport.documentId)
                putExtra("issueType", selectedReport.issueType)
                putExtra("location", selectedReport.location)
                putExtra("description", selectedReport.description)
                putExtra("status", selectedReport.status)
                putExtra("userEmail", selectedReport.userEmail)
            }
            startActivity(intent)
        }
        rvAllReports.layoutManager = LinearLayoutManager(this)
        rvAllReports.adapter = adapter
    }

    override fun onResume() {
        super.onResume()
        loadAllReports()
    }

    private fun loadAllReports() {
        if (adapter.itemCount == 0) {
            progressBar.visibility = View.VISIBLE
        }
        emptyState.visibility = View.GONE

        FirebaseFirestore.getInstance()
            .collection("reports")
            .get()
            .addOnSuccessListener { documents ->
                progressBar.visibility = View.GONE
                val reportList = documents.map { document ->
                    ReportItem(
                        documentId = document.id,
                        issueType = document.getString("issueType") ?: "",
                        location = document.getString("location") ?: "",
                        description = document.getString("description") ?: "",
                        status = document.getString("status") ?: "",
                        userEmail = document.getString("userEmail") ?: ""
                    )
                }
                adapter.submitList(reportList)
                emptyState.visibility = if (reportList.isEmpty()) View.VISIBLE else View.GONE
            }
            .addOnFailureListener {
                progressBar.visibility = View.GONE
                if (adapter.itemCount == 0) {
                    emptyState.visibility = View.VISIBLE
                }
            }
    }
}
