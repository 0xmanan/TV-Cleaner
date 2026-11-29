package com.example.tvcleaner.feature.launcher

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.ByteArrayOutputStream

object WallpaperProcessor {

    fun processWallpaperTo16By9Jpeg(
        imageBytes: ByteArray,
        targetWidth: Int = 1280,
        targetHeight: Int = 720,
        quality: Int = 85
    ): ByteArray {
        val original = BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size)
            ?: throw IllegalArgumentException("Failed to decode image bitmap")

        val origWidth = original.width
        val origHeight = original.height

        val targetAspect = 16.0f / 9.0f
        val origAspect = origWidth.toFloat() / origHeight.toFloat()

        val cropWidth: Int
        val cropHeight: Int

        if (origAspect > targetAspect) {
            cropHeight = origHeight
            cropWidth = (origHeight * targetAspect).toInt()
        } else {
            cropWidth = origWidth
            cropHeight = (origWidth / targetAspect).toInt()
        }

        val cropX = (origWidth - cropWidth) / 2
        val cropY = (origHeight - cropHeight) / 2

        val cropped = Bitmap.createBitmap(original, cropX, cropY, cropWidth, cropHeight)
        val scaled = Bitmap.createScaledBitmap(cropped, targetWidth, targetHeight, true)

        val output = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, quality, output)

        if (cropped != original) cropped.recycle()
        scaled.recycle()
        original.recycle()

        return output.toByteArray()
    }
}
