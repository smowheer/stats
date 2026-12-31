package io.github.smowheer.stats

import android.content.Context
import android.util.AtomicFile
import java.io.File

/** Keeps the data in one text file on the phone. Opening it reads the file. */
class Store(context: Context) {
    private val file = AtomicFile(File(context.filesDir, FILE))

    /** Setting this saves it. If saving fails, the old data stays, here and in the file. */
    var stats: Stats = if (file.baseFile.exists()) Stats.fromText(String(file.readFully())) else Stats()
        set(value) {
            val out = file.startWrite()
            try {
                out.write(value.toText().toByteArray())
            } catch (e: Exception) {
                file.failWrite(out)
                throw e
            }
            file.finishWrite(out)
            field = value
        }

    companion object {
        const val FILE = "stats.txt"
    }
}
