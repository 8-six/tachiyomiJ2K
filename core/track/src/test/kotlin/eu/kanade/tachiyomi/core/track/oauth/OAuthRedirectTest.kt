package eu.kanade.tachiyomi.core.track.oauth

import eu.kanade.tachiyomi.core.track.TrackerException
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.security.MessageDigest
import java.util.Base64

class OAuthRedirectTest {
    private val request = OAuthRequest(state = "expected-state", codeVerifier = "verifier")

    @Test
    fun `reads query and fragment parameters of a matching redirect`() {
        val params =
            OAuthRedirect.parse(
                syncId = SYNC_ID,
                redirect = "tachiyomij2k://test-auth?code=abc%20def&state=expected-state#access_token=xyz",
                redirectUri = REDIRECT,
                request = request,
            )

        assertEquals("abc def", params["code"])
        assertEquals("xyz", params["access_token"])
    }

    @Test
    fun `refuses a redirect with another state`() {
        assertThrows<TrackerException.OAuthFailed> {
            OAuthRedirect.parse(
                syncId = SYNC_ID,
                redirect = "tachiyomij2k://test-auth?code=abc&state=other",
                redirectUri = REDIRECT,
                request = request,
            )
        }
    }

    @Test
    fun `refuses a redirect without state`() {
        assertThrows<TrackerException.OAuthFailed> {
            OAuthRedirect.parse(
                syncId = SYNC_ID,
                redirect = "tachiyomij2k://test-auth?code=abc",
                redirectUri = REDIRECT,
                request = request,
            )
        }
    }

    @Test
    fun `optional state lets a redirect without state pass but not another state`() {
        val params =
            OAuthRedirect.parse(
                syncId = SYNC_ID,
                redirect = "tachiyomij2k://test-auth?code=abc",
                redirectUri = REDIRECT,
                request = request,
                stateOptional = true,
            )

        assertEquals("abc", params["code"])
        assertThrows<TrackerException.OAuthFailed> {
            OAuthRedirect.parse(
                syncId = SYNC_ID,
                redirect = "tachiyomij2k://test-auth?code=abc&state=other",
                redirectUri = REDIRECT,
                request = request,
                stateOptional = true,
            )
        }
    }

    @Test
    fun `refuses a redirect to another host or scheme`() {
        listOf("tachiyomij2k://evil-auth?state=expected-state", "https://test-auth?state=expected-state", "::bad")
            .forEach { redirect ->
                assertThrows<TrackerException.OAuthFailed> {
                    OAuthRedirect
                        .parse(syncId = SYNC_ID, redirect = redirect, redirectUri = REDIRECT, request = request)
                }
            }
    }

    @Test
    fun `refuses a redirect that carries an error`() {
        val error =
            assertThrows<TrackerException.OAuthFailed> {
                OAuthRedirect.parse(
                    syncId = SYNC_ID,
                    redirect = "tachiyomij2k://test-auth?error=access_denied&state=expected-state",
                    redirectUri = REDIRECT,
                    request = request,
                )
            }

        assertEquals("Tracker 99 login failed: refused (access_denied)", error.message)
    }

    @Test
    fun `new requests are random and the challenge is the S256 of the verifier`() {
        val first = OAuthRequest.create()
        val second = OAuthRequest.create()
        val digest = MessageDigest.getInstance("SHA-256").digest(first.codeVerifier.toByteArray())

        assertNotEquals(first.state, second.state)
        assertEquals(Base64.getUrlEncoder().withoutPadding().encodeToString(digest), first.codeChallenge)
        assertEquals("OAuthRequest", first.toString())
    }

    @Test
    fun `client hides its secret`() {
        val client = OAuthClient(clientId = "test-client", clientSecret = "test-secret")

        assertEquals("OAuthClient(clientId=test-client)", client.toString())
    }

    private companion object {
        const val SYNC_ID = 99
        const val REDIRECT = "tachiyomij2k://test-auth"
    }
}
