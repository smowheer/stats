package io.github.smowheer.stats

import android.app.Activity
import android.content.Context
import android.util.AtomicFile
import java.io.File

/** Keeps the data of one collection in one text file on the phone. Opening it reads the file. */
class Store(context: Context, name: String = FILE) {
    private val file = AtomicFile(File(context.filesDir, name))

    /** Setting this saves it. If saving fails, the old data stays, here and in the file. */
    var stats: Stats = file.text()?.let { Stats.fromText(it) } ?: Stats()
        set(value) {
            file.replace(value.toText())
            field = value
        }

    companion object {
        /** The file of the first collection. Before there were collections, it was the only one. */
        const val FILE = "stats.txt"

        /** Tells a screen which collection it belongs to, by the name of its file. */
        const val COLLECTION = "collection"
    }
}

/** The collection that this screen was opened for. */
fun Activity.openStore() = Store(this, intent.getStringExtra(Store.COLLECTION) ?: Store.FILE)

/** The content, or null if there is no file yet. */
fun AtomicFile.text(): String? = if (baseFile.exists()) String(readFully()) else null

/** Writes the whole file or, if that fails, leaves it as it was. */
fun AtomicFile.replace(text: String) {
    val out = startWrite()
    try {
        out.write(text.toByteArray())
    } catch (e: Exception) {
        failWrite(out)
        throw e
    }
    finishWrite(out)
}
