package com.example.tvcleaner.core.operations

import com.example.tvcleaner.core.model.PackageItem
import java.util.regex.Pattern

object SafetyPolicy {

    private val CORE_RE = Pattern.compile(
        "^(android|android\\.ext\\.(services|shared)|com\\.(google\\.)?android\\.sdksandbox|com\\.android\\.location\\.fused|com\\.android\\.systemui|com\\.android\\.shell|com\\.android\\.phone|com\\.android\\.settings|com\\.android\\.tv\\.settings|com\\.(google\\.)?android\\.(permissioncontroller|packageinstaller|ext\\.services|ext\\.shared|modulemetadata)|com\\.google\\.android\\.overlay\\.modules.*|com\\.android\\.providers\\..*|com\\.cltv\\.mal|com\\.mediatek\\.(tis|tv\\.service|tv\\.agent))$"
    )

    private val CORE_OK = Pattern.compile(
        "^com\\.android\\.providers\\.(calendar|contacts|userdictionary|blockednumber)$"
    )

    private val PROTECTED_LAUNCHERS = setOf(
        "com.google.android.tv.launcher",
        "com.google.android.tvlauncher",
        "com.google.android.apps.tv.launcherx",
        "com.google.android.leanbacklauncher",
        "com.mitv.tvhome",
        "com.droidlogic.mboxlauncher",
        "com.gathin.tvhome"
    )

    private val NOT_LAUNCHERS = setOf(
        "com.google.android.tungsten.setupwraith",
        "com.android.tv.settings",
        "com.android.settings",
        "com.android.provision"
    )

    fun isProtected(packageName: String): Boolean {
        if (PROTECTED_LAUNCHERS.contains(packageName) || NOT_LAUNCHERS.contains(packageName)) {
            return true
        }
        if (CORE_OK.matcher(packageName).matches()) {
            return false
        }
        return CORE_RE.matcher(packageName).matches()
    }

    fun isProtectedPackage(item: PackageItem): Boolean {
        return isProtected(item.packageName)
    }
}
