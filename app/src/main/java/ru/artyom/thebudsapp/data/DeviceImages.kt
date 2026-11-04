package ru.artyom.thebudsapp.data

import android.content.ContentResolver
import android.content.Context
import android.graphics.ImageDecoder
import android.graphics.drawable.Drawable
import android.net.Uri
import java.io.File

fun loadDeviceImage(file: File): Drawable {
    return loadDeviceImage(ImageDecoder.createSource(file))
}

fun loadDeviceImage(context: Context, uri: Uri): Drawable {
    val resourceId = if (
        uri.scheme == ContentResolver.SCHEME_ANDROID_RESOURCE && uri.authority == context.packageName
    ) {
        uri.pathSegments.singleOrNull()?.toIntOrNull()
    } else {
        null
    }
    val source = if (resourceId != null) {
        ImageDecoder.createSource(context.resources, resourceId)
    } else {
        ImageDecoder.createSource(context.contentResolver, uri)
    }
    return loadDeviceImage(source)
}

fun loadDeviceImage(source: ImageDecoder.Source): Drawable {
    return ImageDecoder.decodeDrawable(source) { decoder, info, _ ->
        // Bound frame memory without flattening animated images to a single bitmap.
        var sampleSize = 1
        while (info.size.width / sampleSize > 1024 || info.size.height / sampleSize > 1024) {
            sampleSize *= 2
        }
        decoder.setTargetSampleSize(sampleSize)
    }
}
