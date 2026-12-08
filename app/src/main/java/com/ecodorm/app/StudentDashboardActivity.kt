package com.ecodorm.app

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth

class StudentDashboardActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_student_dashboard)

        val btnSubmitReport = findViewById<Button>(R.id.btnSubmitReport)
        val btnLogout = findViewById<Button>(R.id.btnLogout)
        val btnMyReports = findViewById<Button>(R.id.btnMyReports)

        btnLogout.setOnClickListener {
            FirebaseAuth.getInstance().signOut()

            startActivity(
                Intent(this, LoginActivity::class.java)
            )

            finish()
        }

        btnSubmitReport.setOnClickListener {
            startActivity(
                Intent(this, SubmitReportActivity::class.java)
            )
        }

        btnMyReports.setOnClickListener {
            startActivity(
                Intent(this, MyReportsActivity::class.java)
            )
        }

    }
}