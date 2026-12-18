package eu.kanade.tachiyomi.data.debug

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Test

class LogRedactorTest {
    @Test
    fun `credential headers lose their value`() {
        assertEquals(
            "E OkHttp: Authorization: <redacted>",
            LogRedactor.redact("E OkHttp: Authorization: Bearer abc.def.ghi"),
        )
        assertEquals("E OkHttp: Cookie: <redacted>", LogRedactor.redact("E OkHttp: Cookie: cf_clearance=xyz; sid=1"))
    }

    @Test
    fun `bearer tokens, query tokens and passwords are masked`() {
        val line =
            "E Tracker: GET https://api.example.org/me?access_token=s3cr3t&page=2 password=hunter2 " +
                "Bearer eyJhbGciOiJIUzI1NiJ9"

        val redacted = LogRedactor.redact(line)

        assertEquals(
            "E Tracker: GET https://api.example.org/me?access_token=<redacted>&page=2 password=<redacted> " +
                "Bearer <redacted>",
            redacted,
        )
    }

    @Test
    fun `json secrets and the user part of a url are masked`() {
        val redacted =
            LogRedactor.redact(
                """E Sync: {"refresh_token": "r-123", "name": "Ana"} from https://user:pw@example.org/x""",
            )

        assertEquals(
            """E Sync: {"refresh_token": "<redacted>", "name": "Ana"} from https://<redacted>@example.org/x""",
            redacted,
        )
        assertFalse(redacted.contains("r-123"))
    }

    @Test
    fun `a line without secrets stays as it is`() {
        val line = "E AndroidRuntime: java.lang.IllegalStateException: bypass=1 at Foo.kt:12"

        assertEquals(line, LogRedactor.redact(line))
    }
}
