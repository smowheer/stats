package io.github.smowheer.stats

import android.app.Activity
import android.app.AlertDialog
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.TextView

/** Adds a category, or edits the one called [OLD_NAME]. Nothing changes until it is saved. */
class CategoryActivity : Activity() {
    private lateinit var store: Store
    private lateinit var name: EditText
    private lateinit var newValues: EditText
    private var old: String? = null

    /** The fields of the existing values, with the value that each started as. */
    private val fields = mutableListOf<Pair<String, EditText>>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_category)
        store = Store(this)
        name = findViewById(R.id.name)
        newValues = findViewById(R.id.new_values)

        old = intent.getStringExtra(OLD_NAME)
        val category = old?.let { store.stats.category(it) }
        if (old != null && category == null) return finish()
        name.setText(category?.name)
        category?.values?.forEach { addField(it) }

        findViewById<TextView>(R.id.title).setText(if (old == null) R.string.new_category else R.string.edit_category)
        findViewById<View>(R.id.save).setOnClickListener { save() }
        findViewById<View>(R.id.delete).apply {
            visibility = if (old == null) View.GONE else View.VISIBLE
            setOnClickListener {
                confirm(getString(R.string.delete_category, old)) { store.stats.deleteCategory(old!!) }
            }
        }
    }

    private fun addField(value: String) {
        val list = findViewById<ViewGroup>(R.id.value_list)
        val row = layoutInflater.inflate(R.layout.value_row, list, false)
        val field = row.findViewById<EditText>(R.id.value)
        field.setText(value)
        val entry = value to field
        fields += entry
        row.findViewById<View>(R.id.remove).apply {
            contentDescription = getString(R.string.remove_value, value)
            setOnClickListener {
                fields -= entry
                list.removeView(row)
            }
        }
        list.addView(row)
    }

    private fun save() {
        val newName = clean(name.text)
        val existing = store.stats.category(newName)
        if (newName.isEmpty()) return name.fail(R.string.error_name)
        if (existing != null && existing.name != old) return name.fail(R.string.error_exists)

        val values = mutableListOf<Pair<String?, String>>()
        for ((value, field) in fields) {
            val text = clean(field.text)
            if (text.isEmpty() || ',' in text) return field.fail(R.string.error_value)
            if (values.any { same(it.second, text) }) return field.fail(R.string.error_value_exists)
            values += value to text
        }
        for (text in splitValues(newValues.text)) {
            if (values.any { same(it.second, text) }) return newValues.fail(R.string.error_value_exists)
            values += null to text
        }

        val kept = values.mapNotNull { it.first }
        val affected = store.stats.elements.count { element ->
            old != null && element.values[old!!].let { it != null && it !in kept }
        }
        val change = { store.stats.saveCategory(old, newName, values) }
        if (affected > 0) confirm(getString(R.string.removes_values, affected), change) else finishWith(change())
    }

    private fun confirm(message: String, change: () -> Stats) {
        AlertDialog.Builder(this)
            .setMessage(message)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.delete) { _, _ -> finishWith(change()) }
            .show()
    }

    private fun finishWith(stats: Stats) {
        store.stats = stats
        finish()
    }

    companion object {
        const val OLD_NAME = "old_name"
    }
}
