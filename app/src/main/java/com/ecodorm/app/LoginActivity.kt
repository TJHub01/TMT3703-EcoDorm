package com.ecodorm.app

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.ecodorm.app.ui.setupEdgeToEdge
import com.google.firebase.auth.FirebaseAuth

class LoginActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)
        setupEdgeToEdge(findViewById(R.id.rootLogin))

        auth = FirebaseAuth.getInstance()

        val etEmail = findViewById<EditText>(R.id.etEmail)
        val etPassword = findViewById<EditText>(R.id.etPassword)
        val tvError = findViewById<TextView>(R.id.tvLoginError)
        val btnLogin = findViewById<Button>(R.id.btnLogin)

        fun attemptLogin() {
            val email = etEmail.text.toString().trim()
            val password = etPassword.text.toString().trim()

            if (email.isEmpty() || password.isEmpty()) {
                tvError.setText(R.string.error_empty_credentials)
                tvError.visibility = View.VISIBLE
                return
            }

            tvError.visibility = View.GONE
            btnLogin.isEnabled = false
            btnLogin.setText(R.string.signing_in)

            auth.signInWithEmailAndPassword(email, password)
                .addOnSuccessListener {
                    val destination = if (email == "felo@ecodorm.com") {
                        FeloDashboardActivity::class.java
                    } else {
                        StudentDashboardActivity::class.java
                    }
                    startActivity(Intent(this, destination))
                    finish()
                }
                .addOnFailureListener { e ->
                    btnLogin.isEnabled = true
                    btnLogin.setText(R.string.sign_in)
                    tvError.text = e.localizedMessage ?: "Sign in failed. Please check your credentials."
                    tvError.visibility = View.VISIBLE
                }
        }

        etPassword.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                attemptLogin()
                true
            } else {
                false
            }
        }

        btnLogin.setOnClickListener { attemptLogin() }
    }
}
