package com.cscodetech.freshfastfooddeliveryboy.core.network

import com.cscodetech.freshfastfooddeliveryboy.BuildConfig
import com.cscodetech.freshfastfooddeliveryboy.retrofit.APIClient

/**
 * Explicit API environment separation for CHASQUI Domiciliarios (Bloque 16).
 * - Guarantees lab/debug builds cannot accidentally target production hosts.
 * - All Android data access occurs strictly through HTTP backend APIs (zero direct MariaDB access).
 */
enum class ApiEnvironment {
    MOCK_LAB,
    INTEGRATED_LAB,
    PRODUCTION;

    companion object {
        fun resolve(baseUrl: String, isDebug: Boolean): ApiEnvironment {
            val url = baseUrl.lowercase().trim()
            val isLoopback = url.startsWith("http://127.0.0.1") ||
                url.startsWith("http://10.0.2.2") ||
                url.startsWith("http://localhost")
            return when {
                isDebug && isLoopback && url.contains(":18080") -> MOCK_LAB
                isDebug && isLoopback -> INTEGRATED_LAB
                else -> PRODUCTION
            }
        }

        fun current(): ApiEnvironment = resolve(APIClient.baseUrl, BuildConfig.DEBUG)

        /**
         * Guardrail preventing accidental production connections during debug/laboratory runs.
         */
        fun assertLabSafe(baseUrl: String = APIClient.baseUrl, isDebug: Boolean = BuildConfig.DEBUG) {
            if (isDebug && resolve(baseUrl, isDebug) == PRODUCTION) {
                throw IllegalStateException("Debug/Lab build must not target production host: $baseUrl")
            }
        }
    }
}
