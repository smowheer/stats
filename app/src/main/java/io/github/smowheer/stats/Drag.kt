package io.github.smowheer.stats

import android.annotation.SuppressLint
import android.graphics.Rect
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup

/**
 * Lets the user move [row] within [list] by its [handle]. While the handle is held, the row trades places
 * with each neighbor whose middle the finger passes. [onDrop] is called when the finger is lifted.
 */
@SuppressLint("ClickableViewAccessibility")
fun makeDraggable(handle: View, row: View, list: ViewGroup, onDrop: () -> Unit) {
    val place = IntArray(2)
    handle.setOnTouchListener { _, event ->
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                handle.parent.requestDisallowInterceptTouchEvent(true)
                row.alpha = 0.5f
            }
            // After a swap, positions are only right again once the list is laid out.
            MotionEvent.ACTION_MOVE -> if (!list.isLayoutRequested) {
                list.getLocationOnScreen(place)
                val finger = event.rawY - place[1]
                val at = list.indexOfChild(row)
                val previous = list.getChildAt(at - 1)
                val next = list.getChildAt(at + 1)
                if (previous != null && finger < previous.middle) {
                    list.removeView(previous)
                    list.addView(previous, at)
                } else if (next != null && finger > next.middle) {
                    list.removeView(next)
                    list.addView(next, at)
                }
                // Scrolls a long list along with the finger.
                handle.requestRectangleOnScreen(Rect(0, -handle.height, handle.width, handle.height * 2))
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                row.alpha = 1f
                onDrop()
            }
        }
        true
    }
}

private val View.middle get() = (top + bottom) / 2
