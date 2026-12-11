package com.ecodorm.app

import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.ListView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import java.text.DateFormat

class MyReportsActivity : AppCompatActivity() {
    private var registration: ListenerRegistration? = null
    private var stopObservingQueue: (() -> Unit)? = null
    private val retrying = mutableSetOf<String>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_my_reports)
    }

    override fun onStart() {
        super.onStart()
        val user = FirebaseAuth.getInstance().currentUser
        val email = user?.email
        if (user == null || email == null || email == FELO_EMAIL) {
            finish()
            return
        }
        val queue = PendingReports(this, user.uid)
        val list = findViewById<ListView>(R.id.lvReports)
        val empty = findViewById<TextView>(R.id.reportMessage)
        list.emptyView = empty
        var uploaded = emptyList<DocumentSnapshot>()
        var state = "Loading reports…"

        fun render() {
            val pending = queue.entries()
            empty.text = state
            val rows = pending.map {
                val action = if (it.id in retrying) "Retrying…" else "Tap to retry"
                "${it.issue}\n${it.location}\nPending Upload · $action"
            }
            val queuedIds = pending.map { "${user.uid}_${it.id}" }.toSet()
            val uploadedRows = uploaded.filterNot { it.id in queuedIds }.map {
                val date = it.getTimestamp("createdAt")?.toDate()
                    ?.let(DateFormat.getDateTimeInstance()::format) ?: "Date unavailable"
                "${it.getString("issueType").orEmpty()}\n${it.getString("location").orEmpty()}\n${it.getString("status").orEmpty()} · $date"
            }
            list.adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, rows + uploadedRows)
            list.setOnItemClickListener { _, _, position, _ ->
                val entry = pending.getOrNull(position) ?: return@setOnItemClickListener
                if (FirebaseAuth.getInstance().currentUser?.uid != user.uid ||
                    !retrying.add(entry.id)) return@setOnItemClickListener
                render()
                queue.upload(entry, email).addOnCompleteListener(this) { result ->
                    retrying.remove(entry.id)
                    if (!isFinishing && !isDestroyed) {
                        render()
                        Toast.makeText(this,
                            if (result.isSuccessful) "Report uploaded."
                            else "Upload failed. Your report is still saved here.",
                            Toast.LENGTH_LONG).show()
                    }
                }
            }
        }

        render()
        stopObservingQueue = queue.observe(::render)
        registration = FirebaseFirestore.getInstance().collection("reports")
            .whereEqualTo("userEmail", email)
            .addSnapshotListener { snapshot, error ->
                state = when {
                    error != null -> "Could not load uploaded reports. Reopen this screen to retry."
                    snapshot?.metadata?.isFromCache == true -> "No reports saved in the cache."
                    else -> "No reports yet. Submit an energy report from your dashboard."
                }
                uploaded = snapshot?.documents.orEmpty()
                    .sortedByDescending { it.getTimestamp("createdAt") }
                render()
            }
    }

    override fun onStop() {
        retrying.clear()
        stopObservingQueue?.invoke()
        stopObservingQueue = null
        registration?.remove()
        registration = null
        super.onStop()
    }
}
