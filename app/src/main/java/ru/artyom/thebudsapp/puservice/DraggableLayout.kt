package ru.artyom.thebudsapp.puservice

import android.content.Context
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.VelocityTracker
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import kotlin.math.abs

class DraggableLayout(
    context: Context,
    attributes: AttributeSet?
) : ViewGroup(context, attributes) {
    private var winKiller: (() -> Unit)? = null

    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
    private val dismissVelocity = ViewConfiguration.get(context).scaledMinimumFlingVelocity * 8

    private var downRawY = 0f
    private var startTranslationY = 0f
    private var isDragging = false
    private var isDismissing = false
    private var velocityTracker: VelocityTracker? = null

    override fun performClick(): Boolean {
        return super.performClick()
    }

    fun setOnEndAction(action: () -> Unit) {
        winKiller = action
    }

    fun dismiss() {
        if (isDismissing) {
            return
        }

        isDismissing = true
        animate().cancel()

        val targetTranslation = (height.takeIf { it > 0 } ?: measuredHeight.takeIf { it > 0 } ?: 0) +
            resources.displayMetrics.density * 72f

        animate()
            .translationY(targetTranslation)
            .alpha(0f)
            .setDuration(180)
            .withEndAction {
                winKiller?.invoke()
                isDismissing = false
            }
            .start()
    }

    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downRawY = ev.rawY
                startTranslationY = translationY
                isDragging = false
                ensureVelocityTracker()
                velocityTracker?.clear()
                velocityTracker?.addMovement(ev)
            }

            MotionEvent.ACTION_MOVE -> {
                velocityTracker?.addMovement(ev)
                if (abs(ev.rawY - downRawY) > touchSlop) {
                    isDragging = true
                    parent?.requestDisallowInterceptTouchEvent(true)
                    return true
                }
            }

            MotionEvent.ACTION_CANCEL,
            MotionEvent.ACTION_UP -> {
                recycleVelocityTracker()
                isDragging = false
            }
        }

        return false
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        ensureVelocityTracker()
        velocityTracker?.addMovement(event)

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                animate().cancel()
                downRawY = event.rawY
                startTranslationY = translationY
                isDragging = false
                return true
            }

            MotionEvent.ACTION_MOVE -> {
                val dragOffset = (startTranslationY + (event.rawY - downRawY)).coerceAtLeast(0f)

                if (!isDragging && abs(dragOffset - startTranslationY) > touchSlop) {
                    isDragging = true
                    parent?.requestDisallowInterceptTouchEvent(true)
                }

                translationY = dragOffset
                alpha = (1f - (dragOffset / dismissThresholdPx()) * 0.5f).coerceIn(0.55f, 1f)
                return true
            }

            MotionEvent.ACTION_CANCEL,
            MotionEvent.ACTION_UP -> {
                finishGesture(cancelled = event.actionMasked == MotionEvent.ACTION_CANCEL)
                if (!isDragging && event.actionMasked == MotionEvent.ACTION_UP) {
                    performClick()
                }
                return true
            }
        }

        return super.onTouchEvent(event)
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        var maxWidth = 0
        var totalHeight = paddingTop + paddingBottom

        for (i in 0 until childCount) {
            val child = getChildAt(i)
            if (child.visibility == View.GONE) {
                continue
            }

            measureChild(child, widthMeasureSpec, heightMeasureSpec)
            maxWidth = maxWidth.coerceAtLeast(child.measuredWidth)
            totalHeight += child.measuredHeight
        }

        val width = resolveSize(maxWidth + paddingLeft + paddingRight, widthMeasureSpec)
        val height = resolveSize(totalHeight, heightMeasureSpec)
        setMeasuredDimension(width, height)
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        var currentTop = paddingTop

        for (i in 0 until childCount) {
            val child = getChildAt(i)
            if (child.visibility == View.GONE) {
                continue
            }

            val left = paddingLeft
            val top = currentTop
            val right = left + child.measuredWidth
            val bottom = top + child.measuredHeight

            child.layout(left, top, right, bottom)
            currentTop += child.measuredHeight
        }
    }

    private fun finishGesture(cancelled: Boolean) {
        velocityTracker?.computeCurrentVelocity(1000)
        val yVelocity = velocityTracker?.yVelocity ?: 0f
        val shouldDismiss = !cancelled && (
            translationY >= dismissThresholdPx() ||
                yVelocity >= dismissVelocity
            )

        recycleVelocityTracker()

        if (shouldDismiss) {
            dismiss()
        } else {
            restorePosition()
        }

        isDragging = false
    }

    private fun restorePosition() {
        isDismissing = false
        animate().cancel()
        animate()
            .translationY(0f)
            .alpha(1f)
            .setDuration(180)
            .start()
    }

    private fun dismissThresholdPx(): Float {
        val measuredHeight = height.takeIf { it > 0 } ?: measuredHeight
        return (measuredHeight * 0.35f).coerceAtLeast(resources.displayMetrics.density * 96f)
    }

    private fun ensureVelocityTracker() {
        if (velocityTracker == null) {
            velocityTracker = VelocityTracker.obtain()
        }
    }

    private fun recycleVelocityTracker() {
        velocityTracker?.recycle()
        velocityTracker = null
    }
}
