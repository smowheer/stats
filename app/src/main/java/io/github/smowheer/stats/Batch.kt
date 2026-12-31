package io.github.smowheer.stats

import java.util.Locale

/** Why a line of a list can't be added. */
enum class Problem(val text: Int) {
    NO_NAME(R.string.problem_name),
    NO_COUNT(R.string.problem_count),
    EXISTS(R.string.problem_exists),
}

/** A line of a list. It has either the [element] that it describes, or a [problem]. */
class BatchLine(val number: Int, val text: String, val hasCount: Boolean, val element: Element?, val problem: Problem?)

/**
 * Reads a list with a name, [separator] and a count on each line. A line without a count counts 0. Empty
 * lines are left out. A name that is in [stats] or earlier in the list is a problem.
 */
fun readBatch(text: String, separator: String, stats: Stats): List<BatchLine> {
    // Spaces around a visible separator don't matter. A keyboard on a phone has no tab.
    val mark = if (separator == "\\t") "\t" else separator.trim(' ').ifEmpty { separator.take(1) }
    val names = stats.elements.mapTo(mutableSetOf()) { it.name.lowercase(Locale.ROOT) }
    return text.lines().mapIndexedNotNull { index, line ->
        if (line.isBlank()) return@mapIndexedNotNull null
        val content = line.trim()
        var at = if (mark.isEmpty()) -1 else content.lastIndexOf(mark)
        // A space may also be part of a name without a count.
        if (at >= 0 && mark.isBlank() && content.substring(at).none { it.isDigit() }) at = -1
        val name = clean(if (at < 0) content else content.substring(0, at))
        val typed = if (at < 0) "" else content.substring(at + mark.length).trim()
        val count = if (typed.isEmpty()) 0 else typed.toLongOrNull()?.takeIf { it >= 0 }
        val problem = when {
            name.isEmpty() -> Problem.NO_NAME
            count == null -> Problem.NO_COUNT
            !names.add(name.lowercase(Locale.ROOT)) -> Problem.EXISTS
            else -> null
        }
        BatchLine(index + 1, line, typed.isNotEmpty(), if (problem == null) Element(name, count!!) else null, problem)
    }
}
