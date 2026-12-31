package io.github.smowheer.stats

import android.app.Activity
import android.app.AlertDialog
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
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
import android.widget.PopupMenu
import android.widget.TextView
import android.widget.Toast
import android.window.OnBackInvokedCallback
import android.window.OnBackInvokedDispatcher
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.text.NumberFormat
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.temporal.ChronoUnit

/** The list of elements: find, count, sort and filter. Tapping an element opens it. */
class MainActivity : Activity() {
    private lateinit var store: Store
    private lateinit var search: EditText
    private lateinit var colors: CategoryColors
    private var handlesBack = false
    private val filters = linkedMapOf<String, MutableSet<String?>>()
    private val prefs by lazy { getSharedPreferences("settings", Context.MODE_PRIVATE) }

    /** Names in the order shown. Counting does not change it, so that no row moves under the finger. */
    private var shown = emptyList<String>()

    private var sort: Sort
        get() = Sort.entries.find { it.name == prefs.getString(SORT, null) } ?: Sort.COUNT
        set(value) = prefs.edit().putString(SORT, value.name).apply()

    /** The direction of the current order. Each order has its own. */
    private var descending: Boolean
        get() = prefs.getBoolean(DESCENDING + sort.name, sort.descending)
        set(value) = prefs.edit().putBoolean(DESCENDING + sort.name, value).apply()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        findViewById<ListView>(R.id.elements).adapter = rows
        search = findViewById(R.id.search)
        search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) {
                handleBack(!s.isNullOrEmpty())
                refresh()
            }
        })
        findViewById<View>(R.id.clear_search).setOnClickListener { search.setText("") }
        findViewById<View>(R.id.sort).setOnClickListener {
            sort = Sort.entries[(sort.ordinal + 1) % Sort.entries.size]
            refresh()
        }
        findViewById<View>(R.id.direction).setOnClickListener {
            descending = !descending
            refresh()
        }
        findViewById<View>(R.id.filter).setOnClickListener { chooseFilters() }
        findViewById<View>(R.id.filter_summary).setOnClickListener { chooseFilters() }
        findViewById<View>(R.id.categories).setOnClickListener {
            startActivity(Intent(this, CategoriesActivity::class.java))
        }
        findViewById<View>(R.id.add).setOnClickListener { addElement() }
        findViewById<View>(R.id.lucky).setOnClickListener { suggest(null) }
        findViewById<View>(R.id.more).setOnClickListener { button ->
            PopupMenu(this, button).apply {
                menu.add(0, BATCH, 0, R.string.batch_title)
                menu.add(0, EXPORT, 1, R.string.export_file)
                menu.add(0, IMPORT, 2, R.string.import_file)
                setOnMenuItemClickListener {
                    if (it.itemId == BATCH) startActivity(Intent(this@MainActivity, BatchActivity::class.java))
                    else chooseFile(it.itemId)
                    true
                }
            }.show()
        }
    }

    /** Since Android 13, an app says beforehand whether it handles going back. Otherwise Android does. */
    private val clearOnBack: OnBackInvokedCallback? by lazy {
        if (Build.VERSION.SDK_INT >= 33) OnBackInvokedCallback { search.setText("") } else null
    }

    private fun handleBack(searching: Boolean) {
        if (Build.VERSION.SDK_INT < 33 || searching == handlesBack) return
        handlesBack = searching
        if (searching) {
            onBackInvokedDispatcher.registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_DEFAULT, clearOnBack!!)
        } else {
            onBackInvokedDispatcher.unregisterOnBackInvokedCallback(clearOnBack!!)
        }
    }

    /** Only called before Android 13. */
    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        @Suppress("DEPRECATION")
        if (search.text.isEmpty()) super.onBackPressed() else search.setText("")
    }

    override fun onResume() {
        super.onResume()
        try {
            store = Store(this)
        } catch (_: FormatException) {
            AlertDialog.Builder(this)
                .setMessage(R.string.unreadable)
                .setPositiveButton(R.string.close) { _, _ -> finish() }
                .setCancelable(false)
                .show()
            return
        }
        dropOldFilters()
        showCategories()
        refresh()
    }

    /** Shows which color stands for which category. */
    private fun showCategories() {
        colors = CategoryColors(this, store.stats.categories)
        findViewById<TextView>(R.id.legend).apply {
            text = colors.write { it.name }
            visibility = if (text.isEmpty()) View.GONE else View.VISIBLE
        }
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
        shown = store.stats.find(query, filters, sort, descending).map { it.name }
        rows.notifyDataSetChanged()
        showTotal()
        findViewById<View>(R.id.lucky).apply {
            isEnabled = shown.isNotEmpty()
            alpha = if (isEnabled) 1f else 0.4f
        }

        findViewById<View>(R.id.clear_search).visibility = if (search.text.isEmpty()) View.INVISIBLE else View.VISIBLE
        findViewById<Button>(R.id.sort).setText(
            when (sort) {
                Sort.COUNT -> R.string.sort_count
                Sort.NAME -> R.string.sort_name
                Sort.LAST -> R.string.sort_last
            },
        )
        findViewById<Button>(R.id.direction).apply {
            setText(if (descending) R.string.arrow_down else R.string.arrow_up)
            contentDescription = getString(if (descending) R.string.descending else R.string.ascending)
        }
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

    private fun showTotal() {
        val all = store.stats.elements.sumOf { it.count }
        val number = NumberFormat.getIntegerInstance()
        findViewById<TextView>(R.id.total).text =
            if (shown.size == store.stats.elements.size) getString(R.string.total, number.format(all))
            else getString(R.string.total_shown, number.format(listed().sumOf { it.count }), number.format(all))
    }

    /** The elements in the list, with their current counts. */
    private fun listed(): List<Element> {
        val names = shown.toSet()
        return store.stats.elements.filter { it.name in names }
    }

    /** Suggests one of the listed elements with the lowest count at random, but not [previous]. */
    private fun suggest(previous: String?) {
        val listed = listed()
        val count = listed.minOfOrNull { it.count }
        val lowest = listed.filter { it.count == count }
        val element = lowest.filter { it.name != previous }.randomOrNull() ?: return
        val values = store.stats.categories.mapNotNull { element.values[it.name] }.joinToString("  ·  ")
        val dialog = AlertDialog.Builder(this)
            .setTitle(element.name)
            .setMessage(getString(R.string.lucky_message, element.count, values).trim())
            .setNegativeButton(R.string.close, null)
            .setPositiveButton(R.string.lucky_show) { _, _ -> search.setText(element.name) }
        if (lowest.size > 1) dialog.setNeutralButton(R.string.lucky_another) { _, _ -> suggest(element.name) }
        dialog.show()
    }

    private fun isNew(name: String) = name.isNotEmpty() && store.stats.element(name) == null

    private fun addElement() {
        val query = clean(search.text)
        startActivity(
            Intent(this, ElementActivity::class.java)
                .putExtra(ElementActivity.NEW_NAME, if (isNew(query)) query else ""),
        )
    }

    /** Opens Android's file picker. The answer arrives in [onActivityResult]. */
    private fun chooseFile(request: Int) {
        val picker = if (request == EXPORT) {
            Intent(Intent.ACTION_CREATE_DOCUMENT).setType("text/plain")
                .putExtra(Intent.EXTRA_TITLE, "stats-${LocalDate.now()}.txt")
        } else {
            // Not every app that offers files knows that a .txt file is text.
            Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*")
        }
        try {
            startActivityForResult(picker.addCategory(Intent.CATEGORY_OPENABLE), request)
        } catch (_: ActivityNotFoundException) {
            tell(getString(R.string.no_picker))
        }
    }

    override fun onActivityResult(request: Int, result: Int, data: Intent?) {
        super.onActivityResult(request, result, data)
        val file = data?.data
        if (result != RESULT_OK || file == null) return
        // Android may have closed the app while the picker was open.
        if (!::store.isInitialized) store = Store(this)
        try {
            if (request == EXPORT) exportTo(file) else importFrom(file)
        } catch (_: IOException) {
            tell(getString(R.string.file_failed))
        } catch (_: SecurityException) {
            tell(getString(R.string.file_failed))
        }
    }

    private fun exportTo(file: Uri) {
        // "wt" also empties an existing file that was longer.
        val out = contentResolver.openOutputStream(file, "wt") ?: throw IOException()
        out.use { it.write(store.stats.toText().toByteArray()) }
        Toast.makeText(this, R.string.exported, Toast.LENGTH_SHORT).show()
    }

    private fun importFrom(file: Uri) {
        val text = (contentResolver.openInputStream(file) ?: throw IOException()).use { input ->
            val bytes = ByteArrayOutputStream()
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                bytes.write(buffer, 0, read)
                // Someone picked a video or the like.
                if (bytes.size() > MAX_IMPORT) return tell(getString(R.string.import_wrong, 1))
            }
            bytes.toString("UTF-8")
        }
        val new = try {
            Stats.import(text)
        } catch (e: FormatException) {
            return tell(getString(R.string.import_wrong, e.line))
        }
        val old = store.stats
        AlertDialog.Builder(this)
            .setTitle(R.string.import_title)
            .setMessage(
                getString(
                    R.string.import_question,
                    old.elements.size, old.categories.size, new.elements.size, new.categories.size,
                ),
            )
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.replace) { _, _ ->
                store.stats = new
                dropOldFilters()
                showCategories()
                refresh()
            }
            .show()
    }

    private fun tell(message: String) {
        AlertDialog.Builder(this).setMessage(message).setPositiveButton(R.string.close, null).show()
    }

    private fun chooseFilters() {
        val view = layoutInflater.inflate(R.layout.dialog_filter, null)
        val groups = view.findViewById<LinearLayout>(R.id.groups)
        for (category in store.stats.categories) {
            val chips = addChipGroup(groups, category.title)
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
            row.findViewById<View>(R.id.element_pin).visibility = if (element.pinned) View.VISIBLE else View.GONE
            row.findViewById<TextView>(R.id.element_last).apply {
                val last = element.times.lastOrNull()
                visibility = if (last == null) View.GONE else View.VISIBLE
                text = last?.let { shortTime(context, it) }
                contentDescription = last?.let { getString(R.string.last_count, fullTime(context, it)) }
            }
            row.findViewById<TextView>(R.id.element_values).apply {
                text = colors.write { category ->
                    element.values[category.name]?.let { category.shortValues[it] ?: it }
                }
                contentDescription = store.stats.categories
                    .mapNotNull { category -> element.values[category.name]?.let { "${category.name}: $it" } }
                    .joinToString()
                visibility = if (text.isEmpty()) View.GONE else View.VISIBLE
            }
            row.findViewById<TextView>(R.id.element_count).text = element.count.toString()
            fun button(id: Int, description: Int, change: () -> Stats) = row.findViewById<View>(id).apply {
                contentDescription = getString(description, element.name)
                setOnClickListener {
                    store.stats = change()
                    notifyDataSetChanged()
                    showTotal()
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
            row.setOnLongClickListener {
                copy(element.name)
                true
            }
            return row
        }
    }

    private fun copy(name: String) {
        getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText(name, name))
        // Android 13 and later show what was copied themselves.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            Toast.makeText(this, getString(R.string.copied, name), Toast.LENGTH_SHORT).show()
        }
    }

    private companion object {
        const val SORT = "sort"
        const val DESCENDING = "descending_"
        const val EXPORT = 1
        const val IMPORT = 2
        const val BATCH = 3
        const val MAX_IMPORT = 20_000_000
    }
}
