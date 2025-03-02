//package ru.artyom.thebudsapp.puservice
//
//import android.view.View
//import androidx.customview.widget.ViewDragHelper
//
//class LayoutDragHelperCallback(val childView: View, val parentView: View, val layoutViewDragHelper: ViewDragHelper, val onEndAction: () -> Unit) : ViewDragHelper.Callback() {
//
//    private var initialX = parentView.left
//    private var initialY = parentView.top
//
//    override fun tryCaptureView(child: View, pointerId: Int): Boolean {
//        return child == childView
//    }
//
//    override fun clampViewPositionHorizontal(child: View, left: Int, dx: Int): Int {
//        return super.clampViewPositionHorizontal(child, left, dx)
//    }
//
//    override fun clampViewPositionVertical(child: View, top: Int, dy: Int): Int {
//        val topBound = parentView.top
//        val bottomBound = null
//        return top.coerceIn(topBound, bottomBound)
//        //return super.clampViewPositionVertical(child, top, dy)
//    }
//
//    override fun onViewReleased(releasedChild: View, xvel: Float, yvel: Float) {
//        //super.onViewReleased(releasedChild, xvel, yvel)
//        layoutViewDragHelper.settleCapturedViewAt(initialX, initialY)
//        parentView.postInvalidateOnAnimation()
//    }
//}