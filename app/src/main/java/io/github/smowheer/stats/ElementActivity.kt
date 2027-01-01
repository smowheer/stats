package io.github.smowheer.stats

import android.app.Activity
import android.app.AlertDialog
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast

/** Adds an element, or edits the one called [OLD_NAME]. All categories are on this one screen. */
class ElementActivity : Activity() {
    private lateinit var store: Store
    private lateinit var name: EditText
    private lateinit var count: EditText
    private lateinit var pinned: CheckBox
    private val chosen = mutableMapOf<String, Set<String>>()
    private var old: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_element)
        store = openStore()
        name = findViewById(R.id.name)
        count = findViewById(R.id.count)
        pinned = findViewById(R.id.pinned)

        old = intent.getStringExtra(OLD_NAME)
        val element = old?.let { store.stats.element(it) }
        if (old != null && element == null) return finish()
        if (element != null) {
            chosen += element.values
            name.setText(element.name)
            count.setText(element.count.toString())
            pinned.isChecked = element.pinned
            element.times.lastOrNull()?.let {
                val last = findViewById<TextView>(R.id.last)
                last.text = getString(R.string.last_count, fullTime(this, it))
                last.visibility = View.VISIBLE
            }
        } else {
            name.setText(intent.getStringExtra(NEW_NAME))
            if (name.text.isEmpty()) name.requestFocus()
        }
        savedInstanceState?.getBundle(VALUES)?.let { values ->
            chosen.clear()
            for (category in values.keySet()) values.getStringArrayList(category)?.let { chosen[category] = it.toSet() }
        }

        findViewById<TextView>(R.id.title).setText(if (old == null) R.string.new_element else R.string.edit_element)
        findViewById<View>(R.id.save).setOnClickListener { if (save()) finish() }
        findViewById<Button>(R.id.second).apply {
            setText(if (old == null) R.string.save_next else R.string.delete)
            setOnClickListener { if (old == null) saveAndNext() else askDelete() }
        }
        showCategories()
    }

    override fun onSaveInstanceState(state: Bundle) {
        super.onSaveInstanceState(state)
        state.putBundle(VALUES, Bundle().apply { chosen.forEach { (category, values) -> putStringArrayList(category, ArrayList(values)) } })
    }

    private fun showCategories() {
        val groups = findViewById<ViewGroup>(R.id.groups)
        groups.removeAllViews()
        findViewById<View>(R.id.no_categories).visibility =
            if (store.stats.categories.isEmpty()) View.VISIBLE else View.GONE
        for (category in store.stats.applicable(chosen)) {
            val title = if (category.several) getString(R.string.several_title, category.title) else category.title
            showValues(addChipGroup(groups, title), category)
        }
    }

    private fun showValues(chips: ViewGroup, category: Category) {
        for (value in category.values) {
            addChip(chips, value, value in chosen[category.name].orEmpty()) { now ->
                if (now) choose(category, value) else unchoose(category, value)
                // Another value may bring other subcategories.
                chips.post { showCategories() }
            }
        }
        val add = layoutInflater.inflate(R.layout.chip_add, chips, false)
        add.contentDescription = getString(R.string.new_value_title, category.name)
        add.setOnClickListener { askNewValue(category.name) }
        chips.addView(add)
    }

    private fun choose(category: Category, value: String) {
        chosen[category.name] = if (category.several) chosen[category.name].orEmpty() + value else setOf(value)
    }

    private fun unchoose(category: Category, value: String) {
        val rest = chosen[category.name].orEmpty() - value
        if (rest.isEmpty()) chosen.remove(category.name) else chosen[category.name] = rest
    }

    private fun askNewValue(name: String) {
        val view = layoutInflater.inflate(R.layout.dialog_value, null)
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.new_value_title, name))
            .setView(view)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.add) { _, _ ->
                val category = store.stats.category(name)!!
                val typed = splitValues(view.findViewById<EditText>(R.id.value).text)
                val new = typed.filter { value -> category.values.none { same(it, value) } }
                if (new.isNotEmpty()) {
                    val values = category.values.map { it to it } + new.map { null to it }
                    store.stats = store.stats.saveCategory(name, name, values, category.parent)
                }
                for (value in if (category.several) typed else typed.take(1)) {
                    choose(category, store.stats.category(name)!!.values.first { same(it, value) })
                }
                showCategories()
            }
            .show()
    }

    /** Returns false and points to the mistake if something can't be saved. */
    private fun save(): Boolean {
        val newName = clean(name.text)
        val newCount = if (count.text.isEmpty()) 0 else count.text.toString().toLongOrNull()
        val existing = store.stats.element(newName)
        when {
            newName.isEmpty() -> name.fail(R.string.error_name)
            existing != null && existing.name != old -> name.fail(R.string.error_exists)
            newCount == null || newCount < 0 -> count.fail(R.string.error_count)
            else -> {
                val before = old?.let { store.stats.element(it) } ?: Element(newName)
                val element = before.copy(name = newName, values = chosen.toMap(), pinned = pinned.isChecked)
                    .withCount(newCount)
                store.stats = store.stats.save(old, element)
                return true
            }
        }
        return false
    }

    private fun saveAndNext() {
        if (!save()) return
        Toast.makeText(this, getString(R.string.saved, clean(name.text)), Toast.LENGTH_SHORT).show()
        name.setText("")
        count.setText("")
        pinned.isChecked = false
        name.requestFocus()
    }

    private fun askDelete() {
        AlertDialog.Builder(this)
            .setMessage(getString(R.string.delete_element, old))
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.delete) { _, _ ->
                store.stats = store.stats.deleteElement(old!!)
                finish()
            }
            .show()
    }

    companion object {
        const val OLD_NAME = "old_name"
        const val NEW_NAME = "new_name"
        private const val VALUES = "values"
    }
}

/** Shows [message] at the field and moves there. */
fun EditText.fail(message: Int) {
    error = context.getString(message)
    requestFocus()
}
