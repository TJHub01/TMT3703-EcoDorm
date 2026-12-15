package com.ecodorm.app.model

data class ReportItem(
    val documentId: String,
    val issueType: String,
    val location: String,
    val description: String,
    val date: String = "",
    val time: String = "",
    val status: String,
    val userEmail: String,
    val localId: String? = null,
    val actionHint: String = "",
    val submittedAt: Long? = null
)
