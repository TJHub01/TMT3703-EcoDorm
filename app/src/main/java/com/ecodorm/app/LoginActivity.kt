package com.ecodorm.app

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth

class LoginActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)
        auth = FirebaseAuth.getInstance()

        val etEmail = findViewById<EditText>(R.id.etEmail)
        val etPassword = findViewById<EditText>(R.id.etPassword)
        val btnLogin = findViewById<Button>(R.id.btnLogin)

        btnLogin.setOnClickListener {

            val email = etEmail.text.toString().trim()
            val password = etPassword.text.toString().trim()

            if (email.isEmpty() || password.isEmpty()) {
                Toast.makeText(
                    this,
                    "Please enter email and password",
                    Toast.LENGTH_SHORT
                ).show()
                return@setOnClickListener
            }

            auth.signInWithEmailAndPassword(email, password)
                .addOnSuccessListener {

                    if (auth.currentUser?.email == FELO_EMAIL) {
                        startActivity(
                            Intent(
                                this,
                                FeloDashboardActivity::class.java
                            )
                        )
                    } else {
                        startActivity(
                            Intent(
                                this,
                                StudentDashboardActivity::class.java
                            )
                        )
                    }

                    finish()
                }
                .addOnFailureListener {
                    Toast.makeText(
                        this,
                        "Login failed",
                        Toast.LENGTH_SHORT
                    ).show()
                }
        }

    }
}