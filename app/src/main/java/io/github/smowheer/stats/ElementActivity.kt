package io.github.smowheer.stats

import android.app.Activity
import android.app.AlertDialog
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast

/** Adds an element, or edits the one called [OLD_NAME]. All categories are on this one screen. */
class ElementActivity : Activity() {
    private lateinit var store: Store
    private lateinit var name: EditText
    private lateinit var count: EditText
    private val chosen = mutableMapOf<String, String>()
    private var old: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_element)
        store = Store(this)
        name = findViewById(R.id.name)
        count = findViewById(R.id.count)

        old = intent.getStringExtra(OLD_NAME)
        val element = old?.let { store.stats.element(it) }
        if (old != null && element == null) return finish()
        if (element != null) {
            chosen += element.values
            name.setText(element.name)
            count.setText(element.count.toString())
        } else {
            name.setText(intent.getStringExtra(NEW_NAME))
            intent.getBundleExtra(VALUES)?.let { values ->
                for (category in values.keySet()) values.getString(category)?.let { chosen[category] = it }
            }
            if (name.text.isEmpty()) name.requestFocus()
        }
        savedInstanceState?.getBundle(VALUES)?.let { values ->
            chosen.clear()
            for (category in values.keySet()) values.getString(category)?.let { chosen[category] = it }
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
        state.putBundle(VALUES, Bundle().apply { chosen.forEach { (category, value) -> putString(category, value) } })
    }

    private fun showCategories() {
        val groups = findViewById<ViewGroup>(R.id.groups)
        groups.removeAllViews()
        findViewById<View>(R.id.no_categories).visibility =
            if (store.stats.categories.isEmpty()) View.VISIBLE else View.GONE
        for (category in store.stats.categories) showValues(addChipGroup(groups, category.name), category.name)
    }

    private fun showValues(chips: ViewGroup, category: String) {
        chips.removeAllViews()
        for (value in store.stats.category(category)!!.values) {
            addChip(chips, value, chosen[category] == value) { now ->
                if (now) chosen[category] = value else chosen.remove(category)
                chips.post { showValues(chips, category) }
            }
        }
        val add = layoutInflater.inflate(R.layout.chip_add, chips, false)
        add.contentDescription = getString(R.string.new_value_title, category)
        add.setOnClickListener { askNewValue(chips, category) }
        chips.addView(add)
    }

    private fun askNewValue(chips: ViewGroup, category: String) {
        val view = layoutInflater.inflate(R.layout.dialog_value, null)
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.new_value_title, category))
            .setView(view)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.add) { _, _ ->
                val existing = store.stats.category(category)!!.values
                val typed = splitValues(view.findViewById<EditText>(R.id.value).text)
                val new = typed.filter { value -> existing.none { same(it, value) } }
                if (new.isNotEmpty()) {
                    store.stats = store.stats.saveCategory(category, category, existing.map { it to it } + new.map { null to it })
                }
                typed.firstOrNull()?.let { value ->
                    chosen[category] = store.stats.category(category)!!.values.first { same(it, value) }
                }
                showValues(chips, category)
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
                val element = before.copy(name = newName, values = chosen.toMap()).withCount(newCount)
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
        const val VALUES = "values"
    }
}

/** Shows [message] at the field and moves there. */
fun EditText.fail(message: Int) {
    error = context.getString(message)
    requestFocus()
}
