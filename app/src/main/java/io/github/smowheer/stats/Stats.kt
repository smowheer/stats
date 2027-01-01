package io.github.smowheer.stats

import java.text.Collator
import java.text.Normalizer
import java.time.OffsetDateTime
import java.time.format.DateTimeParseException
import java.util.Locale

/**
 * Something the user defined to describe elements with, such as "Color" with "red" and "green". With a
 * [parent] it is a subcategory, and applies only to elements that have this value. An element has only one
 * of the values, unless [several] are allowed.
 */
data class Category(
    val name: String,
    val values: List<String>,
    val parent: Parent? = null,
    val several: Boolean = false,
) {
    val title: String get() = if (parent == null) name else "${parent.value} › $name"

    /**
     * The values without the name of the category, by the full value: "small A" is "small" in the category
     * "A". All stay as they are if two would look the same.
     */
    val shortValues: Map<String, String> by lazy {
        val short = values.associateWith { value ->
            value.split(' ').filterNot { same(it, name) }.joinToString(" ").ifEmpty { value }
        }
        if (short.values.distinctBy { it.lowercase(Locale.ROOT) }.size == values.size) short
        else values.associateWith { it }
    }
}

/** One [value] of the category called [category]. */
data class Parent(val category: String, val value: String)

/**
 * Something that is counted. [values] maps the name of a category to what is chosen in it. [times] are
 * the moments of the counts, oldest first. A typed count has none, so there can be fewer than [count].
 * A [pinned] element is at the top of the list.
 */
data class Element(
    val name: String,
    val count: Long = 0,
    val values: Values = emptyMap(),
    val times: List<OffsetDateTime> = emptyList(),
    val pinned: Boolean = false,
) {
    /** What is chosen in [category], in its order. */
    fun chosen(category: Category): List<String> = category.values.filter { it in values[category.name].orEmpty() }

    /** Sets a typed count. If it is below the number of times, the latest ones are dropped. */
    fun withCount(new: Long): Element =
        copy(count = new, times = if (new < times.size) times.take(new.toInt()) else times)
}

/**
 * The orders of the list, and whether each is [descending] until the user changes that. The names are
 * saved, so do not rename them.
 */
enum class Sort(val descending: Boolean) { COUNT(true), NAME(false), LAST(true) }

/** The chosen values by category name. A category without any is left out. */
typealias Values = Map<String, Set<String>>

/** Selected values by category name. A null value selects the elements without a value. */
typealias Filters = Map<String, Set<String?>>

/** All the data of the app. Every change returns a new copy. Subcategories follow their parent. */
data class Stats(val categories: List<Category> = emptyList(), val elements: List<Element> = emptyList()) {

    fun element(name: String): Element? = elements.find { same(it.name, name) }

    fun category(name: String): Category? = categories.find { same(it.name, name) }

    /** The categories that apply to an element with [values]. */
    fun applicable(values: Values): List<Category> {
        val names = mutableSetOf<String>()
        return categories.filter { category ->
            val parent = category.parent
            val applies = parent == null || (parent.category in names && parent.value in values[parent.category].orEmpty())
            if (applies) names += category.name
            applies
        }
    }

    fun subcategories(name: String): List<Category> = categories.filter { it.parent?.category == name }

    /** What the category called [name] can belong to: every value, except its own and those below it. */
    fun possibleParents(name: String?): List<Parent> {
        val below = mutableSetOf<String>()
        return categories.filter { category ->
            (category.name != name && category.parent?.category !in below).also { if (!it) below += category.name }
        }.flatMap { category -> category.values.map { Parent(category.name, it) } }
    }

    fun find(query: String, filters: Filters, sort: Sort, descending: Boolean = sort.descending): List<Element> {
        val wanted = searchable(query)
        val alphabet = Collator.getInstance()
        val byName = Comparator<Element> { a, b -> alphabet.compare(a.name, b.name) }
        val order = when (sort) {
            Sort.COUNT -> compareBy<Element> { it.count }
            Sort.NAME -> byName
            Sort.LAST -> compareBy { it.times.lastOrNull()?.toInstant() }
        }
        val directed = if (descending) order.reversed() else order
        // What was never counted is last in both directions, and names decide between equals.
        val untimed = compareBy<Element> { sort == Sort.LAST && it.times.isEmpty() }
        return elements
            .filter { element ->
                searchable(element.name).contains(wanted) &&
                    filters.all { (category, values) -> values.isEmpty() || matches(element, category, values) }
            }
            .sortedWith(compareByDescending<Element> { it.pinned }.then(untimed).then(directed).then(byName))
    }

