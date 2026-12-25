package eu.kanade.tachiyomi.data.notification

import android.database.sqlite.SQLiteFullException
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class NotificationActionTest {
    @Test
    fun `a button whose change cannot be saved does not end the app`() {
        val uncaught = mutableListOf<Throwable>()
        val handler = CoroutineExceptionHandler { _, error -> uncaught += error }
        val scope = CoroutineScope(SupervisorJob() + UnconfinedTestDispatcher() + handler)

        scope.launchNotificationAction(result = null) { throw SQLiteFullException("database or disk is full") }

        assertEquals(emptyList<Throwable>(), uncaught)
    }
}
