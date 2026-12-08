package com.ecodorm.app

import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.ListView
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.firestore.FirebaseFirestore

class ViewReportsActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_view_reports)

        val lvAllReports =
            findViewById<ListView>(R.id.lvAllReports)

        FirebaseFirestore.getInstance()
            .collection("reports")
            .get()
            .addOnSuccessListener { documents ->

                val reportList = mutableListOf<String>()

                for (document in documents) {

                    val issueType =
                        document.getString("issueType")

                    val location =
                        document.getString("location")

                    val status =
                        document.getString("status")

                    val userEmail =
                        document.getString("userEmail")

                    reportList.add(
                        """
                        Issue: $issueType
                        Location: $location
                        Status: $status
                        User: $userEmail
                        """.trimIndent()
                    )
                }

                val adapter = ArrayAdapter(
                    this,
                    android.R.layout.simple_list_item_1,
                    reportList
                )

                lvAllReports.adapter = adapter
            }
    }
}