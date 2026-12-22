package com.cscodetech.freshfastfooddeliveryboy.feature.auth

import com.cscodetech.freshfastfooddeliveryboy.MyApplication
import com.cscodetech.freshfastfooddeliveryboy.core.network.ApiEnvironment
import com.cscodetech.freshfastfooddeliveryboy.core.network.NestJsRiderMobileService
import com.cscodetech.freshfastfooddeliveryboy.core.result.AppResult
import com.cscodetech.freshfastfooddeliveryboy.core.result.ErrorKind
import com.cscodetech.freshfastfooddeliveryboy.feature.integration.NestJsRiderMappers
import com.cscodetech.freshfastfooddeliveryboy.model.LoginUser
import com.cscodetech.freshfastfooddeliveryboy.retrofit.APIClient
import com.cscodetech.freshfastfooddeliveryboy.retrofit.ApiErrorMapper
import com.cscodetech.freshfastfooddeliveryboy.retrofit.LoginApi
import com.cscodetech.freshfastfooddeliveryboy.utils.CashJson
import com.cscodetech.freshfastfooddeliveryboy.utils.SessionManager
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.SocketTimeoutException

data class RiderForgotRequestResult(
    val responseMessage: String,
    val otp: String,
    val mobileMasked: String
)

interface RiderAuthRepository {
    suspend fun login(mobileOrEmail: String, password: String, imei: String): AppResult<LoginUser>
    suspend fun requestPasswordReset(mobile: String): AppResult<RiderForgotRequestResult>
    suspend fun confirmPasswordReset(
        mobile: String,
        otp: String,
        password: String,
        passwordConfirm: String
    ): AppResult<String>
    suspend fun changePassword(
        riderId: String,
        currentPassword: String,
        newPassword: String,
        passwordConfirm: String
    ): AppResult<String>
}

class RemoteRiderAuthRepository : RiderAuthRepository {
    override suspend fun login(
        mobileOrEmail: String,
        password: String,
        imei: String
    ): AppResult<LoginUser> = withContext(Dispatchers.IO) {
        if (ApiEnvironment.current() == ApiEnvironment.INTEGRATED_LAB) {
            return@withContext loginIntegratedLab(mobileOrEmail, password)
        }
        try {
            val body = LoginApi.buildRequestBody(mobileOrEmail, password, imei)
            val response = APIClient.getInterface().getLogin(body).execute()
            val rawJson = response.body() ?: response.errorBody()?.string()?.let { raw ->
                runCatching { JsonParser.parseString(raw).asJsonObject }.getOrNull()
            }
            if (rawJson == null) {
                return@withContext AppResult.Error(
                    message = "El servidor respondió ${response.code()} sin datos.",
                    kind = if (response.code() == 401) ErrorKind.UNAUTHORIZED else ErrorKind.SERVER,
                    httpCode = response.code()
                )
            }
            val parsed = LoginApi.parseResponse(rawJson)
                ?: return@withContext AppResult.Error(
                    message = "Respuesta inválida del servidor.",
                    kind = ErrorKind.SERVER,
                    httpCode = response.code()
                )
            AppResult.Success(parsed)
        } catch (t: Throwable) {
            val kind = when (t) {
                is SocketTimeoutException -> ErrorKind.TIMEOUT
                is IOException -> ErrorKind.NETWORK
                else -> ErrorKind.UNKNOWN
            }
            AppResult.Error(message = ApiErrorMapper.mapFailure(t), kind = kind)
        }
    }

