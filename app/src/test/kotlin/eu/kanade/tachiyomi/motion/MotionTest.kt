package eu.kanade.tachiyomi.motion

import android.Manifest
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.test.core.app.ActivityScenario
import eu.kanade.tachiyomi.App
import eu.kanade.tachiyomi.core.designsystem.theme.Themes
import eu.kanade.tachiyomi.ui.main.MainActivity
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowNetworkCapabilities
import java.io.File

/**
 * Walks through one page of the app and records it. `tools/motion/record.sh` runs these and turns each one into a GIF.
 *
 * The app is the real one, with its graph and its activity. Only its data is made up: see [ExampleWorks].
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "pt-rBR-w452dp-h985dp-night-xhdpi", fontScale = 0.85f)
@Suppress("AbstractClassCanBeConcreteClass") // JUnit runs a concrete one, which has no test.
internal abstract class MotionTest {
    @get:Rule
    val composeRule = createEmptyComposeRule()

    protected val app = RuntimeEnvironment.getApplication() as App
    protected val extensions = ExampleExtensions(app)

    /** Off, the novels of the library miss their source, which the extensions and the migration have a place for. */
    protected open val isNovelPluginInstalled: Boolean = true

    private var activity: ActivityScenario<MainActivity>? = null

    @Before
    fun setUp() {
        stayOffline()
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        ExamplePictures.writeCovers(coverFolder())
        seedExampleLibrary(app)
        extensions.install(isNovelPluginInstalled)
        app.graph.preferences
            .enabledLanguages()
            .set(setOf("all", "pt-BR", "en", "es", "ja"))
        app.graph.preferences
            .downloadOnlyOverWifi()
            .set(false)
        app.graph.preferences
            .darkTheme()
            .set(Themes.DEFAULT.name)
    }

    @After
    fun tearDown() {
        activity?.close()
        extensions.close()
    }

    /** Opens the app on the tab [startingTab] and records [script] as the GIF [name]. */
    protected fun record(
        name: String,
        startingTab: Int = LIBRARY_TAB,
        script: MotionRecorder.() -> Unit,
    ) {
        app.graph.preferences
            .startingTab()
            .set(startingTab)
        activity = ActivityScenario.launch(MainActivity::class.java)
        settle()

        val folder = checkNotNull(System.getProperty(OUTPUT_PROPERTY)) { "run tools/motion/record.sh" }

        MotionRecorder(rule = composeRule, folder = File(folder, name)).record(script)
    }

    // The app believes it has a network, or no download starts. Nothing leaves the computer: the trackers and the
    // suggestions ask by https, and get no answer.
    private fun stayOffline() {
        val connectivity = checkNotNull(app.getSystemService(ConnectivityManager::class.java))
        val capabilities = ShadowNetworkCapabilities.newInstance()

        shadowOf(capabilities).addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        shadowOf(capabilities).addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
        shadowOf(connectivity).setNetworkCapabilities(connectivity.activeNetwork, capabilities)
        System.setProperty("https.proxyHost", "127.0.0.1")
        System.setProperty("https.proxyPort", "9")
    }

    // The covers and the library come from other threads, which the animation clock does not wait for.
    private fun settle() {
        repeat(START_ROUNDS) {
            composeRule.waitForIdle()
            Thread.sleep(START_PAUSE_MILLIS)
        }
    }

    protected companion object {
        const val LIBRARY_TAB = -1
        const val RECENTS_TAB = -2
        const val BROWSE_TAB = -3

        private const val OUTPUT_PROPERTY = "tachi.motion.output"
        private const val START_ROUNDS = 10
        private const val START_PAUSE_MILLIS = 150L
    }
}
