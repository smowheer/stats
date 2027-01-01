package io.github.smowheer.stats

import android.content.Context
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ForegroundColorSpan

private val COLORS = intArrayOf(
    R.color.category_0, R.color.category_1, R.color.category_2, R.color.category_3, R.color.category_4,
    R.color.category_5, R.color.category_6, R.color.category_7, R.color.category_8, R.color.category_9,
)

/** Writes a text for each category in its color. The color depends on the category's place in the order. */
class CategoryColors(context: Context, private val categories: List<Category>) {
    private val colors = COLORS.map { context.getColor(it) }

    fun of(category: Category): Int = colors[categories.indexOf(category) % colors.size]

    /** Leaves out the categories for which [text] returns null. */
    fun write(text: (Category) -> String?): CharSequence {
        val all = SpannableStringBuilder()
        categories.forEachIndexed { index, category ->
            val part = text(category) ?: return@forEachIndexed
            if (all.isNotEmpty()) all.append("  ")
            val start = all.length
            all.append(part)
            all.setSpan(
                ForegroundColorSpan(colors[index % colors.size]), start, all.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
            )
        }
        return all
    }
}