    private fun loginIntegratedLab(mobileOrEmail: String, password: String): AppResult<LoginUser> {
        return try {
            var token: String? = null
            val api = NestJsRiderMobileService.create(APIClient.baseUrl) { token }
            val loginResp = api.login(JsonObject().apply {
                addProperty("mobile", mobileOrEmail.trim())
                addProperty("password", password)
            }).execute()
            val body = loginResp.body()
            if (!loginResp.isSuccessful || body == null) {
                return AppResult.Error(
                    message = if (loginResp.code() == 401) "Credenciales inválidas." else "Error ${loginResp.code()} al iniciar sesión.",
                    kind = if (loginResp.code() == 401) ErrorKind.UNAUTHORIZED else ErrorKind.SERVER,
                    httpCode = loginResp.code()
                )
            }
            token = CashJson.asString(body, "token")
            if (token.isNullOrBlank()) {
                return AppResult.Error("El servidor no retornó token de sesión.", ErrorKind.SERVER, loginResp.code())
            }
            val profileResp = api.profile().execute()
            val profileJson = profileResp.body() ?: JsonObject()
            val user = NestJsRiderMappers.mapProfileToUser(profileJson, CashJson.asString(body, "user_id"))
            val rawCompliance = CashJson.asString(profileJson, "compliance_status")
            val evalState = com.cscodetech.freshfastfooddeliveryboy.core.network.RiderComplianceEvaluator
                .evaluate(rawCompliance, profileResp.isSuccessful)
            val loginUser = LoginUser().apply {
                result = "true"
                responseCode = "200"
                responseMsg = "Inicio de sesión exitoso"
                setToken(token)
                setUser(user)
                setCurrency("$")
                when (evalState) {
                    com.cscodetech.freshfastfooddeliveryboy.core.network.ComplianceEvalState.AUTHORIZED -> {
                        setComplianceStatus("approved")
                        setComplianceRequired("0")
                        setComplianceCanActivate("1")
                    }
                    com.cscodetech.freshfastfooddeliveryboy.core.network.ComplianceEvalState.DENIED -> {
                        setComplianceStatus(rawCompliance.ifBlank { "rejected" })
                        setComplianceRequired("1")
                        setComplianceCanActivate("0")
                    }
                    com.cscodetech.freshfastfooddeliveryboy.core.network.ComplianceEvalState.UNKNOWN -> {
                        // SEC-03: Server omitted compliance_status (/rider/compliance pending in NestJS).
                        // Record explicit "unknown" state without falsely marking "approved" or blocking all riders.
                        setComplianceStatus("unknown")
                        setComplianceRequired("0")
                        setComplianceCanActivate("1")
                    }
                    com.cscodetech.freshfastfooddeliveryboy.core.network.ComplianceEvalState.COMMUNICATION_ERROR -> {
                        setComplianceStatus("error")
                        setComplianceRequired("1")
                        setComplianceCanActivate("0")
                    }
                }
            }
            AppResult.Success(loginUser)
        } catch (t: Throwable) {
            mapThrowable(t)
        }
    }

    override suspend fun requestPasswordReset(mobile: String): AppResult<RiderForgotRequestResult> =
        withContext(Dispatchers.IO) {
            if (ApiEnvironment.usesNestJs()) {
                return@withContext try {
                    val api = NestJsRiderMobileService.create(APIClient.baseUrl) { null }
                    val response = api.recoveryRequest(JsonObject().apply {
                        addProperty("mobile", mobile.trim())
                    }).execute()
                    val rawJson = response.body() ?: response.errorBody()?.string()?.let { raw ->
                        runCatching { JsonParser.parseString(raw).asJsonObject }.getOrNull()
                    }
                    if (!response.isSuccessful) {
                        val msg = CashJson.asString(rawJson, "message").ifBlank {
                            "No se pudo solicitar el código de recuperación (código ${response.code()})."
                        }
                        return@withContext AppResult.Error(msg, ErrorKind.SERVER, response.code())
                    }
                    AppResult.Success(
                        RiderForgotRequestResult(
                            responseMessage = CashJson.asString(rawJson, "message").ifBlank { "Código enviado." },
                            otp = CashJson.asString(rawJson, "otp"),
                            mobileMasked = CashJson.asString(rawJson, "mobile_masked")
                        )
                    )
                } catch (t: Throwable) {
                    mapThrowable(t)
                }
            }
            try {
                val body = JsonObject().apply {
                    addProperty("action", "request")
                    addProperty("mobile", mobile)
                }
                val response = APIClient.getInterface().forgotPassword(body).execute()
                val rawJson = response.body() ?: response.errorBody()?.string()?.let { raw ->
                    runCatching { JsonParser.parseString(raw).asJsonObject }.getOrNull()
                }
                if (rawJson == null) {
                    return@withContext AppResult.Error(
                        message = "El servidor respondió ${response.code()} sin datos.",
                        kind = ErrorKind.SERVER,
                        httpCode = response.code()
                    )
                }
                val msg = CashJson.asString(rawJson, "ResponseMsg")
                if (!"true".equals(CashJson.asString(rawJson, "Result"), ignoreCase = true)) {
                    return@withContext AppResult.Error(
                        message = msg.ifBlank { "No se pudo solicitar el código de recuperación." },
                        kind = ErrorKind.SERVER,
                        httpCode = response.code()
                    )
                }
                AppResult.Success(
                    RiderForgotRequestResult(
                        responseMessage = msg,
                        otp = CashJson.asString(rawJson, "otp"),
                        mobileMasked = CashJson.asString(rawJson, "mobile_masked")
                    )
                )
            } catch (t: Throwable) {
                mapThrowable(t)
            }
        }

