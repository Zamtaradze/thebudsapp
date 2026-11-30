package ru.artyom.thebudsapp.ui

import android.graphics.ImageDecoder
import android.graphics.drawable.Animatable2
import android.graphics.drawable.AnimatedImageDrawable
import android.graphics.drawable.Drawable
import android.view.View
import android.widget.FrameLayout
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.artyom.thebudsapp.MainActivity
import ru.artyom.thebudsapp.R
import ru.artyom.thebudsapp.data.loadDeviceImage
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

class DeviceImageViewTest {
    @Test
    fun animationFollowsVisibilityDrawableReplacementAndDetachment() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val drawable = loadDeviceImage(
            ImageDecoder.createSource(context.resources, R.raw.buds8_alpha_webp)
        ) as AnimatedImageDrawable
        val started = CountDownLatch(1)
        val callback = object : Animatable2.AnimationCallback() {
            override fun onAnimationStart(drawable: Drawable) {
                started.countDown()
            }
        }
        lateinit var imageView: DeviceImageView
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                drawable.registerAnimationCallback(callback)
                imageView = DeviceImageView(activity).apply { setImageDrawable(drawable) }
                assertFalse(drawable.isRunning)
                activity.setContentView(imageView)
            }
            assertTrue("WebP animation did not start", started.await(5, TimeUnit.SECONDS))
            scenario.onActivity { activity ->
                assertTrue(drawable.isRunning)
                assertEquals(AnimatedImageDrawable.REPEAT_INFINITE, drawable.repeatCount)

                imageView.visibility = View.GONE
                assertFalse(drawable.isRunning)
                imageView.visibility = View.VISIBLE
                assertTrue(drawable.isRunning)

                imageView.setImageDrawable(null)
                assertFalse(drawable.isRunning)
                imageView.setImageDrawable(drawable)
                assertTrue(drawable.isRunning)

                activity.setContentView(FrameLayout(activity))
                assertFalse(drawable.isRunning)
                drawable.unregisterAnimationCallback(callback)
            }
        }
    }
}
