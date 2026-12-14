package eu.kanade.tachiyomi.ui.webview

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Bitmap
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.webkit.WebView
import androidx.activity.OnBackPressedCallback
import androidx.activity.addCallback
import androidx.core.graphics.ColorUtils
import androidx.core.view.isVisible
import androidx.lifecycle.lifecycleScope
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.network.NetworkHelper
import eu.kanade.tachiyomi.novel.plugin.NovelPluginManager
import eu.kanade.tachiyomi.novel.plugin.NovelPluginSource
import eu.kanade.tachiyomi.novel.runtime.webOrigin
import eu.kanade.tachiyomi.source.SourceManager
import eu.kanade.tachiyomi.source.online.HttpSource
import eu.kanade.tachiyomi.util.system.WebViewClientCompat
import eu.kanade.tachiyomi.util.system.extensionIntentForText
import eu.kanade.tachiyomi.util.system.getResourceColor
import eu.kanade.tachiyomi.util.system.openInBrowser
import eu.kanade.tachiyomi.util.system.setUserAgent
import eu.kanade.tachiyomi.util.system.toast
import eu.kanade.tachiyomi.util.view.showOverflowIcons
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import timber.log.Timber
import uy.kohesive.injekt.injectLazy

open class WebViewActivity : BaseWebViewActivity() {
    private val sourceManager by injectLazy<SourceManager>()
    private val network by injectLazy<NetworkHelper>()
    private val novelPlugins by injectLazy<NovelPluginManager>()
    private var novelSession: NovelWebSession? = null
    private var sessionCapture: Job? = null
    private var closing = false
    private var bundle: Bundle? = null

    private var backPressedCallback: OnBackPressedCallback? = null
    private val backCallback = {
        if (binding.webview.canGoBack()) binding.webview.goBack()
        reEnableBackPressedCallBack()
    }

    companion object {
        const val SOURCE_KEY = "source_key"
        const val URL_KEY = "url_key"
        const val TITLE_KEY = "title_key"
        const val RETRY_CHAPTER_KEY = "retry_chapter"

        fun newIntent(
            context: Context,
            url: String,
            sourceId: Long? = null,
            title: String? = null,
        ): Intent {
            val intent = Intent(context, WebViewActivity::class.java)
            intent.putExtra(SOURCE_KEY, sourceId)
            intent.putExtra(URL_KEY, url)
            intent.putExtra(TITLE_KEY, title)
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
            return intent
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        title = intent.extras?.getString(TITLE_KEY)

        binding.swipeRefresh.isEnabled = false

        backPressedCallback = onBackPressedDispatcher.addCallback { backCallback() }
        binding.toolbar.setNavigationOnClickListener {
            backPressedCallback?.isEnabled = false
            onBackPressedDispatcher.onBackPressed()
        }
        if (bundle == null) {
            val url = intent.extras!!.getString(URL_KEY) ?: return
            var headers = emptyMap<String, String>()
            val source = sourceManager.get(intent.extras!!.getLong(SOURCE_KEY)) as? HttpSource
            val novel = source as? NovelPluginSource
            val origin = novel?.baseUrl?.toHttpUrlOrNull()?.webOrigin()
            if (novel != null && origin != null && novel.plugin.meta.webStorageUtilized) {
                novelSession = NovelWebSession(novelPlugins, novel.pluginId, origin)
            }
            source?.let {
                try {
                    headers = source.headers.toMultimap().mapValues { it.value.getOrNull(0) ?: "" }
                } catch (e: Exception) {
                    Timber.e(e, "Failed to build headers")
                }
            }

            binding.webview.setUserAgent(headers["user-agent"] ?: network.defaultUserAgent)
            if (novel != null) {
                // Chromium can carry extra navigation headers across redirects. Site cookies already use its cookie jar.
                headers = emptyMap()
                binding.webview.settings.allowFileAccess = false
                binding.webview.settings.allowContentAccess = false
                if (url.toHttpUrlOrNull() == null) {
                    finish()
                    return
                }
            }

            binding.webview.webViewClient =
                object : WebViewClientCompat() {
                    override fun shouldOverrideUrlCompat(
                        view: WebView,
                        url: String,
                    ): Boolean {
                        // Don't attempt to open blobs as webpages
                        if (url.startsWith("blob:http")) {
                            return false
                        }
                        if (novel != null && url.toHttpUrlOrNull()?.webOrigin() != origin) {
                            return url.toHttpUrlOrNull() == null
                        }

                        // Continue with request, but with custom headers
                        view.loadUrl(url, headers)
                        return true
                    }

                    override fun onPageFinished(
                        view: WebView?,
                        url: String?,
                    ) {
                        super.onPageFinished(view, url)
                        invalidateOptionsMenu()
                        binding.swipeRefresh.isEnabled = true
                        binding.swipeRefresh.isRefreshing = false
                        if (novelSession != null && !closing) {
                            sessionCapture?.cancel()
                            sessionCapture = lifecycleScope.launch { captureNovelSession() }
                        }
                    }

                    override fun onPageStarted(
                        view: WebView?,
                        url: String?,
                        favicon: Bitmap?,
                    ) {
                        super.onPageStarted(view, url, favicon)
                        binding.progressBar.isIndeterminate = true
                        binding.progressBar.isVisible = true
                        invalidateOptionsMenu()
                    }

                    override fun onPageCommitVisible(
                        view: WebView?,
                        url: String?,
                    ) {
                        super.onPageCommitVisible(view, url)
                        binding.webview.scrollTo(0, 0)
                    }

                    override fun doUpdateVisitedHistory(
                        view: WebView?,
                        url: String?,
                        isReload: Boolean,
                    ) {
                        super.doUpdateVisitedHistory(view, url, isReload)
                        if (!isReload) {
                            invalidateOptionsMenu()
                        }
                    }
                }

            binding.webview.loadUrl(url, if (novel == null || url.toHttpUrlOrNull()?.webOrigin() == origin) headers else emptyMap())
        }
    }

    override fun finish() {
        if (intent.hasExtra(RETRY_CHAPTER_KEY)) {
            setResult(RESULT_OK, Intent().putExtra(RETRY_CHAPTER_KEY, intent.getLongExtra(RETRY_CHAPTER_KEY, -1L)))
        }
        if (novelSession == null) {
            super.finish()
            return
        }
        if (closing) return
        closing = true
        sessionCapture?.cancel()
        lifecycleScope.launch {
            try {
                captureNovelSession()
            } finally {
                super@WebViewActivity.finish()
            }
        }
    }

    private suspend fun captureNovelSession() {
        try {
            withTimeoutOrNull(1_000) { novelSession?.capture(binding.webview) }
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            Timber.w("Could not save the novel plugin WebView session")
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        invalidateOptionsMenu()
    }

    /**
     * Called when the options menu of the toolbar is being created. It adds our custom menu.
     */
    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.webview, menu)
        menu.showOverflowIcons()
        return true
    }