    /** How many elements the filter for [value] finds. Null counts the elements without a value. */
    fun countWith(category: Category, value: String?): Int =
        elements.count { matches(it, category.name, setOf(value)) }

    /** How many categories [category] is below. */
    fun depth(category: Category): Int = category.parent?.let { 1 + depth(category(it.category)!!) } ?: 0

    private fun matches(element: Element, category: String, wanted: Set<String?>): Boolean {
        val values = element.values[category] ?: return null in wanted && applicable(element.values).any { it.name == category }
        return values.any { it in wanted }
    }

    fun countUp(name: String, at: OffsetDateTime): Stats =
        change(name) { it.copy(count = it.count + 1, times = it.times + at) }

    /** Takes back the latest count, but never goes below 0. */
    fun countDown(name: String): Stats =
        change(name) { if (it.count == 0L) it else it.copy(count = it.count - 1, times = it.times.dropLast(1)) }

    private fun change(name: String, change: (Element) -> Element): Stats =
        copy(elements = elements.map { if (it.name == name) change(it) else it })

    /** Adds [element], or replaces the one called [old]. Values that don't apply to it are dropped. */
    fun save(old: String?, element: Element): Stats {
        val new = onlyApplicable(element)
        return copy(elements = if (old == null) elements + new else elements.map { if (it.name == old) new else it })
    }

    private fun onlyApplicable(element: Element): Element {
        val names = applicable(element.values).map { it.name }
        return element.copy(values = element.values.filterKeys { it in names })
    }

    /**
     * Adds what [other] has and this doesn't. Nothing that is here changes: an element whose name exists is
     * skipped, and a category that exists only gets its missing values.
     */
    fun add(other: Stats): Stats {
        val all = categories.toMutableList()
        fun here(name: String) = all.first { same(it.name, name) }
        fun here(category: Category, value: String) = category.values.first { same(it, value) }
        for (new in other.categories) {
            val at = all.indexOfFirst { same(it.name, new.name) }
            if (at < 0) {
                all += new.copy(parent = new.parent?.let { Parent(here(it.category).name, here(here(it.category), it.value)) })
            } else {
                val old = all[at]
                all[at] = old.copy(values = old.values + new.values.filter { value -> old.values.none { same(it, value) } })
            }
        }
        val merged = copy(categories = inOrder(all))
        val names = elements.mapTo(mutableSetOf()) { it.name.lowercase(Locale.ROOT) }
        val added = other.elements.filter { it.name.lowercase(Locale.ROOT) !in names }.map { element ->
            // The same name may be written with other capitals here.
            val values = element.values.entries.associate { (name, chosen) ->
                here(name).let { category -> category.name to chosen.mapTo(mutableSetOf()) { here(category, it) } }
            }
            merged.onlyApplicable(element.copy(values = values))
        }
        // Otherwise an element would lose what it has in the file.
        val several = merged.categories.map { it.copy(several = it.several || added.hasSeveral(it.name)) }
        return Stats(several, elements + added)
    }

    fun deleteElement(name: String): Stats = copy(elements = elements.filter { it.name != name })

    /**
     * Adds a category, or replaces the one called [old]. Each entry of [values] is a value's old name,
     * or null for a new value, and its new name. Elements and subcategories follow renamed values.
     * Elements lose removed ones. A value with subcategories must not be removed. [several] must not become
     * false while an element has several values.
     */
    fun saveCategory(
        old: String?,
        name: String,
        values: List<Pair<String?, String>>,
        parent: Parent?,
        several: Boolean = old?.let { category(it)?.several } ?: false,
    ): Stats {
        val category = Category(name, values.map { it.second }, parent, several)
        if (old == null) return copy(categories = inOrder(categories + category))
        val renamed = values.mapNotNull { (from, to) -> from?.let { it to to } }.toMap()
        val new = Stats(
            inOrder(
                categories.map {
                    when {
                        it.name == old -> category
                        it.parent?.category == old -> it.copy(parent = Parent(name, renamed.getValue(it.parent.value)))
                        else -> it
                    }
                },
            ),
            elements.map { element ->
                val kept = element.values[old].orEmpty().mapNotNullTo(mutableSetOf()) { renamed[it] }
                val others = element.values - old
                element.copy(values = if (kept.isEmpty()) others else others + (name to kept))
            },
        )
        // The category may now belong to another value, so it no longer applies to every element that had it.
        return new.copy(elements = new.elements.map { new.onlyApplicable(it) })
    }

