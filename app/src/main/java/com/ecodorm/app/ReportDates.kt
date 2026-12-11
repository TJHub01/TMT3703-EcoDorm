package com.ecodorm.app

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import java.text.DateFormat
import java.util.Date

internal fun DocumentSnapshot.reportTime(): Long? =
    (get("reportedAt") as? Timestamp)?.toDate()?.time
        ?: (get("createdAt") as? Timestamp)?.toDate()?.time

internal fun reportDate(time: Long?): String =
    time?.let { DateFormat.getDateTimeInstance().format(Date(it)) } ?: "Date unavailable"
