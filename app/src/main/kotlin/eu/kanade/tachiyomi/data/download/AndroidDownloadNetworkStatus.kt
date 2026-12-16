package eu.kanade.tachiyomi.data.download

import android.app.Application
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject

@Inject
@ContributesBinding(AppScope::class)
class AndroidDownloadNetworkStatus(
    application: Application,
) : DownloadNetworkStatus {
    private val connectivity: ConnectivityManager? = application.getSystemService(ConnectivityManager::class.java)
    private var callback: ConnectivityManager.NetworkCallback? = null

    override fun isAllowed(onlyOverWifi: Boolean): Boolean {
        val capabilities = connectivity?.activeNetwork?.let(connectivity::getNetworkCapabilities)

        return capabilities != null &&
            capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            (
                !onlyOverWifi ||
                    capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                    capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
            )
    }

    override fun observe(onChanged: () -> Unit) {
        val manager = connectivity ?: return

        if (callback != null) return

        val networkCallback =
            object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) = onChanged()

                override fun onLost(network: Network) = onChanged()

                override fun onCapabilitiesChanged(
                    network: Network,
                    networkCapabilities: NetworkCapabilities,
                ) = onChanged()
            }

        callback = networkCallback

        manager.registerNetworkCallback(
            NetworkRequest.Builder().addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET).build(),
            networkCallback,
        )
    }
}
