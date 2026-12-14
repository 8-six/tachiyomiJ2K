package eu.kanade.tachiyomi.data.extension

import android.app.Application
import android.util.Log
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.di.ApplicationScope
import eu.kanade.tachiyomi.extension.ExtensionManager
import eu.kanade.tachiyomi.extension.PackageChangeReceiver
import eu.kanade.tachiyomi.network.NetworkHelper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.fullType
import java.io.IOException

/**
 * Prepares what extensions need and loads the installed ones. Called once from [Application.onCreate].
 *
 * Extensions read the application, the network helper and Json from Injekt in their constructors, so they go in before
 * the first load.
 */
@Inject
class ExtensionStartup(
    private val application: Application,
    private val networkHelper: NetworkHelper,
    private val json: Json,
    private val receiver: PackageChangeReceiver,
    private val manager: ExtensionManager,
    @ApplicationScope private val scope: CoroutineScope,
) {
    fun start() {
        Injekt.addSingleton(fullType<Application>(), application)
        Injekt.addSingleton(fullType<NetworkHelper>(), networkHelper)
        Injekt.addSingleton(fullType<Json>(), json)

        // Registered first, so a package that changes during the first load is read again afterwards.
        receiver.register(application)

        scope.launch {
            try {
                manager.reloadInstalled()
            } catch (e: CancellationException) {
                throw e
            } catch (e: IOException) {
                Log.e(TAG, "Loading the installed extensions failed", e)
            } catch (e: SecurityException) {
                Log.e(TAG, "The system refused the package list", e)
            }
        }
    }

    private companion object {
        const val TAG = "ExtensionStartup"
    }
}
