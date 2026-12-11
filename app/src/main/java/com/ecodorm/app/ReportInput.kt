package com.ecodorm.app

internal object ReportInput {
    val issues = listOf("Light Left On", "Air Conditioner Left On", "Other")
    const val locationLimit = 100
    const val descriptionLimit = 1000

    fun validLocation(value: String): Boolean = value.trim().length in 3..locationLimit
    fun validDescription(value: String): Boolean = value.trim().length in 10..descriptionLimit
}
