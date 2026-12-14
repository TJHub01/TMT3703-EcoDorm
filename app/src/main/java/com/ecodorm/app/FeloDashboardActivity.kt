package com.ecodorm.app

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.ecodorm.app.ui.setupEdgeToEdge
import com.google.firebase.auth.FirebaseAuth

class FeloDashboardActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_felo_dashboard)
        setupEdgeToEdge(findViewById(R.id.rootFeloDashboard))

        val tvUserEmail = findViewById<TextView>(R.id.tvUserEmail)
        val btnViewReports = findViewById<View>(R.id.btnViewReports)
        val btnLogout = findViewById<Button>(R.id.btnLogout)

        tvUserEmail.text = FirebaseAuth.getInstance().currentUser?.email.orEmpty()

        btnLogout.setOnClickListener {
            FirebaseAuth.getInstance().signOut()
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }

        btnViewReports.setOnClickListener {
            startActivity(Intent(this, ViewReportsActivity::class.java))
        }
    }
}
