package app.cash.quickjs

class QuickJsException
    @JvmOverloads
    constructor(
        detailMessage: String?,
        jsStackTrace: String? = null,
    ) : RuntimeException(
            if (jsStackTrace.isNullOrBlank()) {
                detailMessage
            } else {
                buildString {
                    append(detailMessage ?: "null")
                    append('\n')
                    append(jsStackTrace)
                }
            },
        )
