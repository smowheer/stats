package io.github.smowheer.stats

import android.content.Context
import android.util.AtomicFile
import java.io.File

/** A separate set of elements and categories, which a [Store] keeps in [file]. */
data class StatsCollection(val file: String, val name: String)

/** All collections in the order they were added. There is always at least one. [default] is the file of one of them. */
data class CollectionList(val all: List<StatsCollection>, val default: String) {
    fun find(file: String?): StatsCollection? = all.find { it.file == file }

    fun named(name: String): StatsCollection? = all.find { same(it.name, name) }

    fun rename(file: String, name: String) =
        copy(all = all.map { if (it.file == file) it.copy(name = name) else it })

    /** If this was the default, the first of the others becomes it. */
    fun without(file: String): CollectionList {
        val others = all.filter { it.file != file }
        return CollectionList(others, if (default == file) others.first().file else default)
    }

    fun toText(): String = buildString {
        append(HEADER).append('\n')
        for (collection in all) {
            append("collection\t${collection.file}\t${collection.name}\n")
            if (collection.file == default) append("default\n")
        }
    }

    companion object {
        private const val HEADER = "collections 1"
        private val FILE_NAME = Regex("stats(-\\d+)?\\.txt")

        /** Reads what [toText] wrote. Throws [FormatException] for anything else. */
        fun fromText(text: String): CollectionList {
            val lines = text.lines()
            if (lines.first() != HEADER) throw FormatException(1)
            val all = mutableListOf<StatsCollection>()
            var default: String? = null
            lines.forEachIndexed { index, line ->
                if (index == 0 || line.isBlank()) return@forEachIndexed
                val parts = line.split('\t')
                if (parts.size == 3 && parts[0] == "collection" && FILE_NAME.matches(parts[1]) && all.none { it.file == parts[1] }) {
                    all += StatsCollection(parts[1], parts[2])
                } else if (line == "default" && all.isNotEmpty() && default == null) {
                    default = all.last().file
                } else {
                    throw FormatException(index + 1)
                }
            }
            return CollectionList(all, default ?: throw FormatException(lines.size))
        }
    }
}

/** Knows which collections there are. Before the first change, that is one with the data of older versions. */
class Collections(private val context: Context) {
    private val file = AtomicFile(File(context.filesDir, FILE))

    /** Setting this saves it. */
    var list: CollectionList = file.text()?.let { CollectionList.fromText(it) }
        ?: CollectionList(listOf(StatsCollection(Store.FILE, context.getString(R.string.first_collection))), Store.FILE)
        private set(value) {
            file.replace(value.toText())
            field = value
        }

    /** Adds an empty collection. It never gets a file that exists, whatever that contains. */
    fun add(name: String): StatsCollection {
        val file = generateSequence(2) { it + 1 }.map { "stats-$it.txt" }
            .first { list.find(it) == null && !File(context.filesDir, it).exists() }
        return StatsCollection(file, name).also { list = list.copy(all = list.all + it) }
    }

    fun rename(file: String, name: String) {
        list = list.rename(file, name)
    }

    fun makeDefault(file: String) {
        list = list.copy(default = file)
    }

    /** Deletes the collection with all its data. */
    fun delete(file: String) {
        list = list.without(file)
        AtomicFile(File(context.filesDir, file)).delete()
    }

    companion object {
        const val FILE = "collections.txt"
    }
}
