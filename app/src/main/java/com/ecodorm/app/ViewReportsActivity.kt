package com.ecodorm.app

import android.content.Intent
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.ListView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import java.text.DateFormat

class ViewReportsActivity : AppCompatActivity() {
    private var registration: ListenerRegistration? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_view_reports)
    }

    override fun onStart() {
        super.onStart()
        if (FirebaseAuth.getInstance().currentUser?.email != FELO_EMAIL) {
            finish()
            return
        }
        val list = findViewById<ListView>(R.id.lvAllReports)
        val empty = findViewById<TextView>(R.id.reportMessage)
        list.emptyView = empty
        empty.text = "Loading reports…"

        registration = FirebaseFirestore.getInstance().collection("reports")
            .addSnapshotListener { snapshot, error ->
                val reports = snapshot?.documents.orEmpty().sortedByDescending {
                    it.getTimestamp("createdAt")
                }
                fun date(position: Int) = reports[position].getTimestamp("createdAt")?.toDate()
                    ?.let(DateFormat.getDateTimeInstance()::format) ?: "Date unavailable"
                empty.text = when {
                    error != null -> "Could not load reports. Reopen this screen to retry."
                    snapshot?.metadata?.isFromCache == true -> "No reports saved in the cache."
                    else -> "No energy reports have been submitted yet."
                }
                val rows = reports.mapIndexed { index, report ->
                    "${report.getString("issueType").orEmpty()}\n${report.getString("location").orEmpty()}\n${report.getString("status").orEmpty()} · ${date(index)}"
                }
                list.adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, rows)
                list.setOnItemClickListener { _, _, position, _ ->
                    val report = reports[position]
                    startActivity(Intent(this, ReportDetailActivity::class.java).apply {
                        putExtra("documentId", report.id)
                    })
                }
            }
    }

    override fun onStop() {
        registration?.remove()
        registration = null
        super.onStop()
    }
}
