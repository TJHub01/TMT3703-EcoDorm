package com.ecodorm.app

import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.ecodorm.app.ui.setupEdgeToEdge
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class SubmitReportActivity : AppCompatActivity() {

    private lateinit var firestore: FirebaseFirestore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_submit_report)
        setupEdgeToEdge(findViewById(R.id.rootSubmitReport))

        firestore = FirebaseFirestore.getInstance()

        val btnBack = findViewById<View>(R.id.btnBack)
        val spIssueType = findViewById<AutoCompleteTextView>(R.id.spIssueType)
        val etLocation = findViewById<EditText>(R.id.etLocation)
        val etDescription = findViewById<EditText>(R.id.etDescription)
        val btnSubmit = findViewById<Button>(R.id.btnSubmit)

        btnBack.setOnClickListener { finish() }

        val issueTypes = arrayOf(
            "Light Left On",
            "Air Conditioner Left On",
            "Other"
        )

        val adapter = ArrayAdapter(
            this,
            android.R.layout.simple_list_item_1,
            issueTypes
        )
        spIssueType.setAdapter(adapter)
        spIssueType.setText(issueTypes.first(), false)

        btnSubmit.setOnClickListener {
            val issueType = spIssueType.text.toString().ifBlank { issueTypes.first() }
            val location = etLocation.text.toString().trim()
            val description = etDescription.text.toString().trim()

            if (location.isEmpty() || description.isEmpty()) {
                Toast.makeText(
                    this,
                    "Please complete all fields",
                    Toast.LENGTH_SHORT
                ).show()
                return@setOnClickListener
            }

            btnSubmit.isEnabled = false

            val report = hashMapOf(
                "issueType" to issueType,
                "location" to location,
                "description" to description,
                "status" to "Pending",
                "userEmail" to FirebaseAuth.getInstance().currentUser?.email
            )

            firestore.collection("reports")
                .add(report)
                .addOnSuccessListener {
                    Toast.makeText(
                        this,
                        "Report submitted successfully",
                        Toast.LENGTH_SHORT
                    ).show()
                    finish()
                }
                .addOnFailureListener {
                    btnSubmit.isEnabled = true
                    Toast.makeText(
                        this,
                        "Failed to submit report",
                        Toast.LENGTH_SHORT
                    ).show()
                }
        }
    }
}
