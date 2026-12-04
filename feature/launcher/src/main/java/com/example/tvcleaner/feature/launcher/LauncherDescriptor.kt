package com.example.tvcleaner.feature.launcher

data class LauncherDescriptor(
    val id: String,
    val name: String,
    val description: String,
    val packageName: String,
    val homeActivity: String,
    val settingsActivity: String = "",
    val version: String,
    val minimumSdk: Int = 26,
    val officialSource: String,
    val license: String,
    val bundledAssetFileName: String? = null,
    val isStock: Boolean = false,
    val supportsThemes: Boolean = false,
    val capabilities: List<String> = emptyList()
)
