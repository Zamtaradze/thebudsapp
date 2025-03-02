package ru.artyom.thebudsapp.puservice

import android.content.Context
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import androidx.customview.widget.ViewDragHelper

class DraggableLayout(context: Context, attributes: AttributeSet?/*, var onEndAction: () -> Unit*/) : ViewGroup(context, attributes){
    //lateinit var layoutDragHelper : ViewDragHelper
    private var layoutDragHelper : ViewDragHelper
    var winKiller : (() -> Unit)? = null

    private var initialLeft = 0
    private var initialTop = 0
    private var isDragging = false

    override fun performClick(): Boolean {
        return super.performClick()
    }

    fun setOnEndAction(action: () -> Unit){
        this.winKiller = action
    }

    /*override fun onInterceptTouchEvent(ev: MotionEvent?): Boolean {
        return super.onInterceptTouchEvent(ev)
    }*/
    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
        return layoutDragHelper.shouldInterceptTouchEvent(ev)
        //return super.onInterceptTouchEvent(ev)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        /*layoutDragHelper.processTouchEvent(event!!)
        performClick()
        return true*/
        /*return event?.let {
            layoutDragHelper.processTouchEvent(it)
            when (it.action){
                MotionEvent.ACTION_DOWN -> {
                    initialX = it.x
                    initialY = it.y
                    return true
                }
                MotionEvent.ACTION_UP -> {
                    initialX = it.x
                    initialY = it.y
                    performClick()
                }


                MotionEvent.ACTION_MOVE -> {
                    val delX = it.x - initialX
                    val delY = it.y - initialY

                    animate()
                        .translationY(delX)
                        .translationY(delY)
                        .setDuration(50)
                        .start()

                    initialX = it.x
                    initialY = it.y

                    return true
                }
            }
            true
        } ?: false*/
        layoutDragHelper.processTouchEvent(event)
        return true
    }

    init {
        //TODO: инициализировать драгхелпер и его колбек
        //определиться с категорией класса вьюгрупп и его модификаторами
        //val layoutDragHelperCallback = LayoutDragHelperCallback(this, this, layoutDragHelper, winKiller)
        layoutDragHelper = ViewDragHelper.create(this, 1.0f, LayoutDragHelperCallback(this))
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)

        var totalWidth = 0
        var maxHeight = 0

        for (i in 0 until childCount) {
            val child = getChildAt(i)
            measureChild(child, widthMeasureSpec, heightMeasureSpec)
            totalWidth += child.measuredWidth
            maxHeight = maxHeight.coerceAtLeast(child.measuredHeight)
        }

        val width = resolveSize(totalWidth, widthMeasureSpec)
        val height = resolveSize(maxHeight, heightMeasureSpec)

        setMeasuredDimension(width, height)
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        var currentLeft = paddingLeft
        var currentTop = paddingTop

        for(i in 0 until childCount){
            val child = getChildAt(i)
            if(child.visibility != View.GONE){
                val childWidth = child.measuredWidth
                val childHeight = child.measuredHeight

                //val left = (r - l - childWidth)/2
                //val top = (b - t - childHeight)/2
                val left = paddingLeft
                val top = currentTop
                val right = left + childWidth
                val bottom = top + childHeight

                child.layout(left, top, right, bottom)
                currentLeft += childWidth
                currentTop += childHeight
            }

        }
        
    }

    private inner class LayoutDragHelperCallback(val parentView: View/*, val layoutViewDragHelper: ViewDragHelper, ,val onEndAction: () -> Unit*/) : ViewDragHelper.Callback() {

        //override fun tryCaptureView(child: View, pointerId: Int): Boolean {
        override fun tryCaptureView(child: View, pointerId: Int): Boolean {
            return child.parent == parentView
            //return view == parentView
        }

        override fun onViewCaptured(capturedChild: View, activePointerId: Int) {
            //super.onViewCaptured(capturedChild, activePointerId)
            initialLeft = capturedChild.left
            initialTop = capturedChild.top
        }

        override fun onViewPositionChanged(
            changedView: View,
            left: Int,
            top: Int,
            dx: Int,
            dy: Int
        ) {
            //super.onViewPositionChanged(changedView.parent as View, left, top, dx, dy)
            /*(changedView.parent as View).*/animate()
                .translationY(dx.toFloat())
                .translationY(dy.toFloat())
                .setDuration(100)
                .start()
        }

        /*override fun clampViewPositionHorizontal(child: View, left: Int, dx: Int): Int {
            return super.clampViewPositionHorizontal(child.parent as View, left, dx)
        }

        override fun clampViewPositionVertical(child: View, top: Int, dy: Int): Int {
            val topBound = parentView.top
            val bottomBound = parentView.bottom
            //return top.coerceIn(topBound, bottomBound)
            return super.clampViewPositionVertical(child.parent as View, top, dy)
        }*/

        /*override fun onViewReleased(releasedChild: View, xvel: Float, yvel: Float) {
            //super.onViewReleased(releasedChild, xvel, yvel)
            layoutDragHelper.settleCapturedViewAt(initialLeft, initialTop)
            //releasedChild.postInvalidateOnAnimation()
            (releasedChild.parent as View).postInvalidateOnAnimation()
        }*/
    }

}