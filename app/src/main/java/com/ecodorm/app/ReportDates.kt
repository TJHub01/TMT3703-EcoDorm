package com.ecodorm.app

import com.ecodorm.app.model.ReportItem
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import java.text.DateFormat
import java.text.ParsePosition
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal fun DocumentSnapshot.reportTime(): Long? =
    (get("reportedAt") as? Timestamp)?.toDate()?.time
        ?: (get("createdAt") as? Timestamp)?.toDate()?.time

internal fun reportDate(time: Long?): String =
    time?.let { DateFormat.getDateTimeInstance().format(Date(it)) } ?: "Date unavailable"

internal fun localDate(time: Long): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(time))

internal fun localTime(time: Long): String =
    SimpleDateFormat("HH:mm", Locale.US).format(Date(time))

internal fun validIncident(date: String, time: String, now: Long): Boolean {
    val format = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
    format.isLenient = false
    val text = "$date $time"
    val parsed = format.parse(text, ParsePosition(0)) ?: return false
    return format.format(parsed) == text && parsed.time <= now
}

internal fun DocumentSnapshot.toReportItem(): ReportItem {
    val filed = reportTime()
    val incidentDate = (get("date") as? String).orEmpty()
    val incidentTime = (get("time") as? String).orEmpty()
    return ReportItem(
        documentId = id,
        issueType = (get("issueType") as? String).orEmpty(),
        location = (get("location") as? String).orEmpty(),
        description = (get("description") as? String).orEmpty(),
        status = (get("status") as? String).orEmpty(),
        userEmail = (get("userEmail") as? String).orEmpty(),
        date = incidentDate.ifBlank { filed?.let(::localDate).orEmpty() },
        time = incidentTime.ifBlank { filed?.let(::localTime).orEmpty() },
        submittedAt = filed
    )
}

internal fun List<DocumentSnapshot>.reportItems(): List<ReportItem> =
    map { it.toReportItem() }.sortedWith(
        compareByDescending<ReportItem> { it.date }
            .thenByDescending { it.time }
            .thenByDescending { it.submittedAt }
    )
