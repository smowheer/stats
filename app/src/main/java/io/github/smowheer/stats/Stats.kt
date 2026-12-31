package io.github.smowheer.stats

import java.text.Collator
import java.text.Normalizer
import java.time.OffsetDateTime
import java.time.format.DateTimeParseException
import java.util.Locale

/** Something the user defined to describe elements with, such as "Color" with "red" and "green". */
data class Category(val name: String, val values: List<String>)

/**
 * Something that is counted. [values] maps the name of a category to the value chosen in it. [times] are
 * the moments of the counts, oldest first. A typed count has none, so there can be fewer than [count].
 */
data class Element(
    val name: String,
    val count: Long = 0,
    val values: Map<String, String> = emptyMap(),
    val times: List<OffsetDateTime> = emptyList(),
) {
    /** Sets a typed count. If it is below the number of times, the latest ones are dropped. */
    fun withCount(new: Long): Element =
        copy(count = new, times = if (new < times.size) times.take(new.toInt()) else times)
}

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

    fun countUp(name: String, at: OffsetDateTime): Stats =
        change(name) { it.copy(count = it.count + 1, times = it.times + at) }

    /** Takes back the latest count, but never goes below 0. */
    fun countDown(name: String): Stats =
        change(name) { if (it.count == 0L) it else it.copy(count = it.count - 1, times = it.times.dropLast(1)) }

    private fun change(name: String, change: (Element) -> Element): Stats =
        copy(elements = elements.map { if (it.name == name) change(it) else it })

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
            element.times.forEach { line(listOf("counted", it.toString())) }
        }
    }

    companion object {
        private const val HEADER = "stats 2"

        /** Written by version 0.1. The same, but without times. */
        private const val OLD_HEADER = "stats 1"

        /** Reads what [toText] wrote. Throws [FormatException] for anything else. */
        fun fromText(text: String): Stats = read(text) { _, _ -> }

        /**
         * Reads a file that a person may have written or changed. It also has to fulfill everything the
         * screens ensure: names are unique, and elements use only values that their categories have.
         */
        fun import(text: String): Stats = read(text.removePrefix("\uFEFF")) { before, new ->
            when (new) {
                is Category -> {
                    val values = new.values.map { it.lowercase(Locale.ROOT) }
                    before.category(new.name) == null && isClean(new.name) &&
                        new.values.all { isClean(it) && ',' !in it } && values.distinct() == values
                }
                is Element -> before.element(new.name) == null && isClean(new.name) &&
                    new.values.all { (category, value) ->
                        before.categories.any { it.name == category && value in it.values }
                    }
                else -> true
            }.let { require(it) }
        }

        private fun isClean(text: String) = text.isNotEmpty() && text == clean(text)

        /** Calls [check] with the data so far and each new category or element. It throws to refuse it. */
        private fun read(text: String, check: (Stats, Any) -> Unit): Stats {
            val lines = text.lines()
            if (lines.first() != HEADER && lines.first() != OLD_HEADER) throw FormatException(1)
            val categories = mutableListOf<Category>()
            val elements = mutableListOf<Element>()
            var times = mutableListOf<OffsetDateTime>()
            val soFar = Stats(categories, elements)
            lines.forEachIndexed { index, line ->
                if (index == 0 || line.isBlank()) return@forEachIndexed
                val parts = line.split('\t')
                try {
                    when (parts[0]) {
                        "category" -> {
                            require(parts.size >= 2)
                            val category = Category(parts[1], parts.drop(2))
                            check(soFar, category)
                            categories += category
                        }
                        "element" -> {
                            require(parts.size >= 3 && parts.size % 2 == 1)
                            // The lines that follow add to this element's times.
                            times = mutableListOf()
                            val values = parts.drop(3).chunked(2).associate { it[0] to it[1] }
                            val element = Element(parts[1], parts[2].toLong(), values, times)
                            require(element.count >= 0)
                            check(soFar, element)
                            elements += element
                        }
                        "counted" -> {
                            require(parts.size == 2 && elements.isNotEmpty())
                            times += OffsetDateTime.parse(parts[1])
                            require(times.size <= elements.last().count)
                        }
                        else -> throw IllegalArgumentException()
                    }
                } catch (_: IllegalArgumentException) {
                    throw FormatException(index + 1)
                } catch (_: DateTimeParseException) {
                    throw FormatException(index + 1)
                }
            }
            return soFar
        }
    }
}

/** The text is not in the format of ADR-0002. [line] is the first wrong line, counted from 1. */
class FormatException(val line: Int) : Exception("Line $line")

/** Names and values are single lines without tabs, because the file uses both to separate them. */
fun clean(text: CharSequence): String = text.replace(Regex("\\s+"), " ").trim()

/** "a, c,f" becomes a, c and f. */
fun splitValues(text: CharSequence): List<String> =
    text.split(',').map { clean(it) }.filter { it.isNotEmpty() }.distinctBy { it.lowercase(Locale.ROOT) }

fun same(a: String, b: String): Boolean = a.lowercase(Locale.ROOT) == b.lowercase(Locale.ROOT)

private val ACCENTS = Regex("\\p{Mn}+")

private fun searchable(text: String): String =
    Normalizer.normalize(clean(text), Normalizer.Form.NFD).replace(ACCENTS, "").lowercase(Locale.ROOT)