    /** Sorts the categories like [names]. Subcategories stay with the value they belong to. */
    fun reorderCategories(names: List<String>): Stats =
        copy(categories = inOrder(categories.sortedBy { names.indexOf(it.name) }))

    /** Puts subcategories after the category they belong to, in the order of its values. */
    private fun inOrder(all: List<Category>): List<Category> {
        fun withSubcategories(category: Category): List<Category> =
            listOf(category) + all.filter { it.parent?.category == category.name }
                .sortedBy { category.values.indexOf(it.parent!!.value) }.flatMap { withSubcategories(it) }
        return all.filter { it.parent == null }.flatMap { withSubcategories(it) }
    }

    /** How many elements have fewer values than in [before]. */
    fun elementsWithLosses(before: Stats): Int =
        elements.zip(before.elements).count { (new, old) -> new.values.total() < old.values.total() }

    fun deleteCategory(name: String): Stats = Stats(
        categories.filter { it.name != name },
        elements.map { it.copy(values = it.values - name) },
    )

    /** The text that is saved. See ADR-0002 for the format. */
    fun toText(): String = buildString {
        fun line(parts: List<String>) = append(parts.joinToString("\t")).append('\n')
        line(listOf(HEADER))
        categories.forEach { category ->
            val start = category.parent?.let { listOf("subcategory", it.category, it.value) } ?: listOf("category")
            line(start + category.name + category.values)
            if (category.several) line(listOf("several"))
        }
        elements.forEach { element ->
            line(
                listOf("element", element.name, element.count.toString()) +
                    element.values.flatMap { (category, chosen) -> chosen.flatMap { listOf(category, it) } },
            )
            if (element.pinned) line(listOf("pinned"))
            element.times.forEach { line(listOf("counted", it.toString())) }
        }
    }

    companion object {
        private const val HEADER = "stats 5"

        /**
         * Older versions had no times (1), no subcategories (2), no pins (3), and only one value of each
         * category (4). The rest is the same.
         */
        private val OLD_HEADERS = listOf("stats 1", "stats 2", "stats 3", "stats 4")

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
                    before.applicable(new.values).let { categories ->
                        new.values.all { (name, chosen) ->
                            categories.any { it.name == name && it.values.containsAll(chosen) && (it.several || chosen.size == 1) }
                        }
                    }
                else -> true
            }.let { require(it) }
        }

        private fun isClean(text: String) = text.isNotEmpty() && text == clean(text)

        /** Calls [check] with the data so far and each new category or element. It throws to refuse it. */
        private fun read(text: String, check: (Stats, Any) -> Unit): Stats {
            val lines = text.lines()
            if (lines.first() != HEADER && lines.first() !in OLD_HEADERS) throw FormatException(1)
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
                        "subcategory" -> {
                            require(parts.size >= 4)
                            val category = Category(parts[3], parts.drop(4), Parent(parts[1], parts[2]))
                            require(categories.any { it.name == parts[1] && parts[2] in it.values })
                            check(soFar, category)
                            categories += category
                        }
                        "several" -> {
                            require(parts.size == 1 && categories.isNotEmpty() && elements.isEmpty())
                            categories += categories.removeAt(categories.size - 1).copy(several = true)
                        }
                        "element" -> {
                            require(parts.size >= 3 && parts.size % 2 == 1)
                            // The lines that follow add to this element's times.
                            times = mutableListOf()
                            val values = parts.drop(3).chunked(2).groupBy({ it[0] }, { it[1] }).mapValues { it.value.toSet() }
                            val element = Element(parts[1], parts[2].toLong(), values, times)
                            require(element.count >= 0)
                            check(soFar, element)
                            elements += element
                        }
                        "pinned" -> {
                            require(parts.size == 1 && elements.isNotEmpty())
                            elements += elements.removeAt(elements.size - 1).copy(pinned = true)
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
            return Stats(soFar.inOrder(categories), elements)
        }
    }
}

/** How many values are chosen in all categories together. */
fun Values.total(): Int = values.sumOf { it.size }

/** Whether any of them has more than one value in [category]. */
fun List<Element>.hasSeveral(category: String): Boolean = any { it.values[category].orEmpty().size > 1 }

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
