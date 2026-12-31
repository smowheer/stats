package io.github.smowheer.stats

import android.annotation.SuppressLint
import android.app.Activity
import android.app.AlertDialog
import android.graphics.Rect
import android.os.Bundle
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.EditText
import android.widget.TextView

/** Adds a category, or edits the one called [OLD_NAME]. Nothing changes until it is saved. */
class CategoryActivity : Activity() {
    private lateinit var store: Store
    private lateinit var name: EditText
    private lateinit var newValues: EditText

    /** One row for each value, in their order. The tag is the value that it started as, or null for a new one. */
    private lateinit var list: ViewGroup
    private var old: String? = null
    private var parent: Parent? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_category)
        store = Store(this)
        name = findViewById(R.id.name)
        newValues = findViewById(R.id.new_values)
        list = findViewById(R.id.value_list)

        old = intent.getStringExtra(OLD_NAME)
        val category = old?.let { store.stats.category(it) }
        if (old != null && category == null) return finish()
        name.setText(category?.name)
        category?.values?.forEach { addRow(it, list.childCount) }
        parent = category?.parent

        findViewById<TextView>(R.id.title).setText(if (old == null) R.string.new_category else R.string.edit_category)
        findViewById<View>(R.id.applies_to).apply {
            visibility = if (store.stats.possibleParents(old).isEmpty()) View.GONE else View.VISIBLE
            setOnClickListener { chooseParent() }
        }
        showParent()
        findViewById<View>(R.id.save).setOnClickListener { save() }
        findViewById<View>(R.id.delete).apply {
            visibility = if (old == null) View.GONE else View.VISIBLE
            setOnClickListener { delete() }
        }
    }

    private fun describe(parent: Parent?) =
        if (parent == null) getString(R.string.all_elements)
        else getString(R.string.only_value, parent.category, parent.value)

    private fun showParent() {
        findViewById<Button>(R.id.applies_to).text = getString(R.string.applies_to, describe(parent))
    }

    private fun chooseParent() {
        val choices = listOf(null) + store.stats.possibleParents(old)
        AlertDialog.Builder(this)
            .setTitle(R.string.applies_to_title)
            .setSingleChoiceItems(choices.map { describe(it) }.toTypedArray(), choices.indexOf(parent)) { dialog, at ->
                parent = choices[at]
                showParent()
                dialog.dismiss()
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun addRow(value: String?, at: Int): EditText {
        val row = layoutInflater.inflate(R.layout.value_row, list, false)
        row.tag = value
        val field = row.findViewById<EditText>(R.id.value)
        field.setText(value)
        row.findViewById<View>(R.id.remove).apply {
            contentDescription = getString(R.string.remove_value, value.orEmpty())
            setOnClickListener { remove(row) }
        }
        row.findViewById<View>(R.id.insert).apply {
            contentDescription = getString(R.string.insert_value, value.orEmpty())
            setOnClickListener {
                addRow(null, list.indexOfChild(row) + 1).apply {
                    requestFocus()
                    post { getSystemService(InputMethodManager::class.java).showSoftInput(this, 0) }
                }
            }
        }
        makeDraggable(row)
        list.addView(row, at)
        return field
    }

    private fun remove(row: View) {
        val value = row.tag as String?
        val below = if (value == null) emptyList() else store.stats.subcategories(old!!).filter { it.parent!!.value == value }
        if (below.isEmpty()) list.removeView(row) else tellSubcategories(value!!, below)
    }

    private fun tellSubcategories(what: String, below: List<Category>) {
        AlertDialog.Builder(this)
            .setMessage(getString(R.string.has_subcategories, what, below.joinToString { it.name }))
            .setPositiveButton(R.string.close, null)
            .show()
    }

    /** While the handle is held, the row trades places with each neighbor whose middle the finger passes. */
    @SuppressLint("ClickableViewAccessibility")
    private fun makeDraggable(row: View) {
        val place = IntArray(2)
        row.findViewById<View>(R.id.drag).setOnTouchListener { handle, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    handle.parent.requestDisallowInterceptTouchEvent(true)
                    row.alpha = 0.5f
                }
                // After a swap, positions are only right again once the list is laid out.
                MotionEvent.ACTION_MOVE -> if (!list.isLayoutRequested) {
                    list.getLocationOnScreen(place)
                    val finger = event.rawY - place[1]
                    val at = list.indexOfChild(row)
                    val previous = list.getChildAt(at - 1)
                    val next = list.getChildAt(at + 1)
                    if (previous != null && finger < previous.middle) {
                        list.removeView(previous)
                        list.addView(previous, at)
                    } else if (next != null && finger > next.middle) {
                        list.removeView(next)
                        list.addView(next, at)
                    }
                    // Scrolls a long list along with the finger.
                    row.requestRectangleOnScreen(Rect(0, -row.height, row.width, row.height * 2))
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> row.alpha = 1f
            }
            true
        }
    }

    private val View.middle get() = (top + bottom) / 2

    private fun save() {
        val newName = clean(name.text)
        val existing = store.stats.category(newName)
        if (newName.isEmpty()) return name.fail(R.string.error_name)
        if (existing != null && existing.name != old) return name.fail(R.string.error_exists)

        val values = mutableListOf<Pair<String?, String>>()
        for (row in List(list.childCount) { list.getChildAt(it) }) {
            val value = row.tag as String?
            val field = row.findViewById<EditText>(R.id.value)
            val text = clean(field.text)
            if (value != null && (text.isEmpty() || ',' in text)) return field.fail(R.string.error_value)
            for (new in if (value == null) splitValues(text) else listOf(text)) {
                if (values.any { same(it.second, new) }) return field.fail(R.string.error_value_exists)
                values += value to new
            }
        }
        for (text in splitValues(newValues.text)) {
            if (values.any { same(it.second, text) }) return newValues.fail(R.string.error_value_exists)
            values += null to text
        }

        val stats = store.stats.saveCategory(old, newName, values, parent)
        val affected = if (old == null) 0 else stats.elementsWithLosses(store.stats)
        if (affected == 0) finishWith(stats)
        else confirm(getString(R.string.removes_values, affected), R.string.save) { finishWith(stats) }
    }

    private fun delete() {
        val below = store.stats.subcategories(old!!)
        if (below.isNotEmpty()) return tellSubcategories(old!!, below)
        confirm(getString(R.string.delete_category, old), R.string.delete) {
            finishWith(store.stats.deleteCategory(old!!))
        }
    }

    private fun confirm(message: String, button: Int, action: () -> Unit) {
        AlertDialog.Builder(this)
            .setMessage(message)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(button) { _, _ -> action() }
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
