package eu.kanade.tachiyomi.feature.webview.components

/**
 * Reads the page's localStorage and sessionStorage as `{"local": {...}, "session": {...}}`, for plugins that keep a
 * log-in there. It stops at 256 keys and skips values over 16 KiB per storage; the caller checks the limits again.
 */
internal const val WEB_SESSION_CAPTURE_SCRIPT = """
(function () {
  function read(store) {
    var out = {};
    try {
      for (var i = 0, n = 0; i < store.length && n < 256; i++) {
        var key = store.key(i);
        var value = store.getItem(key);
        if (key !== null && value !== null && value.length <= 16384) { out[key] = value; n++; }
      }
    } catch (e) {}
    return out;
  }
  return { local: read(window.localStorage), session: read(window.sessionStorage) };
})();
"""
