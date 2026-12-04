package com.example.tvcleaner.feature.launcher

data class AddonItem(
    val name: String,
    val packageName: String,
    val title: String,
    val description: String,
    val version: String,
    val category: String,
    val isInstalled: Boolean = false,
    val isAvailable: Boolean = true
)