    private fun reEnableBackPressedCallBack() {
        backPressedCallback?.isEnabled = binding.webview.canGoBack()
    }

    override fun onPrepareOptionsMenu(menu: Menu): Boolean {
        val backItem = binding.toolbar.menu.findItem(R.id.action_web_back)
        val forwardItem = binding.toolbar.menu.findItem(R.id.action_web_forward)
        backItem?.isEnabled = binding.webview.canGoBack()
        forwardItem?.isEnabled = binding.webview.canGoForward()
        val hasHistory = binding.webview.canGoBack() || binding.webview.canGoForward()
        backItem?.isVisible = hasHistory
        forwardItem?.isVisible = hasHistory
        val tintColor = getResourceColor(R.attr.actionBarTintColor)
        val translucentWhite = ColorUtils.setAlphaComponent(tintColor, 127)
        backItem.icon?.setTint(if (binding.webview.canGoBack()) tintColor else translucentWhite)
        forwardItem?.icon?.setTint(if (binding.webview.canGoForward()) tintColor else translucentWhite)
        val extenstionCanOpenUrl =
            binding.webview.canGoBack() &&
                binding.webview.url?.let { extensionIntentForText(it) != null } ?: false
        binding.toolbar.menu
            .findItem(R.id.action_open_in_app)
            ?.isVisible = extenstionCanOpenUrl
        reEnableBackPressedCallBack()
        return super.onPrepareOptionsMenu(menu)
    }

    /**
     * Called when an item of the options menu was clicked. Used to handle clicks on our menu
     * entries.
     */
    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            R.id.action_web_back -> binding.webview.goBack()
            R.id.action_web_forward -> binding.webview.goForward()
            R.id.action_web_share -> shareWebpage()
            R.id.action_web_browser -> openInBrowser()
            R.id.action_open_in_app -> openUrlInApp()
        }
        return super.onOptionsItemSelected(item)
    }

    private fun openUrlInApp() {
        val url = binding.webview.url ?: return
        extensionIntentForText(url)?.let { startActivity(it) }
    }

    private fun shareWebpage() {
        try {
            val intent =
                Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, binding.webview.url)
                }
            startActivity(Intent.createChooser(intent, getString(R.string.share)))
        } catch (e: Exception) {
            toast(e.message)
        }
    }

    private fun openInBrowser() {
        binding.webview.url?.let { openInBrowser(it, forceBrowser = true, fullBrowser = true) }
    }
}
