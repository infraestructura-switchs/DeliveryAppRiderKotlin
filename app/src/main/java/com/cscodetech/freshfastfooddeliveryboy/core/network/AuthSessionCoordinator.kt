package com.cscodetech.freshfastfooddeliveryboy.core.network

import java.util.concurrent.atomic.AtomicBoolean

data class LogoutOutcome(
    val localCleared: Boolean,
    val remoteAttempted: Boolean,
    val remoteRevoked: Boolean
)

/**
 * Explicit 4-state compliance evaluation (M02 Oleada 1 / SEC-03).
 * Never fabricates AUTHORIZED when server omits compliance_status.
 */
enum class ComplianceEvalState {
    AUTHORIZED,
    DENIED,
    UNKNOWN,
    COMMUNICATION_ERROR
}

object RiderComplianceEvaluator {
    fun evaluate(rawStatus: String?, httpSuccess: Boolean): ComplianceEvalState {
        if (!httpSuccess) return ComplianceEvalState.COMMUNICATION_ERROR
        val normalized = rawStatus?.trim()?.lowercase().orEmpty()
        return when {
            normalized.isEmpty() -> ComplianceEvalState.UNKNOWN
            normalized == "approved" || normalized == "active" -> ComplianceEvalState.AUTHORIZED
            else -> ComplianceEvalState.DENIED
        }
    }
}

/**
 * Thread-safe, single-flight HTTP 401 session guard (M02-A02 / SEC-01, SEC-02).
 */
object AuthSessionCoordinator {
    private val handlingUnauthorized = AtomicBoolean(false)

    @Volatile
    var onSessionExpired: (() -> Unit)? = null

    fun handleHttpStatus(httpCode: Int, hasAuthHeader: Boolean, isAuthEndpoint: Boolean): Boolean {
        if (httpCode != 401 || !hasAuthHeader || isAuthEndpoint) {
            return false
        }
        if (handlingUnauthorized.compareAndSet(false, true)) {
            onSessionExpired?.invoke()
            return true
        }
        return false
    }

    fun resetOnNewSession() {
        handlingUnauthorized.set(false)
    }

    fun executeLogout(
        usesNestJs: Boolean,
        hasToken: Boolean,
        remoteLogoutCall: () -> Boolean,
        clearLocalSession: () -> Unit
    ): LogoutOutcome {
        var remoteAttempted = false
        var remoteRevoked = false
        if (usesNestJs && hasToken) {
            remoteAttempted = true
            remoteRevoked = runCatching { remoteLogoutCall() }.getOrDefault(false)
        }
        clearLocalSession()
        handlingUnauthorized.set(false)
        return LogoutOutcome(
            localCleared = true,
            remoteAttempted = remoteAttempted,
            remoteRevoked = remoteRevoked
        )
    }
}
