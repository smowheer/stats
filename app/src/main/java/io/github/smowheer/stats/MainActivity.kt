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

/** The list of elements in one collection: find, count, sort and filter. Tapping an element opens it. */
class MainActivity : Activity() {
    private lateinit var collections: Collections

    /** The open collection, and its data. */
    private lateinit var current: StatsCollection
    private lateinit var store: Store
    private lateinit var search: EditText
    private lateinit var colors: CategoryColors
    private var handlesBack = false

    /** The collection that was open before Android closed the app in the background. */
    private var wanted: String? = null

    /** The names of the elements to export, or null for all. */
    private var exported: List<String>? = null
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
            startActivity(screen(CategoriesActivity::class.java))
        }
        findViewById<View>(R.id.add).setOnClickListener { addElement() }
        findViewById<View>(R.id.lucky).setOnClickListener { suggest(null) }
        findViewById<View>(R.id.more).setOnClickListener { showMenu(it) }
        wanted = savedInstanceState?.getString(Store.COLLECTION)
        exported = savedInstanceState?.getStringArrayList(EXPORTED)
    }

    /** Android may close the app in the background. It then comes back with the same collection. */
    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        if (::current.isInitialized) outState.putString(Store.COLLECTION, current.file)
        exported?.let { outState.putStringArrayList(EXPORTED, ArrayList(it)) }
    }

    /** One of the other screens, for the open collection. */
    private fun screen(activity: Class<out Activity>) =
        Intent(this, activity).putExtra(Store.COLLECTION, current.file)

    private fun showMenu(button: View) {
        if (!::store.isInitialized) return
        val list = collections.list
        PopupMenu(this, button).apply {
            if (list.all.size > 1) {
                list.all.forEachIndexed { index, it ->
                    val title = if (it.file == list.default) getString(R.string.is_default, it.name) else it.name
                    menu.add(SWITCH, index, 0, title).isCheckable = true
                }
                menu.setGroupCheckable(SWITCH, true, true)
                menu.findItem(list.all.indexOf(current)).isChecked = true
            }
            menu.addSubMenu(0, 0, 0, R.string.collections).apply {
                add(0, NEW, 0, R.string.new_collection)
                add(0, RENAME, 0, getString(R.string.rename_collection, current.name))
                if (current.file != list.default) add(0, DEFAULT, 0, getString(R.string.make_default, current.name))
                if (list.all.size > 1) add(0, DELETE, 0, getString(R.string.delete_collection, current.name))
            }
            menu.add(0, VALUES, 0, R.string.values_page)
            menu.add(0, BATCH, 0, R.string.batch_title)
            menu.add(0, EXPORT, 0, R.string.export_file)
            menu.add(0, IMPORT, 0, R.string.import_file)
            val version = packageManager.getPackageInfo(packageName, 0).versionName
            menu.add(getString(R.string.version, version)).isEnabled = false
            setOnMenuItemClickListener {
                if (it.groupId == SWITCH) {
                    switchTo(list.all[it.itemId])
                } else {
                    when (it.itemId) {
                        NEW -> askName(R.string.new_collection, null)
                        RENAME -> askName(R.string.rename_title, current)
                        DEFAULT -> {
                            collections.makeDefault(current.file)
                            handleBack()
                        }
                        DELETE -> deleteCollection()
                        VALUES -> startActivityForResult(screen(ValuesActivity::class.java), VALUES)
                        BATCH -> startActivity(screen(BatchActivity::class.java))
                        EXPORT -> chooseExport()
                        IMPORT -> chooseFile(IMPORT)
                    }
                }
                true
            }
        }.show()
    }

    /** Renames [old], or adds a collection and opens it. */
    private fun askName(title: Int, old: StatsCollection?) {
        val view = layoutInflater.inflate(R.layout.dialog_value, null)
        val input = view.findViewById<EditText>(R.id.value)
        input.setHint(R.string.name)
        input.setText(old?.name)
        val dialog = AlertDialog.Builder(this).setTitle(title).setView(view)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.save, null)
            .show()
        // Set afterwards, because the dialog has to stay open if the name can't be used.
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            val name = clean(input.text)
            val existing = collections.list.named(name)
            when {
                name.isEmpty() -> input.fail(R.string.error_name)
                existing != null && existing != old -> input.fail(R.string.error_exists)
                else -> {
                    dialog.dismiss()
                    if (old == null) {
                        switchTo(collections.add(name))
                    } else {
                        collections.rename(old.file, name)
                        current = collections.list.find(old.file)!!
                        showCollection()
                    }
                }
            }
        }
    }

    private fun deleteCollection() {
        val old = current
        AlertDialog.Builder(this)
            .setMessage(getString(R.string.delete_collection_question, old.name, store.stats.elements.size))
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.delete) { _, _ ->
                collections.delete(old.file)
                switchTo(collections.list.find(collections.list.default)!!)
            }
            .show()
    }

    private fun switchTo(collection: StatsCollection) {
        if (!open(collection.file)) return
        filters.clear()
        showCollection()
        showCategories()
        search.setText("")
        findViewById<ListView>(R.id.elements).setSelection(0)
    }

    /** Opens the collection in [file], or the default one. Returns false and says so if it can't be read. */
    private fun open(file: String?): Boolean {
        try {
            collections = Collections(this)
            val list = collections.list
            val collection = list.find(file) ?: list.find(list.default)!!
            store = Store(this, collection.file)
            current = collection
        } catch (_: FormatException) {
            AlertDialog.Builder(this)
                .setMessage(R.string.unreadable)
                .setPositiveButton(R.string.close) { _, _ -> finish() }
                .setCancelable(false)
                .show()
            return false
        }
        handleBack()
        return true
    }

    /** With only one collection, its name isn't worth the space. */
    private fun showCollection() {
        findViewById<TextView>(R.id.collection).apply {
            text = current.name
            visibility = if (collections.list.all.size > 1) View.VISIBLE else View.GONE
        }
    }

    /** Since Android 13, an app says beforehand whether it handles going back. Otherwise Android does. */
    private val backCallback: OnBackInvokedCallback? by lazy {
        if (Build.VERSION.SDK_INT >= 33) OnBackInvokedCallback { goBack() } else null
    }

    /** Clears the search, then the filter. Then it closes the app, which opens the default collection next time. */
    private fun goBack() {
        if (search.text.isNotEmpty()) {
            search.setText("")
        } else if (filters.isNotEmpty()) {
            filters.clear()
            refresh()
        } else {
            finish()
        }
    }

    /** Since Android 12, going back keeps the app open in the background. That is fine for the default collection. */
    private fun androidGoesBack() =
        search.text.isEmpty() && filters.isEmpty() && (!::current.isInitialized || current.file == collections.list.default)

    private fun handleBack() {
        val handle = !androidGoesBack()
        if (Build.VERSION.SDK_INT < 33 || handle == handlesBack) return
        handlesBack = handle
        if (handle) {
            onBackInvokedDispatcher.registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_DEFAULT, backCallback!!)
        } else {
            onBackInvokedDispatcher.unregisterOnBackInvokedCallback(backCallback!!)
        }
    }

    /** Only called before Android 13. */
    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        @Suppress("DEPRECATION")
        if (androidGoesBack()) super.onBackPressed() else goBack()
    }

    override fun onResume() {
        super.onResume()
        if (!open(if (::current.isInitialized) current.file else wanted)) return
        showCollection()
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
        handleBack()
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

    /** Shows the number of elements and the sum of their counts, also for the list if it has fewer. */
    private fun showTotal() {
        val format = NumberFormat.getIntegerInstance()
        val all = store.stats.elements
        val size = format.format(all.size)
        val total = format.format(all.sumOf { it.count })
        findViewById<TextView>(R.id.total).text =
            if (shown.size == all.size) getString(R.string.total, size, total)
            else getString(R.string.total_shown, format.format(shown.size), size, format.format(listed().sumOf { it.count }), total)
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
        val values = store.stats.categories.map { element.chosen(it).joinToString() }.filter { it.isNotEmpty() }
            .joinToString("  ·  ")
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
            screen(ElementActivity::class.java)
                .putExtra(ElementActivity.NEW_NAME, if (isNew(query)) query else ""),
        )
    }

    /** Exports everything, or asks first if a search or filter hides some elements. */
    private fun chooseExport() {
        val all = store.stats.elements.size
        fun export(names: List<String>?) {
            exported = names
            chooseFile(EXPORT)
        }
        if (shown.size == all) return export(null)
        val names = shown
        val choices = listOfNotNull(
            if (names.isEmpty()) null else getString(R.string.export_shown, names.size) to { export(names) },
            getString(R.string.export_all, all) to { export(null) },
        )
        AlertDialog.Builder(this)
            .setTitle(R.string.export_title)
            .setItems(choices.map { it.first }.toTypedArray()) { _, at -> choices[at].second() }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun exportName(): String {
        val name = if (collections.list.all.size > 1) current.name.replace(Regex("[\\\\/:*?\"<>|]"), "-") else "stats"
        return if (exported == null) name else getString(R.string.export_part, name)
    }

    /** Opens Android's file picker. The answer arrives in [onActivityResult]. */
    private fun chooseFile(request: Int) {
        val picker = if (request == EXPORT) {
            Intent(Intent.ACTION_CREATE_DOCUMENT).setType("text/plain")
                .putExtra(Intent.EXTRA_TITLE, "${exportName()}-${LocalDate.now()}.txt")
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
        if (request == VALUES) return showValue(data ?: return)
        val file = data?.data
        if (result != RESULT_OK || file == null) return
        // Android may have closed the app while the picker was open.
        if (!::store.isInitialized && !open(wanted)) return
        try {
            if (request == EXPORT) exportTo(file) else importFrom(file)
        } catch (_: IOException) {
            tell(getString(R.string.file_failed))
        } catch (_: SecurityException) {
            tell(getString(R.string.file_failed))
        }
    }

    /** Shows only the elements with the value that was tapped on the page with all values. */
    private fun showValue(tapped: Intent) {
        filters.clear()
        filters[tapped.getStringExtra(ValuesActivity.CATEGORY)!!] = linkedSetOf(tapped.getStringExtra(ValuesActivity.VALUE))
        search.setText("")
        findViewById<ListView>(R.id.elements).setSelection(0)
    }

    private fun exportTo(file: Uri) {
        // "wt" also empties an existing file that was longer.
        val out = contentResolver.openOutputStream(file, "wt") ?: throw IOException()
        val names = exported?.toSet()
        val stats = store.stats
        val chosen = if (names == null) stats else stats.copy(elements = stats.elements.filter { it.name in names })
        out.use { it.write(chosen.toText().toByteArray()) }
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
        val merged = old.add(new)
        val added = merged.elements.drop(old.elements.size)
        val skipped = new.elements.size - added.size
        if (merged == old) return tell(getString(R.string.import_nothing, skipped))
        val before = new.elements.associateBy { it.name }
        val categories = merged.categories.size - old.categories.size
        val values = old.categories.sumOf { merged.category(it.name)!!.values.size - it.values.size }
        val losses = added.count { it.values.total() < before.getValue(it.name).values.total() }
        val lines = listOf(
            R.string.import_new to added.size,
            R.string.import_skipped to skipped,
            R.string.import_categories to categories,
            R.string.import_values to values,
            R.string.import_losses to losses,
        ).filter { it.second > 0 }.map { (text, number) -> getString(text, number) }.toMutableList()
        val several = old.categories.filter { !it.several && merged.category(it.name)!!.several }
        if (several.isNotEmpty()) lines += getString(R.string.import_several, several.joinToString { it.name })
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.import_title, current.name))
            .setMessage((lines + getString(R.string.import_keeps)).joinToString("\n"))
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.add) { _, _ ->
                store.stats = merged
                showCategories()
                refresh()
                Toast.makeText(this, getString(R.string.imported, added.size, skipped), Toast.LENGTH_LONG).show()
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
                    element.chosen(category).joinToString { category.shortValues.getValue(it) }.ifEmpty { null }
                }
                contentDescription = store.stats.categories
                    .filter { it.name in element.values }
                    .map { "${it.name}: ${element.chosen(it).joinToString()}" }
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
                    screen(ElementActivity::class.java)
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
        const val EXPORTED = "exported"
        const val NEW = 4
        const val RENAME = 5
        const val DEFAULT = 6
        const val DELETE = 7
        const val VALUES = 8

        /** The group of menu entries that open a collection. */
        const val SWITCH = 1
        const val MAX_IMPORT = 20_000_000
    }
}
