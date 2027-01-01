package io.github.smowheer.stats

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView

/** The list of categories. Tapping one edits it, and dragging one moves it with its subcategories. */
class CategoriesActivity : Activity() {
    private lateinit var store: Store
    private val list: ViewGroup get() = findViewById(R.id.category_list)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_categories)
        findViewById<View>(R.id.add_category).setOnClickListener { open(null) }
    }

    override fun onResume() {
        super.onResume()
        store = openStore()
        list.removeAllViews()
        store.stats.categories.filter { it.parent == null }.forEach { addBlock(list, it) }
    }

    /**
     * Adds a block with the category and, indented below it, its subcategories. Those of the same value
     * have a layout of their own, because they can only trade places with each other.
     */
    private fun addBlock(parent: ViewGroup, category: Category) {
        val block = column()
        val row = layoutInflater.inflate(R.layout.category_row, block, false)
        row.tag = category.name
        row.findViewById<TextView>(R.id.category_name).text = category.title
        row.findViewById<TextView>(R.id.category_values).text = category.values.joinToString()
        row.setOnClickListener { open(category.name) }
        block.addView(row)
        for (sameValue in store.stats.subcategories(category.name).groupBy { it.parent }.values) {
            val group = column()
            group.setPaddingRelative((24 * resources.displayMetrics.density).toInt(), 0, 0, 0)
            sameValue.forEach { addBlock(group, it) }
            block.addView(group)
        }
        makeDraggable(row.findViewById(R.id.drag), block, parent) {
            val names = names(list)
            if (names != store.stats.categories.map { it.name }) store.stats = store.stats.reorderCategories(names)
        }
        parent.addView(block)
    }

    private fun column() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
    }

    /** The names of all categories in the order on the screen. */
    private fun names(view: View): List<String> =
        (view.tag as? String)?.let { listOf(it) }
            ?: (view as? ViewGroup)?.let { group -> (0 until group.childCount).flatMap { names(group.getChildAt(it)) } }
            ?: emptyList()

    private fun open(category: String?) =
        startActivity(
            Intent(this, CategoryActivity::class.java)
                .putExtra(Store.COLLECTION, intent.getStringExtra(Store.COLLECTION))
                .putExtra(CategoryActivity.OLD_NAME, category),
        )
}
