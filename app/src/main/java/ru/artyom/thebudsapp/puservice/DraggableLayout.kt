package ru.artyom.thebudsapp.puservice

import android.content.Context
import android.content.pm.ApplicationInfo
import android.util.AttributeSet
import android.util.Log
import android.view.MotionEvent
import android.view.VelocityTracker
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.view.WindowManager
import android.view.animation.OvershootInterpolator
import androidx.core.view.isGone
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sign

class DraggableLayout(
    context: Context,
    attributes: AttributeSet?
) : ViewGroup(context, attributes) {
    private enum class DismissDirection {
        LEFT,
        RIGHT,
        UP,
        DOWN
    }

    private var winKiller: (() -> Unit)? = null
    private var swipeDismissAction: (() -> Unit)? = null

    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
    private val dismissVelocity = ViewConfiguration.get(context).scaledMinimumFlingVelocity * 6
    private val restoreInterpolator = OvershootInterpolator(1.05f)

    private var downRawX = 0f
    private var downRawY = 0f
    private var startTranslationX = 0f
    private var startTranslationY = 0f
    private var isDragging = false
    private var isDismissing = false
    private var velocityTracker: VelocityTracker? = null
    private var contentMeasuredWidth = 0
    private var contentMeasuredHeight = 0

    class background(
        val winMngr: WindowManager,
        val blurMax: Int = 40
    ) {
        var backBlurMul = 1f
        var backOpacity = 1f
    }

    private var backgroundProps: background? = null

    override fun performClick(): Boolean {
        return super.performClick()
    }

    fun setOnEndAction(action: () -> Unit) {
        winKiller = action
    }

   /**
    * @brief used to pass params for derivative layout
    * @note especially to animate background blur and opacity
    */
    fun setDrivableBackProps(backgroundEntity: WindowManager, blurMaxVal: Int) {
        backgroundProps = background(backgroundEntity, blurMaxVal.coerceAtLeast(0))
        // ViewPropertyAnimator updates translation without calling the view's setters.
        animate().setUpdateListener { updateBackgroundBlur() }
    }

    fun setOnSwipeDismissAction(action: () -> Unit) {
        swipeDismissAction = action
    }

    fun dismiss() {
        dismiss(resolveDismissDirection(), triggerSwipeAction = false)
    }

    private fun dismiss(direction: DismissDirection, triggerSwipeAction: Boolean) {
        if (isDismissing) {
            return
        }

        isDismissing = true
        animate().cancel()
        if (triggerSwipeAction) {
            swipeDismissAction?.invoke()
        }
        val (targetTranslationX, targetTranslationY) = dismissTargetFor(direction)

        animate()
            .translationX(targetTranslationX)
            .translationY(targetTranslationY)
            .setDuration(200)
            .withEndAction {
                winKiller?.invoke()
                isDismissing = false
            }
            .start()
    }

    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downRawX = ev.rawX
                downRawY = ev.rawY
                startTranslationX = translationX
                startTranslationY = translationY
                isDragging = false
                ensureVelocityTracker()
                velocityTracker?.clear()
                velocityTracker?.addMovement(ev)
            }

            MotionEvent.ACTION_MOVE -> {
                velocityTracker?.addMovement(ev)
                if (
                    abs(ev.rawX - downRawX) > touchSlop ||
                    abs(ev.rawY - downRawY) > touchSlop
                ) {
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
                downRawX = event.rawX
                downRawY = event.rawY
                startTranslationX = translationX
                startTranslationY = translationY
                isDragging = false
                return true
            }

            MotionEvent.ACTION_MOVE -> {
                val dragOffsetX = applyDragResistance(
                    startTranslationX + (event.rawX - downRawX),
                    horizontalDismissThresholdPx()
                )
                val dragOffsetY = applyDragResistance(
                    startTranslationY + (event.rawY - downRawY),
                    verticalDismissThresholdPx()
                )

                if (
                    !isDragging &&
                    (
                        abs(dragOffsetX - startTranslationX) > touchSlop ||
                            abs(dragOffsetY - startTranslationY) > touchSlop
                        )
                ) {
                    isDragging = true
                    parent?.requestDisallowInterceptTouchEvent(true)
                }

                translationX = dragOffsetX
                translationY = dragOffsetY
                updateBackgroundBlur()
                return true
            }

            MotionEvent.ACTION_CANCEL,
            MotionEvent.ACTION_UP -> {
                val wasDragging = isDragging
                finishGesture(cancelled = event.actionMasked == MotionEvent.ACTION_CANCEL)
                if (!wasDragging && event.actionMasked == MotionEvent.ACTION_UP) {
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
            if (child.isGone) {
                continue
            }

            measureChild(child, widthMeasureSpec, heightMeasureSpec)
            maxWidth = maxWidth.coerceAtLeast(child.measuredWidth)
            totalHeight += child.measuredHeight
        }

        contentMeasuredWidth = maxWidth + paddingLeft + paddingRight
        contentMeasuredHeight = totalHeight

        val width = resolveSize(maxWidth + paddingLeft + paddingRight, widthMeasureSpec)
        val height = resolveSize(totalHeight, heightMeasureSpec)
        setMeasuredDimension(width, height)
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        var currentTop = paddingTop

        for (i in 0 until childCount) {
            val child = getChildAt(i)
            if (child.isGone) {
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
        val xVelocity = velocityTracker?.xVelocity ?: 0f
        val yVelocity = velocityTracker?.yVelocity ?: 0f
        val shouldDismiss = !cancelled && (
            abs(translationX) >= horizontalDismissThresholdPx() ||
                abs(translationY) >= verticalDismissThresholdPx() ||
                abs(xVelocity) >= dismissVelocity ||
                abs(yVelocity) >= dismissVelocity
            )

        recycleVelocityTracker()

        if (shouldDismiss) {
            dismiss(resolveDismissDirection(xVelocity, yVelocity), triggerSwipeAction = true)
        } else {
            restorePosition()
        }

        isDragging = false
    }

    private fun restorePosition() {
        isDismissing = false
        animate().cancel()
        animate()
            .alpha(1f)
            .translationX(0f)
            .translationY(0f)
            .setDuration(260)
            .setInterpolator(restoreInterpolator)
            .start()
    }

    private fun updateBackgroundBlur() {
        val background = backgroundProps ?: return
        val overlay = rootView
        if (!overlay.isAttachedToWindow) {
            return
        }
        val windowParams = overlay.layoutParams as? WindowManager.LayoutParams ?: return
        if (windowParams.flags and WindowManager.LayoutParams.FLAG_BLUR_BEHIND == 0) {
            return
        }

        val horizontalDistance = width.toFloat().coerceAtLeast(horizontalDismissThresholdPx())
        val verticalDistance = height.toFloat().coerceAtLeast(verticalDismissThresholdPx())
        val progress = max(
            abs(translationX) / horizontalDistance,
            abs(translationY) / verticalDistance
        ).coerceIn(0f, 1f)
        background.backBlurMul = 1f - progress
        background.backOpacity = alpha.coerceIn(0f, 1f)
        val blurRadius = (background.blurMax * background.backBlurMul * background.backOpacity)
            .roundToInt()
        val previousBlurRadius = windowParams.blurBehindRadius
        if (previousBlurRadius == blurRadius) {
            return
        }

        windowParams.blurBehindRadius = blurRadius
        background.winMngr.updateViewLayout(overlay, windowParams)
        if (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0) {
            Log.d(
                "PopupBlur",
                "apply: view=${System.identityHashCode(this)}, radius=$previousBlurRadius->$blurRadius, " +
                    "alpha=$alpha, translation=($translationX, $translationY), " +
                    "systemEnabled=${background.winMngr.isCrossWindowBlurEnabled}"
            )
        }
    }

    private fun resolveDismissDirection(
        xVelocity: Float = 0f,
        yVelocity: Float = 0f
    ): DismissDirection {
        val horizontalProgress = max(
            abs(translationX) / horizontalDismissThresholdPx(),
            abs(xVelocity) / dismissVelocity
        )
        val verticalProgress = max(
            abs(translationY) / verticalDismissThresholdPx(),
            abs(yVelocity) / dismissVelocity
        )

        return if (horizontalProgress > verticalProgress) {
            if (preferredDirectionValue(translationX, xVelocity) >= 0f) {
                DismissDirection.RIGHT
            } else {
                DismissDirection.LEFT
            }
        } else {
            if (preferredDirectionValue(translationY, yVelocity) >= 0f) {
                DismissDirection.DOWN
            } else {
                DismissDirection.UP
            }
        }
    }

    private fun dismissTargetFor(direction: DismissDirection): Pair<Float, Float> {
        val overshootPx = resources.displayMetrics.density * 72f
        val parentView = parent as? View
        val parentWidth = (parentView?.width?.takeIf { it > 0 } ?: resources.displayMetrics.widthPixels).toFloat()
        val parentHeight =
            (parentView?.height?.takeIf { it > 0 } ?: resources.displayMetrics.heightPixels).toFloat()
        val layoutWidth = (width.takeIf { it > 0 } ?: contentMeasuredWidth).toFloat()
        val layoutHeight = (height.takeIf { it > 0 } ?: contentMeasuredHeight).toFloat()

        return when (direction) {
            DismissDirection.LEFT -> -(left + layoutWidth + overshootPx) to translationY
            DismissDirection.RIGHT -> (parentWidth - left + overshootPx) to translationY
            DismissDirection.UP -> translationX to -(top + layoutHeight + overshootPx)
            DismissDirection.DOWN -> translationX to (parentHeight - top + overshootPx)
        }
    }

    private fun preferredDirectionValue(translation: Float, velocity: Float): Float {
        return if (abs(velocity) >= dismissVelocity / 2f) {
            velocity
        } else {
            translation
        }
    }

    private fun horizontalDismissThresholdPx(): Float {
        val layoutWidth = (contentMeasuredWidth.takeIf { it > 0 } ?: width).toFloat()
        return (layoutWidth * 0.26f).coerceAtLeast(resources.displayMetrics.density * 88f)
    }

    private fun verticalDismissThresholdPx(): Float {
        val layoutHeight = (contentMeasuredHeight.takeIf { it > 0 } ?: height).toFloat()
        return (layoutHeight * 0.26f).coerceAtLeast(resources.displayMetrics.density * 88f)
    }

    private fun applyDragResistance(rawOffset: Float, threshold: Float): Float {
        val distance = abs(rawOffset)
        if (distance <= threshold) {
            return rawOffset
        }

        val resistedDistance = threshold + (distance - threshold) * 0.42f
        return sign(rawOffset) * resistedDistance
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
