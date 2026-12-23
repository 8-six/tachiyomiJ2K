package eu.kanade.tachiyomi.crash

import android.content.Context
import android.content.Intent
import android.util.Log

internal const val EXTRA_STACK_TRACE = "stack_trace"

// An intent carries about a megabyte; a longer trace would crash the crash screen.
private const val MAX_STACK_TRACE = 100_000

/** J2K's handler: logs the crash and opens [CrashActivity] before the system ends the process. */
class GlobalExceptionHandler(
    private val context: Context,
    private val next: Thread.UncaughtExceptionHandler?,
) : Thread.UncaughtExceptionHandler {
    override fun uncaughtException(
        thread: Thread,
        error: Throwable,
    ) {
        Log.e(TAG, "Uncaught exception on ${thread.name}", error)

        // The system must still end the process when the screen cannot open.
        try {
            context.startActivity(
                Intent(context, CrashActivity::class.java)
                    .putExtra(EXTRA_STACK_TRACE, error.stackTraceToString().take(MAX_STACK_TRACE))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK),
            )
        } finally {
            next?.uncaughtException(thread, error)
        }
    }

    companion object {
        private const val TAG = "Crash"

        fun install(context: Context) {
            val current = Thread.getDefaultUncaughtExceptionHandler()

            if (current is GlobalExceptionHandler) return

            Thread.setDefaultUncaughtExceptionHandler(GlobalExceptionHandler(context, current))
        }
    }
}
