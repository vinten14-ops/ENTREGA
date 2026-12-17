
package br.com.motoboy.entregas

import android.content.Context
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object CrashLogger {
    fun install(context: Context) {
        val previous = Thread.getDefaultUncaughtExceptionHandler()

        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            try {
                val file = File(context.filesDir, "motoboy_crash.txt")
                val date = SimpleDateFormat(
                    "dd/MM/yyyy HH:mm:ss",
                    Locale.getDefault()
                ).format(Date())

                file.appendText(
                    "\n\n$date\nThread: ${thread.name}\n" +
                    android.util.Log.getStackTraceString(error)
                )
            } catch (_: Exception) {
            }

            previous?.uncaughtException(thread, error)
        }
    }
}
