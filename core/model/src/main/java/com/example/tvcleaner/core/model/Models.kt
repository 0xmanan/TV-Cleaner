package com.example.tvcleaner.core.model

import kotlinx.serialization.Serializable

@Serializable
data class DeviceInfo(
    val id: String,
    val manufacturer: String,
    val model: String,
    val sdk: Int,
    val androidVersion: String,
    val firmware: String,
    val endpoint: String
)

@Serializable
data class PackageItem(
    val packageName: String,
    val label: String,
    val isSystem: Boolean,
    val isEnabled: Boolean,
    val category: String,
    val recommendation: PackageAction,
    val description: String = "",
    val cleanupReason: String = "",
    val riskAssessment: String = ""
)

@Serializable
enum class PackageAction {
    KEEP, DISABLE, PROTECTED, UNKNOWN
}
