package com.ecodorm.app

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.ecodorm.app.ui.setupEdgeToEdge
import com.google.firebase.auth.FirebaseAuth

class StudentDashboardActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_student_dashboard)
        setupEdgeToEdge(findViewById(R.id.rootStudentDashboard))

        val tvUserEmail = findViewById<TextView>(R.id.tvUserEmail)
        val btnSubmitReport = findViewById<View>(R.id.btnSubmitReport)
        val btnMyReports = findViewById<View>(R.id.btnMyReports)
        val btnLogout = findViewById<Button>(R.id.btnLogout)

        tvUserEmail.text = FirebaseAuth.getInstance().currentUser?.email.orEmpty()

        btnLogout.setOnClickListener {
            FirebaseAuth.getInstance().signOut()
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }

        btnSubmitReport.setOnClickListener {
            startActivity(Intent(this, SubmitReportActivity::class.java))
        }

        btnMyReports.setOnClickListener {
            startActivity(Intent(this, MyReportsActivity::class.java))
        }
    }
}
