package com.ecodorm.app

import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.ListView
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class MyReportsActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_my_reports)

        val lvReports = findViewById<ListView>(R.id.lvReports)

        val firestore = FirebaseFirestore.getInstance()

        val currentUserEmail =
            FirebaseAuth.getInstance().currentUser?.email

        firestore.collection("reports")
            .whereEqualTo("userEmail", currentUserEmail)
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

                    reportList.add(
                        """
                        Issue: $issueType
                        Location: $location
                        Status: $status
                        """.trimIndent()
                    )
                }

                val adapter = ArrayAdapter(
                    this,
                    android.R.layout.simple_list_item_1,
                    reportList
                )

                lvReports.adapter = adapter
            }
    }
}