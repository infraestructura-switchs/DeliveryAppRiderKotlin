package com.cscodetech.freshfastfooddeliveryboy.feature.cash

import com.cscodetech.freshfastfooddeliveryboy.MyApplication
import com.cscodetech.freshfastfooddeliveryboy.core.network.ApiEnvironment
import com.cscodetech.freshfastfooddeliveryboy.core.network.NestJsRiderMobileService
import com.cscodetech.freshfastfooddeliveryboy.core.result.AppResult
import com.cscodetech.freshfastfooddeliveryboy.core.result.ErrorKind
import com.cscodetech.freshfastfooddeliveryboy.feature.integration.NestJsRiderMappers
import com.cscodetech.freshfastfooddeliveryboy.retrofit.APIClient
import com.cscodetech.freshfastfooddeliveryboy.retrofit.ApiErrorMapper
import com.cscodetech.freshfastfooddeliveryboy.utils.CashJson
import com.cscodetech.freshfastfooddeliveryboy.utils.SessionManager
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.SocketTimeoutException

data class CashSessionSnapshot(
    val hasOpenSession: Boolean = false,
    val openedAt: String = "",
    val openingFloat: String = "0",
    val receivedCash: String = "0",
    val earned: String = "0",
    val ordersCount: String = "0",
    val deliveredCash: String = "0",
    val heldCash: String = "0",
    val expectedCash: String = "0",
    val responseMessage: String = ""
)

interface RiderCashRepository {
    suspend fun fetchStatus(riderId: String): AppResult<CashSessionSnapshot>
    suspend fun openSession(riderId: String, openingFloat: String): AppResult<CashSessionSnapshot>
    suspend fun closeSession(riderId: String, countedCash: String, note: String): AppResult<CashSessionSnapshot>
}

class RemoteRiderCashRepository : RiderCashRepository {

    private fun nestService(): NestJsRiderMobileService =
        NestJsRiderMobileService.create(APIClient.baseUrl) {
            MyApplication.mContext?.let { SessionManager(it).getStringData(SessionManager.KEY_TOKEN) }
        }

    override suspend fun fetchStatus(riderId: String): AppResult<CashSessionSnapshot> =
        if (ApiEnvironment.current() == ApiEnvironment.INTEGRATED_LAB) {
            withContext(Dispatchers.IO) {
                runCatching {
                    val api = nestService()
                    val cash = api.cashStatus().execute().body()
                    val earn = api.earnings().execute().body()
                    AppResult.Success(NestJsRiderMappers.mapCashAndEarnings(cash, earn))
                }.getOrElse { AppResult.Error(ApiErrorMapper.mapFailure(it), ErrorKind.NETWORK) }
            }
        } else {
            callCash(JsonObject().apply {
                addProperty("rid", riderId)
                addProperty("action", "status")
            })
        }

    override suspend fun openSession(riderId: String, openingFloat: String): AppResult<CashSessionSnapshot> =
        if (ApiEnvironment.current() == ApiEnvironment.INTEGRATED_LAB) {
            withContext(Dispatchers.IO) {
                runCatching {
                    val api = nestService()
                    val body = JsonObject().apply {
                        openingFloat.trim().toDoubleOrNull()?.let { addProperty("opening_float", it) }
                    }
                    val resp = api.cashOpen(body).execute()
                    if (!resp.isSuccessful) {
                        AppResult.Error("Error ${resp.code()} al abrir caja.", ErrorKind.SERVER, resp.code())
                    } else {
                        val cash = api.cashStatus().execute().body()
                        val earn = api.earnings().execute().body()
                        AppResult.Success(NestJsRiderMappers.mapCashAndEarnings(cash, earn).copy(responseMessage = "Caja abierta (INTEGRATED_LAB)"))
                    }
                }.getOrElse { AppResult.Error(ApiErrorMapper.mapFailure(it), ErrorKind.NETWORK) }
            }
        } else {
            callCash(JsonObject().apply {
                addProperty("rid", riderId)
                addProperty("action", "open")
                addProperty("opening_float", openingFloat.trim())
            })
        }

