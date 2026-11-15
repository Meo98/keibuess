package ch.meo.keibuess.core

import android.content.Context
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Einfaches Fahrtenlog in eine Datei (für den Feldtest) und nach logcat. */
object Log {
    private var file: File? = null
    private val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.ROOT)
    private const val MAX_BYTES = 1_000_000L

    fun init(ctx: Context) { file = File(ctx.filesDir, "keibuess.log") }

    @Synchronized
    fun i(msg: String) {
        android.util.Log.i("KeiBuess", msg)
        val f = file ?: return
        if (f.length() > MAX_BYTES) f.renameTo(File(f.parentFile, "keibuess.old.log"))
        f.appendText("${fmt.format(Date())}  $msg\n")
    }

    fun tail(lines: Int = 300): String =
        file?.takeIf { it.exists() }?.readLines()?.takeLast(lines)?.reversed()?.joinToString("\n") ?: "(leer)"
}
