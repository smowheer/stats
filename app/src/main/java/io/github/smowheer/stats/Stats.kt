package io.github.smowheer.stats

import java.text.Collator
import java.text.Normalizer
import java.util.Locale

/** Something the user defined to describe elements with, such as "Color" with "red" and "green". */
data class Category(val name: String, val values: List<String>)

/** Something that is counted. [values] maps the name of a category to the value chosen in it. */
data class Element(val name: String, val count: Long = 0, val values: Map<String, String> = emptyMap())

enum class Sort { COUNT, NAME }

/** Selected values by category name. A null value selects the elements without a value. */
typealias Filters = Map<String, Set<String?>>

/** All the data of the app. Every change returns a new copy. */
data class Stats(val categories: List<Category> = emptyList(), val elements: List<Element> = emptyList()) {

    fun element(name: String): Element? = elements.find { same(it.name, name) }

    fun category(name: String): Category? = categories.find { same(it.name, name) }

    fun find(query: String, filters: Filters, sort: Sort): List<Element> {
        val wanted = searchable(query)
        val alphabet = Collator.getInstance()
        val byName = Comparator<Element> { a, b -> alphabet.compare(a.name, b.name) }
        return elements
            .filter { element ->
                searchable(element.name).contains(wanted) &&
                    filters.all { (category, values) -> values.isEmpty() || element.values[category] in values }
            }
            .sortedWith(if (sort == Sort.NAME) byName else compareByDescending<Element> { it.count }.then(byName))
    }

    /** Changes a count by [by], but never below 0. */
    fun count(name: String, by: Long): Stats = copy(
        elements = elements.map { if (it.name == name) it.copy(count = maxOf(0, it.count + by)) else it },
    )

    /** Adds [element], or replaces the one called [old]. */
    fun save(old: String?, element: Element): Stats = copy(
        elements = if (old == null) elements + element else elements.map { if (it.name == old) element else it },
    )

    fun deleteElement(name: String): Stats = copy(elements = elements.filter { it.name != name })

    /**
     * Adds a category, or replaces the one called [old]. Each entry of [values] is a value's old name,
     * or null for a new value, and its new name. Elements follow renamed values and lose removed ones.
     */
    fun saveCategory(old: String?, name: String, values: List<Pair<String?, String>>): Stats {
        val category = Category(name, values.map { it.second })
        if (old == null) return copy(categories = categories + category)
        val renamed = values.mapNotNull { (from, to) -> from?.let { it to to } }.toMap()
        return Stats(
            categories.map { if (it.name == old) category else it },
            elements.map { element ->
                val value = element.values[old]?.let { renamed[it] }
                val others = element.values - old
                element.copy(values = if (value == null) others else others + (name to value))
            },
        )
    }

    fun deleteCategory(name: String): Stats = Stats(
        categories.filter { it.name != name },
        elements.map { it.copy(values = it.values - name) },
    )

    /** The text that is saved. See ADR-0002 for the format. */
    fun toText(): String = buildString {
        fun line(parts: List<String>) = append(parts.joinToString("\t")).append('\n')
        line(listOf(HEADER))
        categories.forEach { line(listOf("category", it.name) + it.values) }
        elements.forEach { element ->
            line(
                listOf("element", element.name, element.count.toString()) +
                    element.values.flatMap { listOf(it.key, it.value) },
            )
        }
    }

    companion object {
        private const val HEADER = "stats 1"

        /** Reads what [toText] wrote. Throws [IllegalArgumentException] for anything else. */
        fun fromText(text: String): Stats {
            val lines = text.lines()
            require(lines.first() == HEADER) { "Unknown format" }
            val categories = mutableListOf<Category>()
            val elements = mutableListOf<Element>()
            for (line in lines.drop(1).filter { it.isNotEmpty() }) {
                val parts = line.split('\t')
                when {
                    parts[0] == "category" && parts.size >= 2 -> categories += Category(parts[1], parts.drop(2))
                    parts[0] == "element" && parts.size >= 3 && parts.size % 2 == 1 -> elements += Element(
                        parts[1], parts[2].toLong(), parts.drop(3).chunked(2).associate { it[0] to it[1] },
                    )
                    else -> throw IllegalArgumentException("Unknown line")
                }
            }
            return Stats(categories, elements)
        }
    }
}

/** Names and values are single lines without tabs, because the file uses both to separate them. */
fun clean(text: CharSequence): String = text.replace(Regex("\\s+"), " ").trim()

/** "a, c,f" becomes a, c and f. */
fun splitValues(text: CharSequence): List<String> =
    text.split(',').map { clean(it) }.filter { it.isNotEmpty() }.distinctBy { it.lowercase(Locale.ROOT) }

fun same(a: String, b: String): Boolean = a.lowercase(Locale.ROOT) == b.lowercase(Locale.ROOT)

private val ACCENTS = Regex("\\p{Mn}+")

private fun searchable(text: String): String =
    Normalizer.normalize(clean(text), Normalizer.Form.NFD).replace(ACCENTS, "").lowercase(Locale.ROOT)
