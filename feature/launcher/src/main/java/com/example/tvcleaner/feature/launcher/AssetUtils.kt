package com.example.tvcleaner.feature.launcher

import android.content.Context
import java.io.File
import java.io.FileOutputStream

object AssetUtils {
    fun extractAssetToCache(context: Context, assetPath: String): Result<File> {
        return try {
            val fileName = assetPath.substringAfterLast('/')
            val cacheFile = File(context.cacheDir, "extracted_$fileName")
            context.assets.open(assetPath).use { input ->
                FileOutputStream(cacheFile).use { output ->
                    input.copyTo(output)
                }
            }
            Result.success(cacheFile)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
