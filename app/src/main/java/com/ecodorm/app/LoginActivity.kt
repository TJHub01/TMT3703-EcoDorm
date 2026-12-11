package com.ecodorm.app

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.FirebaseNetworkException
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
            val password = etPassword.text.toString()
            etEmail.error = if (Patterns.EMAIL_ADDRESS.matcher(email).matches()) null else "Enter a valid email address."
            etPassword.error = if (password.isEmpty()) "Enter your password." else null
            if (etEmail.error != null) {
                etEmail.requestFocus()
                return@setOnClickListener
            }
            if (etPassword.error != null) {
                etPassword.requestFocus()
                return@setOnClickListener
            }

            btnLogin.isEnabled = false
            auth.signInWithEmailAndPassword(email, password).addOnCompleteListener { result ->
                if (isFinishing || isDestroyed) return@addOnCompleteListener
                btnLogin.isEnabled = true
                if (result.isSuccessful) {
                    startActivity(Intent(this, MainActivity::class.java))
                    finish()
                } else {
                    val message = if (result.exception is FirebaseNetworkException) {
                        "Could not connect. Check your internet connection."
                    } else {
                        "Could not sign in. Check your email and password."
                    }
                    Toast.makeText(this, message, Toast.LENGTH_LONG).show()
                }
            }
        }
    }
}
