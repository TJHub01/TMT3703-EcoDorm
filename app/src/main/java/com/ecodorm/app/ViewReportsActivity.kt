package com.ecodorm.app

import android.content.Intent
import android.content.res.ColorStateList
import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.widget.doAfterTextChanged
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.ecodorm.app.model.ReportItem
import com.ecodorm.app.ui.ReportAdapter
import com.ecodorm.app.ui.setupEdgeToEdge
import com.ecodorm.app.ui.todayLocalInUtcMillis
import com.google.android.material.chip.Chip
import com.google.android.material.datepicker.MaterialDatePicker
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.timepicker.MaterialTimePicker
import com.google.android.material.timepicker.TimeFormat
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class ViewReportsActivity : AppCompatActivity() {

    private sealed interface TimeFilter {
        data object None : TimeFilter
        data class Exact(val time: String) : TimeFilter
        data class Range(val label: String, val startMinutes: Int, val endMinutes: Int) : TimeFilter
    }

    private lateinit var adapter: ReportAdapter
    private lateinit var progressBar: View
    private lateinit var emptyState: View
    private lateinit var tvEmptyTitle: TextView
    private lateinit var tvEmptyBody: TextView

    private lateinit var etFilterLocation: EditText
    private lateinit var chipFilterDate: Chip
    private lateinit var chipFilterTime: Chip
    private lateinit var btnClearFilters: View

    private val allReports = mutableListOf<ReportItem>()
    private var locationQuery: String = ""
    private var selectedDate: String? = null
    private var selectedDateUtcMillis: Long = todayLocalInUtcMillis()
    private var timeFilter: TimeFilter = TimeFilter.None

    private val utcDateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_view_reports)
        setupEdgeToEdge(findViewById(R.id.rootViewReports))

        findViewById<View>(R.id.btnBack).setOnClickListener { finish() }

        progressBar = findViewById(R.id.progressBar)
        emptyState = findViewById(R.id.emptyState)
        tvEmptyTitle = findViewById(R.id.tvEmptyTitle)
        tvEmptyBody = findViewById(R.id.tvEmptyBody)

        etFilterLocation = findViewById(R.id.etFilterLocation)
        chipFilterDate = findViewById(R.id.chipFilterDate)
        chipFilterTime = findViewById(R.id.chipFilterTime)
        btnClearFilters = findViewById(R.id.btnClearFilters)

        val rvAllReports = findViewById<RecyclerView>(R.id.rvAllReports)
        adapter = ReportAdapter(showReporter = true) { selectedReport ->
            val intent = Intent(this, ReportDetailActivity::class.java).apply {
                putExtra("documentId", selectedReport.documentId)
                putExtra("issueType", selectedReport.issueType)
                putExtra("location", selectedReport.location)
                putExtra("date", selectedReport.date)
                putExtra("time", selectedReport.time)
                putExtra("description", selectedReport.description)
                putExtra("status", selectedReport.status)
                putExtra("userEmail", selectedReport.userEmail)
            }
            startActivity(intent)
        }
        rvAllReports.layoutManager = LinearLayoutManager(this)
        rvAllReports.adapter = adapter

        setupFilters()
    }

    override fun onResume() {
        super.onResume()
        loadAllReports()
    }

    private fun setupFilters() {
        etFilterLocation.doAfterTextChanged { text ->
            locationQuery = text?.toString()?.trim().orEmpty()
            applyFilters()
        }

        chipFilterDate.setOnClickListener { showDateFilterPicker() }
        chipFilterDate.setOnCloseIconClickListener {
            selectedDate = null
            updateFilterChipsUi()
            applyFilters()
        }

        chipFilterTime.setOnClickListener { showTimeFilterDialog() }
        chipFilterTime.setOnCloseIconClickListener {
            timeFilter = TimeFilter.None
            updateFilterChipsUi()
            applyFilters()
        }

        btnClearFilters.setOnClickListener {
            locationQuery = ""
            selectedDate = null
            timeFilter = TimeFilter.None
            etFilterLocation.setText("")
            updateFilterChipsUi()
            applyFilters()
        }
    }

    private fun showDateFilterPicker() {
        val picker = MaterialDatePicker.Builder.datePicker()
            .setTitleText(R.string.filter_date)
            .setSelection(selectedDateUtcMillis)
            .build()

        picker.addOnPositiveButtonClickListener { utcMillis ->
            selectedDateUtcMillis = utcMillis
            selectedDate = utcDateFormat.format(Date(utcMillis))
            updateFilterChipsUi()
            applyFilters()
        }
        picker.show(supportFragmentManager, "filter_date_picker")
    }

    private fun showTimeFilterDialog() {
        val options = arrayOf(
            getString(R.string.filter_time_exact),
            getString(R.string.filter_time_morning),
            getString(R.string.filter_time_afternoon),
            getString(R.string.filter_time_evening),
            getString(R.string.filter_time_night)
        )

        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.filter_time_dialog_title)
            .setItems(options) { _, which ->
                when (which) {
                    0 -> showExactTimePicker()
                    1 -> setTimeRangeFilter(getString(R.string.filter_time_morning), 6 * 60, 11 * 60 + 59)
                    2 -> setTimeRangeFilter(getString(R.string.filter_time_afternoon), 12 * 60, 17 * 60 + 59)
                    3 -> setTimeRangeFilter(getString(R.string.filter_time_evening), 18 * 60, 23 * 60 + 59)
                    4 -> setTimeRangeFilter(getString(R.string.filter_time_night), 0, 5 * 60 + 59)
                }
            }
            .show()
    }

    private fun showExactTimePicker() {
        val picker = MaterialTimePicker.Builder()
            .setTimeFormat(TimeFormat.CLOCK_24H)
            .setHour(12)
            .setMinute(0)
            .setTitleText(R.string.filter_time)
            .build()

        picker.addOnPositiveButtonClickListener {
            val formatted = String.format(Locale.US, "%02d:%02d", picker.hour, picker.minute)
            timeFilter = TimeFilter.Exact(formatted)
            updateFilterChipsUi()
            applyFilters()
        }
        picker.show(supportFragmentManager, "filter_time_picker")
    }

    private fun setTimeRangeFilter(label: String, startMinutes: Int, endMinutes: Int) {
        timeFilter = TimeFilter.Range(label, startMinutes, endMinutes)
        updateFilterChipsUi()
        applyFilters()
    }

    private fun updateFilterChipsUi() {
        styleFilterChip(
            chip = chipFilterDate,
            activeLabel = selectedDate,
            defaultTextRes = R.string.filter_date
        )

        val timeLabel = when (val filter = timeFilter) {
            TimeFilter.None -> null
            is TimeFilter.Exact -> filter.time
            is TimeFilter.Range -> filter.label.substringBefore(" (")
        }
        styleFilterChip(
            chip = chipFilterTime,
            activeLabel = timeLabel,
            defaultTextRes = R.string.filter_time
        )
    }

    private fun styleFilterChip(chip: Chip, activeLabel: String?, defaultTextRes: Int) {
        val isActive = !activeLabel.isNullOrBlank()
        chip.text = activeLabel ?: getString(defaultTextRes)
        chip.isCloseIconVisible = isActive

        val bgColor = ContextCompat.getColor(
            this,
            if (isActive) R.color.eco_accent_soft else R.color.eco_surface
        )
        val strokeColor = ContextCompat.getColor(
            this,
            if (isActive) R.color.eco_accent else R.color.eco_border
        )
        val textColor = ContextCompat.getColor(
            this,
            if (isActive) R.color.eco_accent else R.color.eco_text_primary
        )

        chip.chipBackgroundColor = ColorStateList.valueOf(bgColor)
        chip.chipStrokeColor = ColorStateList.valueOf(strokeColor)
        chip.setTextColor(textColor)
        chip.chipIconTint = ColorStateList.valueOf(textColor)
    }

    private fun loadAllReports() {
        if (allReports.isEmpty()) {
            progressBar.visibility = View.VISIBLE
        }
        emptyState.visibility = View.GONE

        FirebaseFirestore.getInstance()
            .collection("reports")
            .get()
            .addOnSuccessListener { documents ->
                progressBar.visibility = View.GONE
                allReports.clear()
                documents.mapTo(allReports) { document ->
                    ReportItem(
                        documentId = document.id,
                        issueType = document.getString("issueType") ?: "",
                        location = document.getString("location") ?: "",
                        description = document.getString("description") ?: "",
                        date = document.getString("date") ?: "",
                        time = document.getString("time") ?: "",
                        status = document.getString("status") ?: "",
                        userEmail = document.getString("userEmail") ?: ""
                    )
                }
                applyFilters()
            }
            .addOnFailureListener {
                progressBar.visibility = View.GONE
                if (allReports.isEmpty()) {
                    tvEmptyTitle.setText(R.string.empty_all_reports_title)
                    tvEmptyBody.setText(R.string.empty_all_reports_body)
                    emptyState.visibility = View.VISIBLE
                }
            }
    }

    private fun applyFilters() {
        val hasActiveFilters =
            locationQuery.isNotEmpty() || selectedDate != null || timeFilter != TimeFilter.None
        btnClearFilters.visibility = if (hasActiveFilters) View.VISIBLE else View.GONE

        val filtered = allReports.filter { report ->
            val matchesLocation = locationQuery.isEmpty() ||
                report.location.contains(locationQuery, ignoreCase = true)

            val matchesDate = selectedDate == null || report.date == selectedDate

            val matchesTime = when (val filter = timeFilter) {
                TimeFilter.None -> true
                is TimeFilter.Exact -> report.time == filter.time
                is TimeFilter.Range -> {
                    val minutes = parseTimeToMinutes(report.time)
                    minutes != null && minutes in filter.startMinutes..filter.endMinutes
                }
            }

            matchesLocation && matchesDate && matchesTime
        }

        adapter.submitList(filtered)

        if (filtered.isEmpty()) {
            if (hasActiveFilters && allReports.isNotEmpty()) {
                tvEmptyTitle.setText(R.string.empty_filtered_reports_title)
                tvEmptyBody.setText(R.string.empty_filtered_reports_body)
            } else {
                tvEmptyTitle.setText(R.string.empty_all_reports_title)
                tvEmptyBody.setText(R.string.empty_all_reports_body)
            }
            emptyState.visibility = View.VISIBLE
        } else {
            emptyState.visibility = View.GONE
        }
    }

    private fun parseTimeToMinutes(time: String): Int? {
        val parts = time.trim().split(":")
        if (parts.size != 2) return null
        val hour = parts[0].toIntOrNull() ?: return null
        val minute = parts[1].toIntOrNull() ?: return null
        if (hour !in 0..23 || minute !in 0..59) return null
        return hour * 60 + minute
    }
}
