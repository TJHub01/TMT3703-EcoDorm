package com.ecodorm.app

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val destination = when (FirebaseAuth.getInstance().currentUser?.email) {
            null -> LoginActivity::class.java
            FELO_EMAIL -> FeloDashboardActivity::class.java
            else -> StudentDashboardActivity::class.java
        }
        startActivity(Intent(this, destination))
        finish()
    }
}
