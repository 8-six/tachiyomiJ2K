package eu.kanade.tachiyomi.network.interceptor

import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Request
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.IOException

class UncaughtExceptionInterceptorTest {
    @Test
    fun `a runtime exception from the chain becomes an io exception`() {
        val failing = Interceptor { _ -> error("boom") }

        val client =
            OkHttpClient
                .Builder()
                .addInterceptor(UncaughtExceptionInterceptor())
                .addInterceptor(failing)
                .build()
        val request = Request.Builder().url("http://localhost/").build()

        val error =
            assertThrows(IOException::class.java) {
                client.newCall(request).execute().use { }
            }

        assertTrue(error.cause is IllegalStateException)
    }
}
