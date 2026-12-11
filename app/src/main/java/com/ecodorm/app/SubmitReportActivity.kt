package com.ecodorm.app

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.google.firebase.auth.FirebaseAuth
import java.io.IOException

class SubmitReportActivity : AppCompatActivity() {
    private val photos by lazy { ReportPhoto(this) }
    private var capturing: String? = null
    private var previewName: String? = null
    private var photoName: String? = null

    private val camera = registerForActivityResult(ActivityResultContracts.TakePicture()) { captured ->
        val name = capturing ?: return@registerForActivityResult
        capturing = null
        val preview = if (captured) photos.preview(name) else null
        if (preview == null) {
            photos.delete(name)
            if (captured) message("Use a readable JPEG no larger than 20 MB. Try taking the photo again.")
        } else {
            photos.delete(previewName)
            previewName = name
            photoName = name
            showPhoto(preview)
        }
    }
    private val permission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) openCamera() else message("Camera permission denied. You can still submit a report.")
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_submit_report)
        val auth = FirebaseAuth.getInstance()
        val user = auth.currentUser
        val email = user?.email
        if (user == null || email == null || email == FELO_EMAIL) {
            finish()
            return
        }

        val queue = PendingReports(this, user.uid)
        val draftId = intent.getStringExtra("draftId")
        val draft = draftId?.let(queue::entry)
        if (draftId != null && draft?.canEdit != true) {
            message("This report is no longer available to edit.")
            finish()
            return
        }

        val issues = findViewById<Spinner>(R.id.spIssueType)
        val issueError = findViewById<TextView>(R.id.issueError)
        val location = findViewById<EditText>(R.id.etLocation)
        val description = findViewById<EditText>(R.id.etDescription)
        val submit = findViewById<Button>(R.id.btnSubmit)
        val saveDraft = findViewById<Button>(R.id.btnSaveDraft)
        issues.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item,
            listOf("Select issue type") + ReportInput.issues).apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }
        if (savedInstanceState == null) {
            if (draft != null) {
                issues.setSelection(ReportInput.issues.indexOf(draft.issue) + 1)
                location.setText(draft.location)
                description.setText(draft.description)
            }
            photoName = draft?.photoName
        } else {
            photoName = savedInstanceState.getString("photoName")
            previewName = savedInstanceState.getString("previewName")
            capturing = savedInstanceState.getString("capturing")
        }
        showPhoto()

        findViewById<Button>(R.id.btnTakePhoto).setOnClickListener {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED) {
                openCamera()
            } else {
                permission.launch(Manifest.permission.CAMERA)
            }
        }
        findViewById<Button>(R.id.btnRemovePhoto).setOnClickListener {
            photos.delete(previewName)
            previewName = null
            photoName = null
            showPhoto()
        }

        fun save(asDraft: Boolean) {
            if (auth.currentUser?.uid != user.uid) {
                finish()
                return
            }
            val issue = ReportInput.issues.getOrNull(issues.selectedItemPosition - 1).orEmpty()
            val place = location.text.toString().trim()
            val details = description.text.toString().trim()
            issueError.visibility = if (!asDraft && issue.isEmpty()) View.VISIBLE else View.GONE
            location.error = when {
                place.length > ReportInput.locationLimit -> "Use at most 100 characters."
                !asDraft && !ReportInput.validLocation(place) -> "Enter a location of at least 3 characters."
                else -> null
            }
            description.error = when {
                details.length > ReportInput.descriptionLimit -> "Use at most 1,000 characters."
                !asDraft && !ReportInput.validDescription(details) -> "Enter at least 10 characters describing the issue."
                else -> null
            }
            if (issueError.visibility == View.VISIBLE) {
                issues.requestFocus()
                return
            }
            if (location.error != null) {
                location.requestFocus()
                return
            }
            if (description.error != null) {
                description.requestFocus()
                return
            }
            if (asDraft && issue.isEmpty() && place.isEmpty() && details.isEmpty() && photoName == null) {
                location.error = "Add some report details before saving a draft."
                location.requestFocus()
                return
            }

            submit.isEnabled = false
            saveDraft.isEnabled = false
            val entry = queue.save(issue, place, details, photoName, asDraft, draftId)
            if (entry == null) {
                message("Could not save the report on this device.")
                submit.isEnabled = true
                saveDraft.isEnabled = true
                return
            }
            if (!asDraft) queue.upload(entry, email)
            message(if (asDraft) "Draft saved in My Reports." else "Report saved. Check My Reports for upload status.")
            finish()
        }

        saveDraft.setOnClickListener { save(asDraft = true) }
        submit.setOnClickListener { save(asDraft = false) }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString("photoName", photoName)
        outState.putString("previewName", previewName)
        outState.putString("capturing", capturing)
        super.onSaveInstanceState(outState)
    }

    override fun onDestroy() {
        if (isFinishing) {
            photos.delete(previewName)
            photos.delete(capturing)
        }
        super.onDestroy()
    }

    private fun showPhoto(preview: Bitmap? = previewName?.let(photos::preview)) {
        findViewById<ImageView>(R.id.imgPreview).apply {
            setImageBitmap(preview)
            visibility = if (preview == null) View.GONE else View.VISIBLE
        }
        val name = photoName
        findViewById<TextView>(R.id.photoAttachment).apply {
            text = name?.let { getString(R.string.validated_demo_photo_attachment, it) }
            visibility = if (name == null) View.GONE else View.VISIBLE
        }
        findViewById<Button>(R.id.btnRemovePhoto).visibility =
            if (name == null) View.GONE else View.VISIBLE
    }

    private fun openCamera() {
        if (capturing != null) return
        try {
            val file = photos.create()
            capturing = file.name
            camera.launch(FileProvider.getUriForFile(this, "$packageName.report-photos", file))
        } catch (_: ActivityNotFoundException) {
            cancelCapture("No camera app is available on this device.")
        } catch (_: IOException) {
            cancelCapture("Could not prepare the photo on this device.")
        } catch (_: SecurityException) {
            cancelCapture("Could not open the camera. Check camera permissions.")
        }
    }

    private fun cancelCapture(reason: String) {
        photos.delete(capturing)
        capturing = null
        message(reason)
    }

    private fun message(text: String) = Toast.makeText(this, text, Toast.LENGTH_LONG).show()
}
