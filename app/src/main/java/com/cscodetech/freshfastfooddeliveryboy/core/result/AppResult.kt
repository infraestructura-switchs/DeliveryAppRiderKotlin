package com.cscodetech.freshfastfooddeliveryboy.core.result

/**
 * Typed result wrapper replacing global static GetResult.myListener / GetResult.lastError.
 */
sealed interface AppResult<out T> {
    data class Success<T>(val data: T) : AppResult<T>
    data class Error(
        val message: String,
        val kind: ErrorKind = ErrorKind.UNKNOWN,
        val httpCode: Int? = null
    ) : AppResult<Nothing>
}

enum class ErrorKind {
    NETWORK,
    TIMEOUT,
    UNAUTHORIZED,
    VALIDATION,
    SERVER,
    UNKNOWN
}
