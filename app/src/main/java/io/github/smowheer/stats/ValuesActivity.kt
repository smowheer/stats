package io.github.smowheer.stats

import android.app.Activity
import android.content.Intent
import android.graphics.Typeface
import android.os.Bundle
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import java.text.NumberFormat

/** Shows how many elements have each value. A tap on a value returns it as [CATEGORY] and [VALUE]. */
class ValuesActivity : Activity() {
    private val format = NumberFormat.getIntegerInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_values)
        val stats = openStore().stats
        val colors = CategoryColors(this, stats.categories)
        findViewById<TextView>(R.id.subtitle).text = subtitle(stats)
        findViewById<View>(R.id.no_categories).visibility = if (stats.categories.isEmpty()) View.VISIBLE else View.GONE

        val groups = findViewById<ViewGroup>(R.id.groups)
        val indent = (20 * resources.displayMetrics.density).toInt()
        val gap = (6 * resources.displayMetrics.density).toInt()
        for (category in stats.categories) {
            val title = if (category.several) getString(R.string.several_title, category.title) else category.title
            val chips = addChipGroup(groups, title) as FlowLayout
            chips.gap = gap
            val group = chips.parent as ViewGroup
            group.findViewById<TextView>(R.id.group_title).setTextColor(colors.of(category))
            group.setPaddingRelative(indent * stats.depth(category), 0, 0, group.paddingBottom / 2)
            for (value in category.values + null) {
                addValue(chips, category, value, stats.countWith(category, value), colors.of(category))
            }
        }
    }

    private fun subtitle(stats: Stats): String {
        val size = getString(R.string.elements, format.format(stats.elements.size))
        val collections = Collections(this).list
        val name = collections.find(intent.getStringExtra(Store.COLLECTION))?.name
        return if (name == null || collections.all.size == 1) size else "$name · $size"
    }

    private fun addValue(chips: ViewGroup, category: Category, value: String?, count: Int, color: Int) {
        val chip = layoutInflater.inflate(R.layout.value_chip, chips, false) as TextView
        val name = value ?: getString(R.string.not_set)
        val text = SpannableStringBuilder(name)
        fun style(span: Any, start: Int, end: Int) = text.setSpan(span, start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        if (value == null) style(StyleSpan(Typeface.ITALIC), 0, name.length)
        text.append(" ").append(format.format(count))
        style(StyleSpan(Typeface.BOLD), name.length + 1, text.length)
        style(ForegroundColorSpan(color), name.length + 1, text.length)
        chip.text = text
        chip.contentDescription = "${category.name}, $name: $count"
        chip.isEnabled = count > 0
        if (count == 0) chip.alpha = 0.4f
        chip.setOnClickListener {
            setResult(RESULT_OK, Intent().putExtra(CATEGORY, category.name).putExtra(VALUE, value))
            finish()
        }
        chips.addView(chip)
    }

    companion object {
        const val CATEGORY = "category"

        /** Missing if the elements without a value were chosen. */
        const val VALUE = "value"
    }
}
