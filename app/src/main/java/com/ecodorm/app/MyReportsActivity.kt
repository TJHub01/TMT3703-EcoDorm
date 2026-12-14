package com.ecodorm.app

import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.ecodorm.app.model.ReportItem
import com.ecodorm.app.ui.ReportAdapter
import com.ecodorm.app.ui.setupEdgeToEdge
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class MyReportsActivity : AppCompatActivity() {

    private lateinit var adapter: ReportAdapter
    private lateinit var progressBar: View
    private lateinit var emptyState: View

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_my_reports)
        setupEdgeToEdge(findViewById(R.id.rootMyReports))

        findViewById<View>(R.id.btnBack).setOnClickListener { finish() }

        progressBar = findViewById(R.id.progressBar)
        emptyState = findViewById(R.id.emptyState)

        val rvReports = findViewById<RecyclerView>(R.id.rvReports)
        adapter = ReportAdapter(showReporter = false)
        rvReports.layoutManager = LinearLayoutManager(this)
        rvReports.adapter = adapter

        loadMyReports()
    }

    private fun loadMyReports() {
        val currentUserEmail = FirebaseAuth.getInstance().currentUser?.email
        progressBar.visibility = View.VISIBLE
        emptyState.visibility = View.GONE

        FirebaseFirestore.getInstance()
            .collection("reports")
            .whereEqualTo("userEmail", currentUserEmail)
            .get()
            .addOnSuccessListener { documents ->
                progressBar.visibility = View.GONE
                val reportList = documents.map { document ->
                    ReportItem(
                        documentId = document.id,
                        issueType = document.getString("issueType") ?: "",
                        location = document.getString("location") ?: "",
                        description = document.getString("description") ?: "",
                        date = document.getString("date") ?: "",
                        time = document.getString("time") ?: "",
                        status = document.getString("status") ?: "",
                        userEmail = document.getString("userEmail") ?: ""
                    )
                }
                adapter.submitList(reportList)
                emptyState.visibility = if (reportList.isEmpty()) View.VISIBLE else View.GONE
            }
            .addOnFailureListener {
                progressBar.visibility = View.GONE
                emptyState.visibility = View.VISIBLE
            }
    }
}
