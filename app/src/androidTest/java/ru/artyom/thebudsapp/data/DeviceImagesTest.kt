package ru.artyom.thebudsapp.data

import android.content.ContentResolver
import android.content.ContextWrapper
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.drawable.AnimatedImageDrawable
import android.graphics.drawable.BitmapDrawable
import android.net.Uri
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.artyom.thebudsapp.R
import java.io.File

class DeviceImagesTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun bundledWebpRetainsAnimationAndTransparency() {
        val resourceContext = object : ContextWrapper(context) {
            override fun getContentResolver(): ContentResolver =
                error("Bundled images must use the current Context's Resources")
        }
        val uri = Uri.parse("android.resource://${context.packageName}/${R.raw.buds8_alpha_webp}")
        val drawable = loadDeviceImage(resourceContext, uri)
        assertTrue(drawable is AnimatedImageDrawable)
        assertFalse((drawable as AnimatedImageDrawable).isRunning)

        val frame = Bitmap.createBitmap(
            drawable.intrinsicWidth, drawable.intrinsicHeight, Bitmap.Config.ARGB_8888
        )
        try {
            drawable.setBounds(0, 0, frame.width, frame.height)
            drawable.draw(Canvas(frame))
            assertEquals(0, Color.alpha(frame.getPixel(0, 0)))
        } finally {
            frame.recycle()
        }
    }

    @Test
    fun staticImageStillLoadsWithBoundedMemoryAndAlpha() {
        val file = File.createTempFile("device_image_", ".png", context.cacheDir)
        try {
            val original = Bitmap.createBitmap(2048, 512, Bitmap.Config.ARGB_8888)
            try {
                file.outputStream().use { assertTrue(original.compress(Bitmap.CompressFormat.PNG, 100, it)) }
            } finally {
                original.recycle()
            }

            val drawable = loadDeviceImage(file)
            assertTrue(drawable is BitmapDrawable)
            val bitmap = (drawable as BitmapDrawable).bitmap
            assertTrue(bitmap.width <= 1024 && bitmap.height <= 1024)
            assertTrue(bitmap.hasAlpha())
        } finally {
            file.delete()
        }
    }
}
