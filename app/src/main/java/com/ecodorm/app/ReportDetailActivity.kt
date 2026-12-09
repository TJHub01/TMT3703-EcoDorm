package com.ecodorm.app

import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.firestore.FirebaseFirestore

class ReportDetailActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_report_detail)

        val tvIssueType = findViewById<TextView>(R.id.tvIssueType)
        val tvLocation = findViewById<TextView>(R.id.tvLocation)
        val tvDescription = findViewById<TextView>(R.id.tvDescription)
        val tvStatus = findViewById<TextView>(R.id.tvStatus)

        val btnInProgress =
            findViewById<Button>(R.id.btnInProgress)

        val btnDone =
            findViewById<Button>(R.id.btnDone)

        val btnDelete =
            findViewById<Button>(R.id.btnDelete)

        val documentId =
            intent.getStringExtra("documentId") ?: ""

        tvIssueType.text =
            intent.getStringExtra("issueType")

        tvLocation.text =
            "Location: " +
                    intent.getStringExtra("location")

        tvDescription.text =
            "Description: " +
                    intent.getStringExtra("description")

        tvStatus.text =
            "Status: " +
                    intent.getStringExtra("status")

        btnInProgress.setOnClickListener {

            FirebaseFirestore.getInstance()
                .collection("reports")
                .document(documentId)
                .update("status", "In Progress")
                .addOnSuccessListener {

                    tvStatus.text =
                        "Status: In Progress"

                    Toast.makeText(
                        this,
                        "Status updated",
                        Toast.LENGTH_SHORT
                    ).show()
                }
        }

        btnDone.setOnClickListener {

            FirebaseFirestore.getInstance()
                .collection("reports")
                .document(documentId)
                .update("status", "Done")
                .addOnSuccessListener {

                    tvStatus.text =
                        "Status: Done"

                    Toast.makeText(
                        this,
                        "Status updated",
                        Toast.LENGTH_SHORT
                    ).show()
                }
        }

        btnDelete.setOnClickListener {

            FirebaseFirestore.getInstance()
                .collection("reports")
                .document(documentId)
                .delete()
                .addOnSuccessListener {

                    Toast.makeText(
                        this,
                        "Report deleted",
                        Toast.LENGTH_SHORT
                    ).show()

                    finish()
                }
        }

    }
}