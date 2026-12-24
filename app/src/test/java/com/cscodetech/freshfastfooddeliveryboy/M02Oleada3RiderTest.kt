package com.cscodetech.freshfastfooddeliveryboy

import com.cscodetech.freshfastfooddeliveryboy.core.network.ApiBackendMode
import com.cscodetech.freshfastfooddeliveryboy.core.network.ApiEnvironment
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Deterministic JVM regression tests for M02 Oleada 3 — App Domiciliario:
 * Verifies B03-B INTEGRATED_LAB port 3000 compatibility, strict NestJS v1 mode,
 * and zero silent fallback to legacy PHP.
 */
class M02Oleada3RiderTest {

    @Test
    fun apiEnvironment_resolvesPort3000AsIntegratedLabNestJsV1() {
        val env = ApiEnvironment.resolve("http://127.0.0.1:3000/", isDebug = true)
        assertEquals(ApiEnvironment.INTEGRATED_LAB, env)
        assertEquals(ApiBackendMode.NESTJS_V1, ApiEnvironment.backendMode("http://127.0.0.1:3000/", isDebug = true))
        assertTrue(ApiEnvironment.usesNestJs("http://127.0.0.1:3000/", isDebug = true))
        assertEquals("chasqui_rider_integrated_lab", ApiEnvironment.sessionNamespace("http://127.0.0.1:3000/", isDebug = true))
    }

    @Test
    fun apiEnvironment_mockLabPort18080StaysIsolatedFromIntegratedLab() {
        assertEquals(ApiEnvironment.MOCK_LAB, ApiEnvironment.resolve("http://127.0.0.1:18080/", isDebug = true))
        assertFalse(ApiEnvironment.usesNestJs("http://127.0.0.1:18080/", isDebug = true))
        assertEquals("chasqui_rider_mock_lab", ApiEnvironment.sessionNamespace("http://127.0.0.1:18080/", isDebug = true))
    }
}
