package com.ecodorm.app

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.provider.MediaStore
import android.widget.ImageView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.google.android.material.card.MaterialCardView
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.ecodorm.app.ui.setupEdgeToEdge
import com.ecodorm.app.ui.todayLocalInUtcMillis
import com.google.android.material.datepicker.MaterialDatePicker
import com.google.android.material.timepicker.MaterialTimePicker
import com.google.android.material.timepicker.TimeFormat
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class SubmitReportActivity : AppCompatActivity() {

    private lateinit var firestore: FirebaseFirestore
    private val CAMERA_REQUEST_CODE = 100
    private val CAMERA_PERMISSION_CODE = 101

    private val localDateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val utcDateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }
    private val timeFormat = SimpleDateFormat("HH:mm", Locale.US)

    private var selectedDateUtcMillis: Long = todayLocalInUtcMillis()
    private var selectedHour: Int = 0
    private var selectedMinute: Int = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_submit_report)
        setupEdgeToEdge(findViewById(R.id.rootSubmitReport))

        firestore = FirebaseFirestore.getInstance()

        val btnBack = findViewById<View>(R.id.btnBack)
        val spIssueType = findViewById<AutoCompleteTextView>(R.id.spIssueType)
        val etLocation = findViewById<EditText>(R.id.etLocation)
        val etDate = findViewById<EditText>(R.id.etDate)
        val etTime = findViewById<EditText>(R.id.etTime)
        val etDescription = findViewById<EditText>(R.id.etDescription)
        val btnTakePhoto =
            findViewById<Button>(R.id.btnTakePhoto)

        val imgPreview =
            findViewById<ImageView>(R.id.imgPreview)

        val cardPhotoPreview =
            findViewById<MaterialCardView>(R.id.cardPhotoPreview)
        val btnSubmit = findViewById<Button>(R.id.btnSubmit)

        btnBack.setOnClickListener { finish() }

        val issueTypes = arrayOf(
            "Light Left On",
            "Air Conditioner Left On",
            "Other"
        )

        val adapter = ArrayAdapter(
            this,
            android.R.layout.simple_list_item_1,
            issueTypes
        )
        spIssueType.setAdapter(adapter)
        spIssueType.setText(issueTypes.first(), false)

        val now = Calendar.getInstance()
        selectedHour = now.get(Calendar.HOUR_OF_DAY)
        selectedMinute = now.get(Calendar.MINUTE)
        etDate.setText(localDateFormat.format(now.time))
        etTime.setText(timeFormat.format(now.time))

        etDate.setOnClickListener {
            val datePicker = MaterialDatePicker.Builder.datePicker()
                .setTitleText(R.string.date_hint)
                .setSelection(selectedDateUtcMillis)
                .build()

            datePicker.addOnPositiveButtonClickListener { utcMillis ->
                selectedDateUtcMillis = utcMillis
                etDate.setText(utcDateFormat.format(Date(utcMillis)))
            }
            datePicker.show(supportFragmentManager, "report_date_picker")
        }

        etTime.setOnClickListener {
            val timePicker = MaterialTimePicker.Builder()
                .setTimeFormat(TimeFormat.CLOCK_24H)
                .setHour(selectedHour)
                .setMinute(selectedMinute)
                .setTitleText(R.string.time_hint)
                .build()

            timePicker.addOnPositiveButtonClickListener {
                selectedHour = timePicker.hour
                selectedMinute = timePicker.minute
                etTime.setText(String.format(Locale.US, "%02d:%02d", selectedHour, selectedMinute))
            }
            timePicker.show(supportFragmentManager, "report_time_picker")
        }

        btnTakePhoto.setOnClickListener {

            if (
                ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.CAMERA
                ) == PackageManager.PERMISSION_GRANTED
            ) {

                val cameraIntent =
                    Intent(MediaStore.ACTION_IMAGE_CAPTURE)

                startActivityForResult(
                    cameraIntent,
                    CAMERA_REQUEST_CODE
                )

            } else {

                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(Manifest.permission.CAMERA),
                    CAMERA_PERMISSION_CODE
                )
            }
        }

        btnSubmit.setOnClickListener {
            val issueType = spIssueType.text.toString().ifBlank { issueTypes.first() }
            val location = etLocation.text.toString().trim()
            val date = etDate.text.toString().trim()
            val time = etTime.text.toString().trim()
            val description = etDescription.text.toString().trim()

            if (location.isEmpty() || date.isEmpty() || time.isEmpty() || description.isEmpty()) {
                Toast.makeText(
                    this,
                    "Please complete all fields",
                    Toast.LENGTH_SHORT
                ).show()
                return@setOnClickListener
            }

            btnSubmit.isEnabled = false

            val report = hashMapOf(
                "issueType" to issueType,
                "location" to location,
                "date" to date,
                "time" to time,
                "description" to description,
                "status" to "Pending",
                "userEmail" to FirebaseAuth.getInstance().currentUser?.email
            )

            firestore.collection("reports")
                .add(report)
                .addOnSuccessListener {
                    Toast.makeText(
                        this,
                        "Report submitted successfully",
                        Toast.LENGTH_SHORT
                    ).show()
                    finish()
                }
                .addOnFailureListener {
                    btnSubmit.isEnabled = true
                    Toast.makeText(
                        this,
                        "Failed to submit report",
                        Toast.LENGTH_SHORT
                    ).show()
                }
        }
    }

    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?
    ) {
        super.onActivityResult(
            requestCode,
            resultCode,
            data
        )

        if (
            requestCode == CAMERA_REQUEST_CODE &&
            resultCode == Activity.RESULT_OK
        ) {

            val imageBitmap =
                data?.extras?.get("data") as Bitmap

            val imgPreview =
                findViewById<ImageView>(R.id.imgPreview)

            val cardPhotoPreview =
                findViewById<MaterialCardView>(R.id.cardPhotoPreview)

            imgPreview.setImageBitmap(
                imageBitmap
            )

            cardPhotoPreview.visibility =
                View.VISIBLE
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(
            requestCode,
            permissions,
            grantResults
        )

        if (
            requestCode == CAMERA_PERMISSION_CODE &&
            grantResults.isNotEmpty() &&
            grantResults[0] == PackageManager.PERMISSION_GRANTED
        ) {

            val cameraIntent =
                Intent(MediaStore.ACTION_IMAGE_CAPTURE)

            startActivityForResult(
                cameraIntent,
                CAMERA_REQUEST_CODE
            )
        }
    }
}
