package com.ecodorm.app

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.ecodorm.app.ui.setupEdgeToEdge
import com.google.firebase.FirebaseNetworkException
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
            if (!btnLogin.isEnabled) return
            val email = etEmail.text.toString().trim()
            val password = etPassword.text.toString()

            if (email.isEmpty() || password.isEmpty()) {
                tvError.setText(R.string.error_empty_credentials)
                tvError.visibility = View.VISIBLE
                return
            }

            if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                tvError.setText(R.string.invalid_email)
                tvError.visibility = View.VISIBLE
                return
            }
            tvError.visibility = View.GONE
            btnLogin.isEnabled = false
            btnLogin.setText(R.string.signing_in)

            auth.signInWithEmailAndPassword(email, password)
                .addOnSuccessListener {
                    if (isDestroyed || isFinishing) return@addOnSuccessListener
                    startActivity(Intent(this, MainActivity::class.java))
                    finish()
                }
                .addOnFailureListener { e ->
                    btnLogin.isEnabled = true
                    btnLogin.setText(R.string.sign_in)
                    tvError.setText(if (e is FirebaseNetworkException) R.string.login_network_error else R.string.login_failed)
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
