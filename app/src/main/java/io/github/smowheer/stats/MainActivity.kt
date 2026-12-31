package io.github.smowheer.stats

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView
import java.time.OffsetDateTime
import java.time.temporal.ChronoUnit

/** The list of elements: find, count, sort and filter. Tapping an element opens it. */
class MainActivity : Activity() {
    private lateinit var store: Store
    private lateinit var search: EditText
    private val filters = linkedMapOf<String, MutableSet<String?>>()
    private val prefs by lazy { getSharedPreferences("settings", Context.MODE_PRIVATE) }

    /** Names in the order shown. Counting does not change it, so that no row moves under the finger. */
    private var shown = emptyList<String>()

    private var sort: Sort
        get() = if (prefs.getString(SORT, null) == Sort.NAME.name) Sort.NAME else Sort.COUNT
        set(value) = prefs.edit().putString(SORT, value.name).apply()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        findViewById<ListView>(R.id.elements).adapter = rows
        search = findViewById(R.id.search)
        search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) = refresh()
        })
        findViewById<View>(R.id.clear_search).setOnClickListener { search.setText("") }
        findViewById<View>(R.id.sort).setOnClickListener {
            sort = if (sort == Sort.COUNT) Sort.NAME else Sort.COUNT
            refresh()
        }
        findViewById<View>(R.id.filter).setOnClickListener { chooseFilters() }
        findViewById<View>(R.id.filter_summary).setOnClickListener { chooseFilters() }
        findViewById<View>(R.id.categories).setOnClickListener {
            startActivity(Intent(this, CategoriesActivity::class.java))
        }
        findViewById<View>(R.id.add).setOnClickListener { addElement() }
    }

    override fun onResume() {
        super.onResume()
        try {
            store = Store(this)
        } catch (_: IllegalArgumentException) {
            AlertDialog.Builder(this)
                .setMessage(R.string.unreadable)
                .setPositiveButton(R.string.close) { _, _ -> finish() }
                .setCancelable(false)
                .show()
            return
        }
        dropOldFilters()
        refresh()
    }

    /** Categories and values may have been renamed or removed since they were selected. */
    private fun dropOldFilters() {
        filters.keys.retainAll { store.stats.category(it)?.name == it }
        for ((category, values) in filters) {
            val existing = store.stats.category(category)!!.values
            values.retainAll { it == null || it in existing }
        }
        filters.values.removeAll { it.isEmpty() }
    }

    private fun refresh() {
        // Android restores the search text before the data is read.
        if (!::store.isInitialized) return
        val query = clean(search.text)
        shown = store.stats.find(query, filters, sort).map { it.name }
        rows.notifyDataSetChanged()

        findViewById<View>(R.id.clear_search).visibility = if (search.text.isEmpty()) View.INVISIBLE else View.VISIBLE
        findViewById<Button>(R.id.sort).setText(if (sort == Sort.COUNT) R.string.sort_count else R.string.sort_name)
        findViewById<Button>(R.id.filter).text =
            if (filters.isEmpty()) getString(R.string.filter)
            else getString(R.string.filter_active, filters.values.sumOf { it.size })
        findViewById<TextView>(R.id.filter_summary).apply {
            // A TextView has filters of its own.
            val selected = this@MainActivity.filters
            visibility = if (selected.isEmpty()) View.GONE else View.VISIBLE
            text = selected.entries.joinToString("  ·  ") { (category, values) ->
                "$category: ${values.joinToString { it ?: getString(R.string.not_set) }}"
            }
        }
        findViewById<TextView>(R.id.empty).apply {
            visibility = if (shown.isEmpty()) View.VISIBLE else View.GONE
            setText(if (store.stats.elements.isEmpty()) R.string.empty else R.string.no_match)
        }
        findViewById<Button>(R.id.add).text =
            if (isNew(query)) getString(R.string.add_named, query) else getString(R.string.add_element)
    }

    private fun isNew(name: String) = name.isNotEmpty() && store.stats.element(name) == null

    private fun addElement() {
        val query = clean(search.text)
        val values = Bundle()
        for ((category, selected) in filters) selected.singleOrNull()?.let { values.putString(category, it) }
        startActivity(
            Intent(this, ElementActivity::class.java)
                .putExtra(ElementActivity.NEW_NAME, if (isNew(query)) query else "")
                .putExtra(ElementActivity.VALUES, values),
        )
    }

    private fun chooseFilters() {
        val view = layoutInflater.inflate(R.layout.dialog_filter, null)
        val groups = view.findViewById<LinearLayout>(R.id.groups)
        for (category in store.stats.categories) {
            val chips = addChipGroup(groups, category.name)
            for (value in category.values + null) {
                val checked = filters[category.name]?.contains(value) == true
                addChip(chips, value ?: getString(R.string.not_set), checked) { now ->
                    val selected = filters.getOrPut(category.name) { linkedSetOf() }
                    if (now) selected.add(value) else selected.remove(value)
                    if (selected.isEmpty()) filters.remove(category.name)
                    refresh()
                }
            }
        }
        val dialog = AlertDialog.Builder(this).setTitle(R.string.filter).setPositiveButton(R.string.done, null)
        if (store.stats.categories.isEmpty()) {
            dialog.setMessage(R.string.no_categories)
        } else {
            dialog.setView(view).setNeutralButton(R.string.clear) { _, _ ->
                filters.clear()
                refresh()
            }
        }
        dialog.show()
    }

    private val rows = object : BaseAdapter() {
        override fun getCount() = shown.size
        override fun getItem(position: Int) = store.stats.element(shown[position])!!
        override fun getItemId(position: Int) = position.toLong()

        override fun getView(position: Int, old: View?, parent: ViewGroup): View {
            val row = old ?: layoutInflater.inflate(R.layout.element_row, parent, false)
            val element = getItem(position)
            row.findViewById<TextView>(R.id.element_name).text = element.name
            row.findViewById<TextView>(R.id.element_values).apply {
                text = store.stats.categories.mapNotNull { element.values[it.name] }.joinToString("  ·  ")
                visibility = if (text.isEmpty()) View.GONE else View.VISIBLE
            }
            row.findViewById<TextView>(R.id.element_count).text = element.count.toString()
            fun button(id: Int, description: Int, change: () -> Stats) = row.findViewById<View>(id).apply {
                contentDescription = getString(description, element.name)
                setOnClickListener {
                    store.stats = change()
                    notifyDataSetChanged()
                }
            }
            button(R.id.plus, R.string.count_up) {
                store.stats.countUp(element.name, OffsetDateTime.now().truncatedTo(ChronoUnit.SECONDS))
            }
            button(R.id.minus, R.string.count_down) { store.stats.countDown(element.name) }
            row.setOnClickListener {
                startActivity(
                    Intent(this@MainActivity, ElementActivity::class.java)
                        .putExtra(ElementActivity.OLD_NAME, element.name),
                )
            }
            return row
        }
    }

    private companion object {
        const val SORT = "sort"
    }
}
