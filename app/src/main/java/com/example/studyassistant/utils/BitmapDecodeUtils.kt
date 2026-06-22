package com.example.studyassistant.utils

import android.graphics.Bitmap
import android.graphics.BitmapFactory

object BitmapDecodeUtils {
    fun decodeSampledBitmap(bytes: ByteArray, maxSizePx: Int = 1600): Bitmap? {
        if (bytes.isEmpty()) return null

        val bounds = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)

        val largestSide = maxOf(bounds.outWidth, bounds.outHeight)
        if (largestSide <= 0) return null

        var sampleSize = 1
        while (largestSide / sampleSize > maxSizePx) {
            sampleSize *= 2
        }

        val options = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
        }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
    }
}
