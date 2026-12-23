package dev.dimension.flare

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import dev.dimension.flare.common.KagariTrace
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors

internal object KagariTraceFile {
    private const val MAX_LINES = 3000

    private val executor = Executors.newSingleThreadExecutor()
    private val lines = ArrayDeque<String>()
    private val timeFormat = SimpleDateFormat("MM-dd HH:mm:ss.SSS", Locale.US)
    private var uri: Uri? = null
    private var pending = false

    fun install(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return
        val appContext = context.applicationContext
        KagariTrace.sink = { message -> append(appContext, message) }
        append(appContext, "app start ${BuildConfig.VERSION_NAME}")
    }

    private fun append(
        context: Context,
        message: String,
    ) {
        synchronized(lines) {
            lines.addLast(timeFormat.format(Date()) + " " + message)
            while (lines.size > MAX_LINES) lines.removeFirst()
            if (pending) return
            pending = true
        }
        executor.execute {
            Thread.sleep(1000)
            val text =
                synchronized(lines) {
                    pending = false
                    lines.joinToString("\n", postfix = "\n")
                }
            runCatching { write(context, text) }
        }
    }

    private fun write(
        context: Context,
        text: String,
    ) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return
        val resolver = context.contentResolver
        val target =
            uri ?: run {
                val name = "kagari-trace-" + SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date()) + ".txt"
                val values =
                    ContentValues().apply {
                        put(MediaStore.Downloads.DISPLAY_NAME, name)
                        put(MediaStore.Downloads.MIME_TYPE, "text/plain")
                        put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/kagari")
                    }
                resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            }?.also { uri = it } ?: return
        resolver.openOutputStream(target, "wt")?.use { it.write(text.encodeToByteArray()) }
    }
}
