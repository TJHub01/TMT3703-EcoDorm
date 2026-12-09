package com.ecodorm.app

import android.content.Intent
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.ListView
import androidx.appcompat.app.AppCompatActivity
import com.ecodorm.app.model.ReportItem
import com.google.firebase.firestore.FirebaseFirestore

class ViewReportsActivity : AppCompatActivity() {

    private val reports = mutableListOf<ReportItem>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_view_reports)

        val lvAllReports =
            findViewById<ListView>(R.id.lvAllReports)

        FirebaseFirestore.getInstance()
            .collection("reports")
            .get()
            .addOnSuccessListener { documents ->

                val displayList = mutableListOf<String>()

                reports.clear()

                for (document in documents) {

                    val report = ReportItem(
                        documentId = document.id,
                        issueType = document.getString("issueType") ?: "",
                        location = document.getString("location") ?: "",
                        description = document.getString("description") ?: "",
                        status = document.getString("status") ?: "",
                        userEmail = document.getString("userEmail") ?: ""
                    )

                    reports.add(report)

                    displayList.add(
                        """
Issue: ${report.issueType}
Location: ${report.location}
Status: ${report.status}
User: ${report.userEmail}
                        """.trimIndent()
                    )
                }

                val adapter = ArrayAdapter(
                    this,
                    android.R.layout.simple_list_item_1,
                    displayList
                )

                lvAllReports.adapter = adapter

                lvAllReports.setOnItemClickListener { _, _, position, _ ->

                    val selectedReport = reports[position]

                    val intent = Intent(
                        this,
                        ReportDetailActivity::class.java
                    )

                    intent.putExtra(
                        "documentId",
                        selectedReport.documentId
                    )

                    intent.putExtra(
                        "issueType",
                        selectedReport.issueType
                    )

                    intent.putExtra(
                        "location",
                        selectedReport.location
                    )

                    intent.putExtra(
                        "description",
                        selectedReport.description
                    )

                    intent.putExtra(
                        "status",
                        selectedReport.status
                    )

                    startActivity(intent)
                }
            }
    }
}