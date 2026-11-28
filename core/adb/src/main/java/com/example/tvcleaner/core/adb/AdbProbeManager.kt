package com.example.tvcleaner.core.adb

import com.example.tvcleaner.core.catalog.CatalogParser
import com.example.tvcleaner.core.model.PackageItem

object AdbProbeManager {

    fun parsePackageListOutput(
        allOutput: String,
        systemOutput: String = "",
        disabledOutput: String = ""
    ): List<PackageItem> {
        val systemSet = parseRawPackageNames(systemOutput).toSet()
        val disabledSet = parseRawPackageNames(disabledOutput).toSet()

        return parseRawPackageNames(allOutput)
            .map { pkgName ->
                val isSystem = systemSet.contains(pkgName)
                val isEnabled = !disabledSet.contains(pkgName)
                CatalogParser.parsePackage(pkgName, isSystem = isSystem, isEnabled = isEnabled)
            }
            .toList()
    }

    private fun parseRawPackageNames(rawOutput: String): List<String> {
        return rawOutput.lineSequence()
            .map { it.trim() }
            .filter { it.startsWith("package:") }
            .map { it.removePrefix("package:") }
            .filter { it.isNotBlank() }
            .toList()
    }
}
