package com.example.tvcleaner.core.operations

import com.example.tvcleaner.core.model.PackageAction
import com.example.tvcleaner.core.model.PackageItem

object SafetyPolicy {
    private val protectedPrefixes = listOf(
        "com.google.android.tvrecommendations",
        "com.google.android.leanback",
        "android",
        "com.android.settings",
        "com.google.android.tungsten.setupwizard"
    )

    fun isSafeToDisable(item: PackageItem): Boolean {
        if (!item.isSystem) return true
        if (item.recommendation == PackageAction.PROTECTED) return false
        if (protectedPrefixes.any { item.packageName.startsWith(it) }) return false
        return item.recommendation == PackageAction.DISABLE
    }
}
