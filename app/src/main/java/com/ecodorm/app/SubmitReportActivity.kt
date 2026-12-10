package com.ecodorm.app

import android.os.Bundle
import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.provider.MediaStore
import android.widget.ImageView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.Spinner
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import android.Manifest
import android.content.pm.PackageManager
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

class SubmitReportActivity : AppCompatActivity() {

    private lateinit var firestore: FirebaseFirestore
    private val CAMERA_REQUEST_CODE = 100
    private val CAMERA_PERMISSION_CODE = 101

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_submit_report)




        firestore = FirebaseFirestore.getInstance()

        val spIssueType = findViewById<Spinner>(R.id.spIssueType)
        val etLocation = findViewById<EditText>(R.id.etLocation)
        val etDescription = findViewById<EditText>(R.id.etDescription)
        val btnSubmit = findViewById<Button>(R.id.btnSubmit)

        val btnTakePhoto =
            findViewById<Button>(R.id.btnTakePhoto)

        val imgPreview =
            findViewById<ImageView>(R.id.imgPreview)

        val issueTypes = arrayOf(
            "Light Left On",
            "Air Conditioner Left On",
            "Other"
        )

        val adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            issueTypes
        )

        adapter.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item
        )

        spIssueType.adapter = adapter

        btnTakePhoto.setOnClickListener {

            if (
                ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.CAMERA
                )
                == PackageManager.PERMISSION_GRANTED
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

            val issueType = spIssueType.selectedItem.toString()
            val location = etLocation.text.toString().trim()
            val description = etDescription.text.toString().trim()

            if (location.isEmpty() || description.isEmpty()) {
                Toast.makeText(
                    this,
                    "Please complete all fields",
                    Toast.LENGTH_SHORT
                ).show()

                return@setOnClickListener
            }

            val report = hashMapOf(
                "issueType" to issueType,
                "location" to location,
                "description" to description,
                "status" to "Pending",
                "userEmail" to FirebaseAuth
                    .getInstance()
                    .currentUser?.email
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

            imgPreview.setImageBitmap(
                imageBitmap
            )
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