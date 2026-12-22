package com.cscodetech.freshfastfooddeliveryboy.core.network

import com.cscodetech.freshfastfooddeliveryboy.BuildConfig
import com.cscodetech.freshfastfooddeliveryboy.retrofit.APIClient
import java.net.URI
import java.util.concurrent.atomic.AtomicReference

/**
 * Explicit API backend protocol decoupled from debug/release build type (M02-A01 / SEC-12).
 * Prevents release HTTPS builds from silently falling back to legacy PHP endpoints.
 */
enum class ApiBackendMode {
    LEGACY_PHP,
    NESTJS_V1
}

/**
 * Explicit API environment separation for CHASQUI Domiciliarios (M02 Oleada 1 / SEC-12).
 * - Guarantees MOCK_LAB, INTEGRATED_LAB and PRODUCTION are strictly separated.
 * - Rejects malformed, non-HTTP(S), or unsafe configurations fail-closed.
 * - Locks resolved environment per process so it cannot drift mid-session.
 */
enum class ApiEnvironment(val prefsSuffix: String) {
    MOCK_LAB("mock_lab"),
    INTEGRATED_LAB("integrated_lab"),
    PRODUCTION("production");

    companion object {
        private val lockedEnv = AtomicReference<ApiEnvironment?>(null)

        fun resolve(baseUrl: String, isDebug: Boolean): ApiEnvironment {
            val url = baseUrl.trim()
            if (url.isEmpty()) {
                throw IllegalArgumentException("BASE_URL vacío: configuración de entorno inválida.")
            }
            val uri = try {
                URI(url)
            } catch (e: Exception) {
                throw IllegalArgumentException("BASE_URL malformado: $url", e)
            }
            val scheme = uri.scheme?.lowercase().orEmpty()
            val host = uri.host?.lowercase().orEmpty()
            if ((scheme != "http" && scheme != "https") || host.isBlank()) {
                throw IllegalArgumentException("BASE_URL debe usar esquema http/https y host válido: $url")
            }
            val isLoopback = host == "127.0.0.1" || host == "10.0.2.2" || host == "localhost"
            val port = uri.port

            if (!isDebug) {
                if (isLoopback) {
                    throw IllegalStateException("Compilación release no puede apuntar a loopback: $url")
                }
                if (scheme != "https") {
                    throw IllegalStateException("Compilación release requiere HTTPS estricto: $url")
                }
                return PRODUCTION
            }

            if (!isLoopback) {
                return PRODUCTION
            }
            return when {
                port == 18080 -> MOCK_LAB
                port == 6284 || port == 3000 -> INTEGRATED_LAB
                else -> throw IllegalArgumentException(
                    "Puerto de laboratorio no reconocido ($port) en $url. Use 18080 (MOCK_LAB) o 6284 (INTEGRATED_LAB)."
                )
            }
        }

        fun backendMode(baseUrl: String = APIClient.baseUrl, isDebug: Boolean = BuildConfig.DEBUG): ApiBackendMode {
            return when (resolve(baseUrl, isDebug)) {
                MOCK_LAB -> ApiBackendMode.LEGACY_PHP
                INTEGRATED_LAB, PRODUCTION -> ApiBackendMode.NESTJS_V1
            }
        }

        @JvmStatic
        @JvmOverloads
        fun usesNestJs(baseUrl: String = APIClient.baseUrl, isDebug: Boolean = BuildConfig.DEBUG): Boolean =
            backendMode(baseUrl, isDebug) == ApiBackendMode.NESTJS_V1

        fun current(): ApiEnvironment = lockedEnv.get() ?: resolve(APIClient.baseUrl, BuildConfig.DEBUG)

        fun lockForProcess(
            baseUrl: String = APIClient.baseUrl,
            isDebug: Boolean = BuildConfig.DEBUG
        ): ApiEnvironment {
            assertLabSafe(baseUrl, isDebug)
            val resolved = resolve(baseUrl, isDebug)
            val existing = lockedEnv.get()
            if (existing != null && existing != resolved) {
                throw IllegalStateException(
                    "Cambio de entorno en caliente bloqueado ($existing -> $resolved)."
                )
            }
            lockedEnv.compareAndSet(null, resolved)
            return lockedEnv.get()!!
        }

        fun resetLockForTest() {
            lockedEnv.set(null)
        }

        fun assertLabSafe(baseUrl: String = APIClient.baseUrl, isDebug: Boolean = BuildConfig.DEBUG) {
            val resolved = resolve(baseUrl, isDebug)
            if (isDebug && resolved == PRODUCTION) {
                throw IllegalStateException("Debug/Lab build must not target production host: $baseUrl")
            }
        }

        @JvmStatic
        @JvmOverloads
        fun sessionNamespace(baseUrl: String = APIClient.baseUrl, isDebug: Boolean = BuildConfig.DEBUG): String =
            "chasqui_rider_${resolve(baseUrl, isDebug).prefsSuffix}"
    }
}
