package com.cscodetech.freshfastfooddeliveryboy

import com.cscodetech.freshfastfooddeliveryboy.core.network.ApiBackendMode
import com.cscodetech.freshfastfooddeliveryboy.core.network.ApiEnvironment
import com.cscodetech.freshfastfooddeliveryboy.core.network.AuthSessionCoordinator
import com.cscodetech.freshfastfooddeliveryboy.core.network.ComplianceEvalState
import com.cscodetech.freshfastfooddeliveryboy.core.network.RiderComplianceEvaluator
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger

/**
 * Deterministic JVM security tests for M02 Oleada 1 (zero external network, zero 6284 calls).
 */
class M02RiderSecurityOleada1Test {

    @Before
    fun setUp() {
        ApiEnvironment.resetLockForTest()
        AuthSessionCoordinator.resetOnNewSession()
        AuthSessionCoordinator.onSessionExpired = null
    }

    @After
    fun tearDown() {
        ApiEnvironment.resetLockForTest()
        AuthSessionCoordinator.resetOnNewSession()
        AuthSessionCoordinator.onSessionExpired = null
    }

    @Test
    fun apiEnvironment_separatesMockIntegratedAndProductionWithoutPhpFallback() {
        assertEquals(ApiEnvironment.MOCK_LAB, ApiEnvironment.resolve("http://127.0.0.1:18080/", isDebug = true))
        assertEquals(ApiBackendMode.LEGACY_PHP, ApiEnvironment.backendMode("http://127.0.0.1:18080/", isDebug = true))
        assertFalse(ApiEnvironment.usesNestJs("http://127.0.0.1:18080/", isDebug = true))

        assertEquals(ApiEnvironment.INTEGRATED_LAB, ApiEnvironment.resolve("http://127.0.0.1:6284/", isDebug = true))
        assertTrue(ApiEnvironment.usesNestJs("http://127.0.0.1:6284/", isDebug = true))

        assertEquals(ApiEnvironment.PRODUCTION, ApiEnvironment.resolve("https://api.example.invalid/", isDebug = false))
        assertEquals(ApiBackendMode.NESTJS_V1, ApiEnvironment.backendMode("https://api.example.invalid/", isDebug = false))
        assertTrue(ApiEnvironment.usesNestJs("https://api.example.invalid/", isDebug = false))

        assertNotEquals(
            ApiEnvironment.sessionNamespace("http://127.0.0.1:18080/", isDebug = true),
            ApiEnvironment.sessionNamespace("http://127.0.0.1:6284/", isDebug = true)
        )
    }

    @Test
    fun apiEnvironment_rejectsInvalidConfigsAndMidSessionSwitching() {
        val invalid = listOf(
            "" to true,
            "http://127.0.0.1:7777/" to true,
            "http://127.0.0.1:18080/" to false,
            "http://api.example.invalid/" to false
        )
        for ((url, debug) in invalid) {
            try {
                ApiEnvironment.resolve(url, debug)
                fail("Expected exception for url=$url isDebug=$debug")
            } catch (_: RuntimeException) {
                // expected fail-closed
            }
        }
        ApiEnvironment.lockForProcess("http://127.0.0.1:18080/", isDebug = true)
        try {
            ApiEnvironment.lockForProcess("http://127.0.0.1:6284/", isDebug = true)
            fail("Expected mid-session switch rejection")
        } catch (_: IllegalStateException) {
            // expected
        }
    }

    @Test
    fun authSessionCoordinator_handlesConcurrent401SingleFlightAndIgnores403() {
        val count = AtomicInteger(0)
        AuthSessionCoordinator.onSessionExpired = { count.incrementAndGet() }

        assertFalse(AuthSessionCoordinator.handleHttpStatus(403, hasAuthHeader = true, isAuthEndpoint = false))
        assertFalse(AuthSessionCoordinator.handleHttpStatus(503, hasAuthHeader = true, isAuthEndpoint = false))
        assertFalse(AuthSessionCoordinator.handleHttpStatus(401, hasAuthHeader = true, isAuthEndpoint = true))

        val threads = 8
        val latch = CountDownLatch(1)
        val done = CountDownLatch(threads)
        val pool = Executors.newFixedThreadPool(threads)
        repeat(threads) {
            pool.submit {
                latch.await()
                AuthSessionCoordinator.handleHttpStatus(401, hasAuthHeader = true, isAuthEndpoint = false)
                done.countDown()
            }
        }
        latch.countDown()
        done.await()
        pool.shutdownNow()
        assertEquals(1, count.get())
    }

    @Test
    fun complianceEvaluator_distinguishesAuthorizedDeniedUnknownAndError() {
        assertEquals(ComplianceEvalState.AUTHORIZED, RiderComplianceEvaluator.evaluate("approved", httpSuccess = true))
        assertEquals(ComplianceEvalState.DENIED, RiderComplianceEvaluator.evaluate("rejected", httpSuccess = true))
        assertEquals(ComplianceEvalState.DENIED, RiderComplianceEvaluator.evaluate("pending_review", httpSuccess = true))
        assertEquals(ComplianceEvalState.DENIED, RiderComplianceEvaluator.evaluate("draft", httpSuccess = true))
        assertEquals(ComplianceEvalState.UNKNOWN, RiderComplianceEvaluator.evaluate("", httpSuccess = true))
        assertEquals(ComplianceEvalState.UNKNOWN, RiderComplianceEvaluator.evaluate(null, httpSuccess = true))
        assertEquals(ComplianceEvalState.COMMUNICATION_ERROR, RiderComplianceEvaluator.evaluate("approved", httpSuccess = false))
    }

    @Test
    fun logout_reportsOfflineFailureWithoutClaimingRemoteRevocation() {
        val out = AuthSessionCoordinator.executeLogout(
            usesNestJs = true,
            hasToken = true,
            remoteLogoutCall = { false },
            clearLocalSession = { }
        )
        assertTrue(out.localCleared)
        assertTrue(out.remoteAttempted)
        assertFalse(out.remoteRevoked)
    }
}
