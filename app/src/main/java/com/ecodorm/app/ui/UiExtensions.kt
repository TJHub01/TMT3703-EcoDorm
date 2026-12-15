package com.ecodorm.app.ui

import android.content.res.ColorStateList
import android.view.View
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import com.ecodorm.app.R
import java.util.Calendar
import java.util.TimeZone

/**
 * Returns today's local calendar date represented as UTC midnight milliseconds
 * for initializing MaterialDatePicker consistently across time zones.
 */
fun todayLocalInUtcMillis(): Long {
    val local = Calendar.getInstance()
    return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        clear()
        set(local.get(Calendar.YEAR), local.get(Calendar.MONTH), local.get(Calendar.DAY_OF_MONTH))
    }.timeInMillis
}

/**
 * Enables edge-to-edge display and pads [rootView] to respect system bars and the IME.
 */
fun AppCompatActivity.setupEdgeToEdge(rootView: View) {
    enableEdgeToEdge()
    val baseLeft = rootView.paddingLeft
    val baseTop = rootView.paddingTop
    val baseRight = rootView.paddingRight
    val baseBottom = rootView.paddingBottom

    ViewCompat.setOnApplyWindowInsetsListener(rootView) { view, windowInsets ->
        val insets = windowInsets.getInsets(
            WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime()
        )
        view.updatePadding(
            left = baseLeft + insets.left,
            top = baseTop + insets.top,
            right = baseRight + insets.right,
            bottom = baseBottom + insets.bottom
        )
        windowInsets
    }
}

/**
 * Formats a status TextView as a subtle pill badge matching the report status.
 */
fun TextView.bindStatusPill(status: String) {
    val label = status.ifBlank { "Pending" }
    text = label

    val (bgColorRes, textColorRes) = when (label.lowercase()) {
        "rejected" -> R.color.status_danger_bg to R.color.status_danger_text
        "draft" -> R.color.eco_border to R.color.eco_text_primary
        "uploading", "in progress" -> R.color.status_progress_bg to R.color.status_progress_text
        "done" -> R.color.status_done_bg to R.color.status_done_text
        else -> R.color.status_pending_bg to R.color.status_pending_text
    }

    val context = context
    backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(context, bgColorRes))
    setTextColor(ContextCompat.getColor(context, textColorRes))
}
