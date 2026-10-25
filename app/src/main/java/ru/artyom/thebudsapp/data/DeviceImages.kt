package ru.artyom.thebudsapp.data

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.File
import java.io.InputStream

fun loadDeviceImage(file: File): Bitmap? {
    return loadDeviceImage { file.inputStream() }
}

fun loadDeviceImage(openStream: () -> InputStream?): Bitmap? {
    val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    openStream()?.use { BitmapFactory.decodeStream(it, null, options) }
    if (options.outWidth <= 0 || options.outHeight <= 0) return null
    // User images may be much larger than the popup; bound decoded memory usage.
    options.inSampleSize = 1
    while (options.outWidth / options.inSampleSize > 1024 || options.outHeight / options.inSampleSize > 1024) {
        options.inSampleSize *= 2
    }
    options.inJustDecodeBounds = false
    return openStream()?.use { BitmapFactory.decodeStream(it, null, options) }
}
