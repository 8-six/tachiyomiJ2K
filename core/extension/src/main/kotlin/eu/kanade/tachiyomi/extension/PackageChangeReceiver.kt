package eu.kanade.tachiyomi.extension

import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Registers for the system package broadcasts and passes them to [handler] on [scope]. The scope belongs to the
 * caller, so it decides when the work stops.
 */
class PackageChangeReceiver(
    private val handler: PackageChangeHandler,
    private val scope: CoroutineScope,
) : BroadcastReceiver() {
    // The flag exists from API 33. The system sends these broadcasts, so an older platform needs no flag.
    @SuppressLint("UnspecifiedRegisterReceiverFlag")
    fun register(context: Context) {
        val filter =
            IntentFilter().apply {
                addAction(Intent.ACTION_PACKAGE_ADDED)
                addAction(Intent.ACTION_PACKAGE_REPLACED)
                addAction(Intent.ACTION_PACKAGE_REMOVED)
                addDataScheme(PACKAGE_SCHEME)
            }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(this, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            context.registerReceiver(this, filter)
        }
    }

    override fun onReceive(
        context: Context,
        intent: Intent?,
    ) {
        if (intent == null) {
            return
        }

        val pending = goAsync()
        val action = intent.action
        val pkgName = intent.data?.schemeSpecificPart
        val isReplacing = intent.getBooleanExtra(Intent.EXTRA_REPLACING, false)

        scope.launch {
            try {
                handler.handle(action = action, pkgName = pkgName, isReplacing = isReplacing)
            } finally {
                pending.finish()
            }
        }
    }

    private companion object {
        const val PACKAGE_SCHEME = "package"
    }
}
