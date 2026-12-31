package io.github.smowheer.stats

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.TextView

/** The list of categories. Tapping one edits it. */
class CategoriesActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_categories)
        findViewById<View>(R.id.add_category).setOnClickListener { open(null) }
    }

    override fun onResume() {
        super.onResume()
        val list = findViewById<ViewGroup>(R.id.category_list)
        list.removeAllViews()
        val stats = Store(this).stats
        val indent = (24 * resources.displayMetrics.density).toInt()
        for (category in stats.categories) {
            val row = layoutInflater.inflate(R.layout.category_row, list, false)
            row.findViewById<TextView>(R.id.category_name).text = category.title
            row.findViewById<TextView>(R.id.category_values).text = category.values.joinToString()
            row.setPaddingRelative(stats.depth(category) * indent, row.paddingTop, 0, row.paddingBottom)
            row.setOnClickListener { open(category.name) }
            list.addView(row)
        }
    }

    private fun open(category: String?) =
        startActivity(Intent(this, CategoryActivity::class.java).putExtra(CategoryActivity.OLD_NAME, category))
}
