package eu.kanade.tachiyomi.data.extension

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import eu.kanade.tachiyomi.network.JavaScriptEngine
import eu.kanade.tachiyomi.network.NetworkHelper
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json
import kotlinx.serialization.protobuf.ProtoBuf
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertSame
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.InjektScope
import uy.kohesive.injekt.api.get
import uy.kohesive.injekt.registry.default.DefaultRegistrar

// A plain application, so that Tachi's own start does not register its instances during the test.
@OptIn(ExperimentalSerializationApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class ProvideToExtensionsTest {
    private val shared = Injekt

    // Injekt is one per process and keeps the first instance of a type, which another test may have registered.
    @Before
    fun isolateInjekt() {
        Injekt = InjektScope(DefaultRegistrar())
    }

    @After
    fun restoreInjekt() {
        Injekt = shared
    }

    @Test
    fun `an extension finds each collaborator that J2K gives it`() {
        val application = ApplicationProvider.getApplicationContext<Application>()
        val network =
            object : NetworkHelper(application) {
                override val client = OkHttpClient()
            }

        provideToExtensions(application = application, networkHelper = network, json = Json)

        assertSame(application, Injekt.get<Application>())
        assertSame(network, Injekt.get<NetworkHelper>())
        assertSame(Json, Injekt.get<Json>())
        assertSame(ProtoBuf, Injekt.get<ProtoBuf>())
        assertNotNull(Injekt.get<JavaScriptEngine>())
    }
}
