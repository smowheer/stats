package io.github.smowheer.stats

import java.util.Locale

/** Why a line of a list can't be added. */
enum class Problem(val text: Int) {
    NO_SEPARATOR(R.string.problem_separator),
    NO_NAME(R.string.problem_name),
    NO_COUNT(R.string.problem_count),
    EXISTS(R.string.problem_exists),
}

/** A line of a list. It has either the [element] that it describes, or a [problem]. */
class BatchLine(val number: Int, val text: String, val element: Element?, val problem: Problem?)

/**
 * Reads a list with a name, [separator] and a count on each line. Empty lines are left out. A name that
 * is in [stats] or earlier in the list is a problem.
 */
fun readBatch(text: String, separator: String, stats: Stats): List<BatchLine> {
    // Spaces around a visible separator don't matter. A keyboard on a phone has no tab.
    val mark = if (separator == "\\t") "\t" else separator.trim(' ').ifEmpty { separator.take(1) }
    val names = stats.elements.mapTo(mutableSetOf()) { it.name.lowercase(Locale.ROOT) }
    return text.lines().mapIndexedNotNull { index, line ->
        if (line.isBlank()) return@mapIndexedNotNull null
        val content = line.trim()
        val at = if (mark.isEmpty()) -1 else content.lastIndexOf(mark)
        val name = if (at < 0) "" else clean(content.substring(0, at))
        val count = if (at < 0) null else content.substring(at + mark.length).trim().toLongOrNull()?.takeIf { it >= 0 }
        val problem = when {
            at < 0 -> Problem.NO_SEPARATOR
            name.isEmpty() -> Problem.NO_NAME
            count == null -> Problem.NO_COUNT
            !names.add(name.lowercase(Locale.ROOT)) -> Problem.EXISTS
            else -> null
        }
        BatchLine(index + 1, line, if (problem == null) Element(name, count!!) else null, problem)
    }
}
