package app.cash.quickjs

/**
 * 8SIX: the exception extensions catch from [QuickJs]. Same constructors as the former
 * `com.github.zhanghai.quickjs-java` class: the message and the JavaScript stack trace.
 */
class QuickJsException
    @JvmOverloads
    constructor(
        detailMessage: String?,
        jsStackTrace: String? = null,
    ) : RuntimeException(if (jsStackTrace.isNullOrBlank()) detailMessage else "$detailMessage\n$jsStackTrace")
