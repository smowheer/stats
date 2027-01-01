package io.github.smowheer.stats

import android.app.Activity
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast

/** Adds many elements from a text, and shows beforehand what will be added. */
class BatchActivity : Activity() {
    private lateinit var store: Store
    private lateinit var separator: EditText
    private lateinit var text: EditText
    private var lines = emptyList<BatchLine>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_batch)
        store = openStore()
        separator = findViewById(R.id.separator)
        text = findViewById(R.id.text)
        val watcher = object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) = refresh()
        }
        separator.addTextChangedListener(watcher)
        text.addTextChangedListener(watcher)
        findViewById<Button>(R.id.add).setOnClickListener { add() }
        refresh()
    }

    private fun refresh() {
        lines = readBatch(text.text.toString(), separator.text.toString(), store.stats)
        val new = lines.mapNotNull { it.element }
        val problems = lines.filter { it.problem != null }
        findViewById<Button>(R.id.add).apply {
            isEnabled = new.isNotEmpty()
            alpha = if (isEnabled) 1f else 0.4f
            text = getString(R.string.batch_add, new.size)
        }
        val summary = mutableListOf<String>()
        new.firstOrNull()?.let { summary += getString(R.string.batch_first, it.name, it.count) }
        val withoutCount = lines.count { it.element != null && !it.hasCount }
        if (withoutCount > 0) summary += getString(R.string.batch_no_count, withoutCount)
        if (problems.isNotEmpty()) summary += getString(R.string.batch_problems, problems.size)
        problems.take(SHOWN).mapTo(summary) {
            getString(R.string.batch_problem, it.number, it.text.trim(), getString(it.problem!!.text))
        }
        if (problems.size > SHOWN) summary += getString(R.string.batch_more, problems.size - SHOWN)
        findViewById<TextView>(R.id.summary).text = summary.joinToString("\n")
    }

    /** Adds what can be added. The other lines stay in the text. */
    private fun add() {
        val new = lines.mapNotNull { it.element }
        val rest = lines.filter { it.problem != null }.joinToString("\n") { it.text }
        store.stats = store.stats.copy(elements = store.stats.elements + new)
        Toast.makeText(this, getString(R.string.batch_added, new.size), Toast.LENGTH_SHORT).show()
        if (rest.isEmpty()) finish() else text.setText(rest)
    }

    private companion object {
        const val SHOWN = 4
    }
}
