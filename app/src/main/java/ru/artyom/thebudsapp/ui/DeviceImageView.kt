package ru.artyom.thebudsapp.ui

import android.content.Context
import android.graphics.drawable.AnimatedImageDrawable
import android.graphics.drawable.Drawable
import android.widget.ImageView

class DeviceImageView(context: Context) : ImageView(context) {
    init {
        scaleType = ScaleType.FIT_CENTER
    }

    override fun setImageDrawable(drawable: Drawable?) {
        if (this.drawable === drawable) return
        (this.drawable as? AnimatedImageDrawable)?.stop()
        if (drawable is AnimatedImageDrawable) {
            drawable.repeatCount = AnimatedImageDrawable.REPEAT_INFINITE
        }
        super.setImageDrawable(drawable)
        updateAnimation()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        updateAnimation()
    }

    override fun onDetachedFromWindow() {
        (drawable as? AnimatedImageDrawable)?.stop()
        super.onDetachedFromWindow()
    }

    override fun onVisibilityAggregated(isVisible: Boolean) {
        super.onVisibilityAggregated(isVisible)
        if (isVisible) {
            updateAnimation()
        } else {
            (drawable as? AnimatedImageDrawable)?.stop()
        }
    }

    private fun updateAnimation() {
        val image = drawable as? AnimatedImageDrawable ?: return
        if (isAttachedToWindow && isShown && windowVisibility == VISIBLE) {
            image.start()
        } else {
            image.stop()
        }
    }
}
