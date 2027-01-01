package io.github.smowheer.stats

import android.content.Context
import android.util.AttributeSet
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.TextView
import android.widget.ToggleButton

/** Puts its children next to each other and starts a new line when a line is full. */
class FlowLayout(context: Context, attrs: AttributeSet? = null) : ViewGroup(context, attrs) {
    /** The space between the children. Set it before adding them. */
    var gap = (8 * resources.displayMetrics.density).toInt()

    override fun onMeasure(widthSpec: Int, heightSpec: Int) {
        val width = MeasureSpec.getSize(widthSpec)
        measureChildren(MeasureSpec.makeMeasureSpec(width, MeasureSpec.AT_MOST), MeasureSpec.UNSPECIFIED)
        setMeasuredDimension(width, arrange(width) { _, _, _ -> })
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        arrange(right - left) { child, x, y ->
            val view = getChildAt(child)
            val start = if (layoutDirection == LAYOUT_DIRECTION_RTL) right - left - x - view.measuredWidth else x
            view.layout(start, y, start + view.measuredWidth, y + view.measuredHeight)
        }
    }

    /** Calls [place] with the position of every child and returns the total height. */
    private fun arrange(width: Int, place: (Int, Int, Int) -> Unit): Int {
        var x = 0
        var y = 0
        var line = 0
        for (i in 0 until childCount) {
            val child = getChildAt(i)
            if (x > 0 && x + child.measuredWidth > width) {
                x = 0
                y += line + gap
                line = 0
            }
            place(i, x, y)
            x += child.measuredWidth + gap
            line = maxOf(line, child.measuredHeight)
        }
        return y + line
    }
}

/** Adds a title and an empty line of chips for a category to [parent] and returns the chips' layout. */
fun addChipGroup(parent: ViewGroup, title: String): ViewGroup {
    val group = LayoutInflater.from(parent.context).inflate(R.layout.chip_group, parent, false)
    group.findViewById<TextView>(R.id.group_title).text = title
    parent.addView(group)
    return group.findViewById(R.id.group_chips)
}

fun addChip(parent: ViewGroup, text: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val chip = LayoutInflater.from(parent.context).inflate(R.layout.chip, parent, false) as ToggleButton
    chip.textOn = text
    chip.textOff = text
    chip.isChecked = checked
    chip.setOnCheckedChangeListener { _, now -> onChange(now) }
    parent.addView(chip)
}
