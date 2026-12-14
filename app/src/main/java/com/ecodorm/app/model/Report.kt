package com.ecodorm.app.model

data class Report(
    val issueType: String = "",
    val location: String = "",
    val description: String = "",
    val date: String = "",
    val time: String = "",
    val status: String = "",
    val userEmail: String = ""
)
