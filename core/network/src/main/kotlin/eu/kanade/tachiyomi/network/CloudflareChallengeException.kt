package eu.kanade.tachiyomi.network

import java.io.IOException

/**
 * The site answered with a Cloudflare challenge that the app could not pass by itself. Still an [IOException], as J2K
 * threw, so extensions that catch I/O errors keep working; the app reads the type to offer the WebView.
 */
class CloudflareChallengeException : IOException("Failed to bypass the Cloudflare challenge")
