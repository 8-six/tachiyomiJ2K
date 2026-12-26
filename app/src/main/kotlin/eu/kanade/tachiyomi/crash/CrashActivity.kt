package eu.kanade.tachiyomi.crash

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.core.net.toUri
import androidx.lifecycle.lifecycleScope
import eu.kanade.tachiyomi.App
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.locale.AppLocale
import eu.kanade.tachiyomi.ui.main.AppTheme
import eu.kanade.tachiyomi.ui.main.MainActivity
import eu.kanade.tachiyomi.ui.main.loadTheme
import kotlinx.coroutines.launch

/** The screen after a crash, in its own process so the crashed one can end. */
class CrashActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocale.wrapBaseContext(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        val stackTrace = intent.getStringExtra(EXTRA_STACK_TRACE).orEmpty()

        val theme = Preferences(this).loadTheme()

        setContent {
            AppTheme(theme = theme, isSystemDark = isSystemInDarkTheme()) {
                CrashContent(stackTrace = stackTrace, onShare = ::shareLogs, onRestart = ::restart)
            }
        }
    }

    private fun shareLogs() {
        val dumper = (application as App).graph.crashLogDumper

        lifecycleScope.launch {
            dumper.dump()?.let { log -> share(log.toUri()) }
        }
    }

    private fun share(log: Uri) {
        val send =
            Intent(Intent.ACTION_SEND)
                .setType("text/plain")
                .putExtra(Intent.EXTRA_STREAM, log)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)

        send.clipData = ClipData.newRawUri(null, log)
        startActivity(Intent.createChooser(send, null))
    }

    private fun restart() {
        finishAffinity()
        startActivity(Intent(this, MainActivity::class.java))
    }
}