    override suspend fun closeSession(
        riderId: String,
        countedCash: String,
        note: String
    ): AppResult<CashSessionSnapshot> =
        if (ApiEnvironment.current() == ApiEnvironment.INTEGRATED_LAB) {
            withContext(Dispatchers.IO) {
                runCatching {
                    val api = nestService()
                    val body = JsonObject().apply {
                        addProperty("counted_cash", countedCash.trim().toDoubleOrNull() ?: 0.0)
                        if (note.isNotBlank()) addProperty("note", note.trim())
                    }
                    val resp = api.cashClose(body).execute()
                    if (!resp.isSuccessful) {
                        AppResult.Error("Error ${resp.code()} al cerrar caja.", ErrorKind.SERVER, resp.code())
                    } else {
                        val cash = api.cashStatus().execute().body()
                        val earn = api.earnings().execute().body()
                        AppResult.Success(NestJsRiderMappers.mapCashAndEarnings(cash, earn).copy(responseMessage = "Cierre enviado para aprobación."))
                    }
                }.getOrElse { AppResult.Error(ApiErrorMapper.mapFailure(it), ErrorKind.NETWORK) }
            }
        } else {
            callCash(JsonObject().apply {
                addProperty("rid", riderId)
                addProperty("action", "close")
                addProperty("counted_cash", countedCash.trim())
                addProperty("note", note.trim())
            })
        }

    private suspend fun callCash(body: JsonObject): AppResult<CashSessionSnapshot> =
        withContext(Dispatchers.IO) {
            try {
                val response = APIClient.getInterface().cashRegister(body).execute()
                val raw = response.body() ?: response.errorBody()?.string()?.let {
                    runCatching { JsonParser.parseString(it).asJsonObject }.getOrNull()
                }
                if (raw == null) {
                    return@withContext AppResult.Error(
                        "El servidor respondió ${response.code()} sin datos.",
                        if (response.code() == 401) ErrorKind.UNAUTHORIZED else ErrorKind.SERVER,
                        response.code()
                    )
                }
                val msg = CashJson.asString(raw, "ResponseMsg")
                if (!"true".equals(CashJson.asString(raw, "Result"), ignoreCase = true)) {
                    return@withContext AppResult.Error(
                        msg.ifBlank { "No se pudo consultar la caja diaria." },
                        ErrorKind.SERVER,
                        response.code()
                    )
                }
                val session = raw.get("session")?.takeIf { it.isJsonObject }?.asJsonObject
                val shift = raw.get("shift")?.takeIf { it.isJsonObject }?.asJsonObject
                val register = raw.get("register")?.takeIf { it.isJsonObject }?.asJsonObject
                val src = session ?: register
                val open = session != null || "open".equals(CashJson.asString(register, "status"), ignoreCase = true)

                AppResult.Success(
                    CashSessionSnapshot(
                        hasOpenSession = open,
                        openedAt = CashJson.asString(src, "opened_at"),
                        openingFloat = firstNonBlank(src, shift, "opening_float"),
                        receivedCash = firstNonBlank(src, shift, "collected_cash", "cash_received"),
                        earned = firstNonBlank(shift, src, "earned", "commission_total"),
                        ordersCount = firstNonBlank(shift, src, "orders_count", "total_orders"),
                        deliveredCash = firstNonBlank(src, shift, "delivered_cash", "handover_total"),
                        heldCash = firstNonBlank(src, shift, "held_cash", "cash_in_hand"),
                        expectedCash = firstNonBlank(src, shift, "expected_cash"),
                        responseMessage = msg
                    )
                )
            } catch (t: Throwable) {
                val kind = when (t) {
                    is SocketTimeoutException -> ErrorKind.TIMEOUT
                    is IOException -> ErrorKind.NETWORK
                    else -> ErrorKind.UNKNOWN
                }
                AppResult.Error(ApiErrorMapper.mapFailure(t), kind)
            }
        }

    private fun firstNonBlank(primary: JsonObject?, secondary: JsonObject?, vararg keys: String): String {
        for (k in keys) {
            val v1 = CashJson.asString(primary, k)
            if (v1.isNotBlank()) return v1
            val v2 = CashJson.asString(secondary, k)
            if (v2.isNotBlank()) return v2
        }
        return "0"
    }
}