    override suspend fun confirmPasswordReset(
        mobile: String,
        otp: String,
        password: String,
        passwordConfirm: String
    ): AppResult<String> = withContext(Dispatchers.IO) {
        if (ApiEnvironment.usesNestJs()) {
            return@withContext try {
                val api = NestJsRiderMobileService.create(APIClient.baseUrl) { null }
                val response = api.recoveryConfirm(JsonObject().apply {
                    addProperty("mobile", mobile.trim())
                    addProperty("otp", otp.trim())
                    addProperty("password", password)
                    addProperty("password_confirm", passwordConfirm)
                }).execute()
                val rawJson = response.body() ?: response.errorBody()?.string()?.let { raw ->
                    runCatching { JsonParser.parseString(raw).asJsonObject }.getOrNull()
                }
                if (!response.isSuccessful) {
                    val msg = CashJson.asString(rawJson, "message").ifBlank {
                        "No se pudo restablecer la contraseña (código ${response.code()})."
                    }
                    return@withContext AppResult.Error(msg, ErrorKind.SERVER, response.code())
                }
                AppResult.Success(CashJson.asString(rawJson, "message").ifBlank { "Contraseña restablecida correctamente." })
            } catch (t: Throwable) {
                mapThrowable(t)
            }
        }
        try {
            val body = JsonObject().apply {
                addProperty("action", "reset")
                addProperty("mobile", mobile)
                addProperty("otp", otp)
                addProperty("password", password)
                addProperty("password_confirm", passwordConfirm)
            }
            val response = APIClient.getInterface().forgotPassword(body).execute()
            val rawJson = response.body() ?: response.errorBody()?.string()?.let { raw ->
                runCatching { JsonParser.parseString(raw).asJsonObject }.getOrNull()
            }
            if (rawJson == null) {
                return@withContext AppResult.Error(
                    message = "El servidor respondió ${response.code()} sin datos.",
                    kind = ErrorKind.SERVER,
                    httpCode = response.code()
                )
            }
            val msg = CashJson.asString(rawJson, "ResponseMsg")
            if (!"true".equals(CashJson.asString(rawJson, "Result"), ignoreCase = true)) {
                return@withContext AppResult.Error(
                    message = msg.ifBlank { "No se pudo restablecer la contraseña." },
                    kind = ErrorKind.SERVER,
                    httpCode = response.code()
                )
            }
            AppResult.Success(msg.ifBlank { "Contraseña restablecida correctamente." })
        } catch (t: Throwable) {
            mapThrowable(t)
        }
    }

    override suspend fun changePassword(
        riderId: String,
        currentPassword: String,
        newPassword: String,
        passwordConfirm: String
    ): AppResult<String> = withContext(Dispatchers.IO) {
        if (ApiEnvironment.usesNestJs()) {
            return@withContext try {
                val api = NestJsRiderMobileService.create(APIClient.baseUrl) {
                    MyApplication.mContext?.let { SessionManager(it).getStringData(SessionManager.KEY_TOKEN) }
                }
                val response = api.changePassword(JsonObject().apply {
                    addProperty("current_password", currentPassword)
                    addProperty("new_password", newPassword)
                    addProperty("password_confirm", passwordConfirm)
                }).execute()
                val rawJson = response.body() ?: response.errorBody()?.string()?.let { raw ->
                    runCatching { JsonParser.parseString(raw).asJsonObject }.getOrNull()
                }
                if (!response.isSuccessful) {
                    val isUnauth = response.code() == 401
                    val msg = CashJson.asString(rawJson, "message").ifBlank {
                        if (isUnauth) "Tu sesión expiró o fue revocada. Inicia sesión nuevamente."
                        else "No se pudo cambiar la contraseña (código ${response.code()})."
                    }
                    return@withContext AppResult.Error(
                        msg,
                        if (isUnauth) ErrorKind.UNAUTHORIZED else ErrorKind.SERVER,
                        response.code()
                    )
                }
                AppResult.Success(CashJson.asString(rawJson, "message").ifBlank { "Contraseña actualizada correctamente." })
            } catch (t: Throwable) {
                mapThrowable(t)
            }
        }
        try {
            val body = JsonObject().apply {
                addProperty("rid", riderId)
                addProperty("current_password", currentPassword)
                addProperty("new_password", newPassword)
                addProperty("password_confirm", passwordConfirm)
            }
            val response = APIClient.getInterface().changePassword(body).execute()
            val rawJson = response.body() ?: response.errorBody()?.string()?.let { raw ->
                runCatching { JsonParser.parseString(raw).asJsonObject }.getOrNull()
            }
            if (rawJson == null) {
                return@withContext AppResult.Error(
                    message = "El servidor respondió ${response.code()} sin datos.",
                    kind = ErrorKind.SERVER,
                    httpCode = response.code()
                )
            }
            val msg = CashJson.asString(rawJson, "ResponseMsg")
            if (!"true".equals(CashJson.asString(rawJson, "Result"), ignoreCase = true)) {
                return@withContext AppResult.Error(
                    message = msg.ifBlank { "No se pudo cambiar la contraseña." },
                    kind = ErrorKind.SERVER,
                    httpCode = response.code()
                )
            }
            AppResult.Success(msg.ifBlank { "Contraseña actualizada correctamente." })
        } catch (t: Throwable) {
            mapThrowable(t)
        }
    }

    private fun mapThrowable(t: Throwable): AppResult.Error {
        val kind = when (t) {
            is SocketTimeoutException -> ErrorKind.TIMEOUT
            is IOException -> ErrorKind.NETWORK
            else -> ErrorKind.UNKNOWN
        }
        return AppResult.Error(message = ApiErrorMapper.mapFailure(t), kind = kind)
    }
}
