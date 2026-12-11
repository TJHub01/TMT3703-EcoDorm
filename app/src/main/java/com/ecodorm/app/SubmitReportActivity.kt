package com.ecodorm.app

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.Spinner
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.firebase.auth.FirebaseAuth

class SubmitReportActivity : AppCompatActivity() {
    private val camera = registerForActivityResult(ActivityResultContracts.TakePicturePreview()) { photo ->
        if (photo != null) {
            findViewById<ImageView>(R.id.imgPreview).apply {
                setImageBitmap(photo)
                visibility = View.VISIBLE
            }
        }
    }
    private val permission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) openCamera() else message("Camera permission denied. You can still submit a report.")
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_submit_report)
        val user = FirebaseAuth.getInstance().currentUser
        val email = user?.email
        if (user == null || email == null || email == FELO_EMAIL) {
            finish()
            return
        }

        val issues = findViewById<Spinner>(R.id.spIssueType)
        val location = findViewById<EditText>(R.id.etLocation)
        val description = findViewById<EditText>(R.id.etDescription)
        val submit = findViewById<Button>(R.id.btnSubmit)
        val queue = PendingReports(this, user.uid)
        issues.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item,
            listOf("Light Left On", "Air Conditioner Left On", "Other")).apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }

        findViewById<Button>(R.id.btnTakePhoto).setOnClickListener {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED) {
                openCamera()
            } else {
                permission.launch(Manifest.permission.CAMERA)
            }
        }

        submit.setOnClickListener {
            val place = location.text.toString().trim()
            val details = description.text.toString().trim()
            location.error = if (place.isEmpty()) "Enter a location" else null
            description.error = if (details.isEmpty()) "Enter a description" else null
            if (place.isEmpty() || details.isEmpty()) return@setOnClickListener

            submit.isEnabled = false
            val entry = queue.save(issues.selectedItem.toString(), place, details)
            if (entry == null) {
                message("Could not save the report on this device.")
                submit.isEnabled = true
                return@setOnClickListener
            }
            queue.upload(entry, email)
            message("Report saved. Check My Reports for upload status.")
            finish()
        }
    }

    private fun openCamera() {
        try {
            camera.launch(null)
        } catch (_: ActivityNotFoundException) {
            message("No camera app is available on this device.")
        }
    }

    private fun message(text: String) = Toast.makeText(this, text, Toast.LENGTH_LONG).show()
}
