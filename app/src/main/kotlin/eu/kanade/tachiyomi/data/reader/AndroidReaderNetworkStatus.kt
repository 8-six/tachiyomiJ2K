package eu.kanade.tachiyomi.data.reader

import android.app.Application
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.feature.reader.shared.ReaderNetworkStatus

@Inject
@ContributesBinding(AppScope::class)
class AndroidReaderNetworkStatus(
    application: Application,
) : ReaderNetworkStatus {
    private val connectivity: ConnectivityManager? =
        application.getSystemService(ConnectivityManager::class.java)

    override fun isAvailable(): Boolean {
        val manager = connectivity ?: return false
        val capabilities = manager.activeNetwork?.let(manager::getNetworkCapabilities)

        return capabilities?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
    }
}
