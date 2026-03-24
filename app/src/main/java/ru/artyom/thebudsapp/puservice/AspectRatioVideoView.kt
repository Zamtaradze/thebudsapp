package ru.artyom.thebudsapp.puservice

import android.content.Context
import android.util.AttributeSet
import android.widget.VideoView

class AspectRatioVideoView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : VideoView(context, attrs, defStyleAttr) {

    private var videoWidthPx = 0
    private var videoHeightPx = 0

    fun updateVideoSize(width: Int, height: Int) {
        if (width <= 0 || height <= 0) {
            return
        }

        videoWidthPx = width
        videoHeightPx = height
        requestLayout()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        if (videoWidthPx <= 0 || videoHeightPx <= 0) {
            super.onMeasure(widthMeasureSpec, heightMeasureSpec)
            return
        }

        val maxWidth = MeasureSpec.getSize(widthMeasureSpec).takeIf { it > 0 } ?: videoWidthPx
        val maxHeight = MeasureSpec.getSize(heightMeasureSpec).takeIf { it > 0 } ?: videoHeightPx
        val aspectRatio = videoWidthPx.toFloat() / videoHeightPx.toFloat()

        var measuredWidth = maxWidth
        var measuredHeight = (measuredWidth / aspectRatio).toInt()

        if (measuredHeight > maxHeight) {
            measuredHeight = maxHeight
            measuredWidth = (measuredHeight * aspectRatio).toInt()
        }

        setMeasuredDimension(measuredWidth, measuredHeight)
    }
}
