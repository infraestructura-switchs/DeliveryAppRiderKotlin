package com.cscodetech.freshfastfooddeliveryboy.feature.cash

import com.cscodetech.freshfastfooddeliveryboy.MyApplication
import com.cscodetech.freshfastfooddeliveryboy.core.network.ApiEnvironment
import com.cscodetech.freshfastfooddeliveryboy.core.network.NestJsRiderMobileService
import com.cscodetech.freshfastfooddeliveryboy.core.result.AppResult
import com.cscodetech.freshfastfooddeliveryboy.core.result.ErrorKind
import com.cscodetech.freshfastfooddeliveryboy.retrofit.APIClient
import com.cscodetech.freshfastfooddeliveryboy.retrofit.ApiErrorMapper
import com.cscodetech.freshfastfooddeliveryboy.utils.CashFlowChartView
import com.cscodetech.freshfastfooddeliveryboy.utils.CashJson
import com.cscodetech.freshfastfooddeliveryboy.utils.SessionManager
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.net.SocketTimeoutException
import java.util.UUID

data class CashEarnOrderItem(
    val orderId: String,
    val riderAmount: String,
    val deliveryFee: String,
    val completedAt: String
)

data class CashOrdersSnapshot(
    val ordersCount: String = "0",
    val riderPct: String = "0",
    val rechargeBalance: String = "0",
    val orders: List<CashEarnOrderItem> = emptyList(),
    val hasShift: Boolean = false
)

data class CashMovementItem(
    val id: String,
    val type: String,
    val orderId: String,
    val amount: String,
    val reason: String,
    val happenedAt: String,
    val handoverStatus: String
) {
    val isCashSale: Boolean get() = type == "cash_sale"
    val isDelivered: Boolean get() = handoverStatus == "delivered"
}

data class CashMovementsSnapshot(
    val movements: List<CashMovementItem> = emptyList(),
    val responseMessage: String = ""
)

data class CashReportSnapshot(
    val from: String,
    val to: String,
    val sessionsCount: String,
    val ordersCount: String,
    val openingFloat: String,
    val receivedTotal: String,
    val earnedTotal: String,
    val expectedCash: String,
    val cashDelivered: String,
    val cashHeld: String,
    val onHand: String,
    val totalIn: String,
    val totalOut: String,
    val chartPoints: List<CashFlowChartView.Point>
)

data class DenominationOption(
    val id: String,
    val value: Double,
    val label: String
)

data class RechargeRecord(
    val amount: String,
    val status: String,
    val reloadDate: String
)

data class RechargePage(
    val balance: String,
    val recharges: List<RechargeRecord>,
    val hasMore: Boolean,
    val nextOffset: Int
)

interface RiderCashOperationsRepository {
    suspend fun fetchCashOrders(riderId: String): AppResult<CashOrdersSnapshot>
    suspend fun fetchCashMovements(riderId: String): AppResult<CashMovementsSnapshot>
    suspend fun updateHandover(
        riderId: String,
        transactionId: String,
        handoverStatus: String
    ): AppResult<CashMovementsSnapshot>
    suspend fun fetchCashReport(riderId: String, from: String, to: String): AppResult<CashReportSnapshot>
    suspend fun fetchBaseAmount(riderId: String): AppResult<String>
    suspend fun updateBaseAmount(
        riderId: String,
        amount: String,
        counts: JsonObject?
    ): AppResult<String>
    suspend fun fetchDenominations(riderId: String): AppResult<List<DenominationOption>>
    suspend fun fetchRecharges(
        riderId: String,
        limit: Int,
        offset: Int,
        days: Int?
    ): AppResult<RechargePage>
    suspend fun submitRecharge(
        riderId: String,
        amount: String,
        jpegBytes: ByteArray
    ): AppResult<String>
}

class RemoteRiderCashOperationsRepository : RiderCashOperationsRepository {

    private fun nestService(): NestJsRiderMobileService =
        NestJsRiderMobileService.create(APIClient.baseUrl) {
            MyApplication.mContext?.let { SessionManager(it).getStringData(SessionManager.KEY_TOKEN) }
        }

    override suspend fun fetchCashOrders(riderId: String): AppResult<CashOrdersSnapshot> =
        executeJsonCall(
            call = {
                if (ApiEnvironment.usesNestJs()) {
                    nestService().earnings().execute()
                } else {
                    APIClient.getInterface().cashRegister(JsonObject().apply {
                        addProperty("rid", riderId)
                        addProperty("action", "status")
                    }).execute()
                }
            },
            mapper = { raw ->
                com.cscodetech.freshfastfooddeliveryboy.core.network.NestJsRiderJsonParsers.parseCashOrders(raw)
            }
        )

    override suspend fun fetchCashMovements(riderId: String): AppResult<CashMovementsSnapshot> =
        executeJsonCall(
            call = {
                if (ApiEnvironment.usesNestJs()) {
                    nestService().cashStatus().execute()
                } else {
                    APIClient.getInterface().cashRegister(JsonObject().apply {
                        addProperty("rid", riderId)
                        addProperty("action", "status")
                    }).execute()
                }
            },
            mapper = { raw -> parseMovements(raw) }
        )

    override suspend fun updateHandover(
        riderId: String,
        transactionId: String,
        handoverStatus: String
    ): AppResult<CashMovementsSnapshot> =
        if (ApiEnvironment.usesNestJs()) {
            withContext(Dispatchers.IO) {
                try {
                    val api = nestService()
                    val handoverResp = api.cashHandover(
                        transactionId,
                        JsonObject().apply { addProperty("status", handoverStatus) }
                    ).execute()
                    val ackRaw = handoverResp.body() ?: handoverResp.errorBody()?.string()?.let {
                        runCatching { JsonParser.parseString(it).asJsonObject }.getOrNull()
                    }
                    if (!handoverResp.isSuccessful || !com.cscodetech.freshfastfooddeliveryboy.core.network.NestJsRiderJsonParsers.isValidHandoverAck(ackRaw)) {
                        val isUnauth = handoverResp.code() == 401
                        val msg = CashJson.asString(ackRaw, "message").ifBlank {
                            if (isUnauth) "Tu sesión expiró o fue revocada. Inicia sesión nuevamente."
                            else "No se pudo actualizar la entrega de recaudo (código ${handoverResp.code()})."
                        }
                        return@withContext AppResult.Error(
                            msg,
                            if (isUnauth) ErrorKind.UNAUTHORIZED else ErrorKind.SERVER,
                            handoverResp.code()
                        )
                    }
                    // CON-03 #4: NestJS handover returns {id, status}; refresh movements from cashStatus().
                    val statusResp = api.cashStatus().execute()
                    val statusBody = statusResp.body()
                    if (!statusResp.isSuccessful || statusBody == null) {
                        val isUnauth = statusResp.code() == 401
                        return@withContext AppResult.Error(
                            if (isUnauth) "Tu sesión expiró o fue revocada. Inicia sesión nuevamente."
                            else "Recaudo registrado, pero no se pudo recargar los movimientos (código ${statusResp.code()}).",
                            if (isUnauth) ErrorKind.UNAUTHORIZED else ErrorKind.SERVER,
                            statusResp.code()
                        )
                    }
                    AppResult.Success(parseMovements(statusBody).copy(responseMessage = "Estado de entrega actualizado."))
                } catch (t: Throwable) {
                    val kind = when (t) {
                        is SocketTimeoutException -> ErrorKind.TIMEOUT
                        is IOException -> ErrorKind.NETWORK
                        else -> ErrorKind.UNKNOWN
                    }
                    AppResult.Error(ApiErrorMapper.mapFailure(t), kind)
                }
            }
        } else {
            executeJsonCall(
                call = {
                    APIClient.getInterface().cashRegister(JsonObject().apply {
                        addProperty("rid", riderId)
                        addProperty("action", "handover")
                        addProperty("transaction_id", transactionId)
                        addProperty("handover_status", handoverStatus)
                    }).execute()
                },
                mapper = { raw -> parseMovements(raw) }
            )
        }

    override suspend fun fetchCashReport(
        riderId: String,
        from: String,
        to: String
    ): AppResult<CashReportSnapshot> =
        executeJsonCall(
            call = {
                if (ApiEnvironment.usesNestJs()) {
                    nestService().cashReport(from, to).execute()
                } else {
                    APIClient.getInterface().cashRegister(JsonObject().apply {
                        addProperty("rid", riderId)
                        addProperty("action", "report")
                        addProperty("from", from)
                        addProperty("to", to)
                    }).execute()
                }
            },
            mapper = { raw ->
                com.cscodetech.freshfastfooddeliveryboy.core.network.NestJsRiderJsonParsers
                    .parseCashReport(raw, from, to)
            }
        )

    override suspend fun fetchBaseAmount(riderId: String): AppResult<String> =
        executeJsonCall(
            call = {
                APIClient.getInterface().getBaseAmount(JsonObject().apply {
                    addProperty("rider_id", riderId)
                }).execute()
            },
            mapper = { raw -> CashJson.asString(raw, "last_amount").ifBlank { "0" } }
        )

    override suspend fun updateBaseAmount(
        riderId: String,
        amount: String,
        counts: JsonObject?
    ): AppResult<String> =
        executeJsonCall(
            call = {
                val body = JsonObject().apply {
                    addProperty("rider_id", riderId)
                    addProperty("amount", amount.toBigDecimalOrNull() ?: 0)
                    if (counts != null && counts.size() > 0) {
                        add("counts", counts)
                    }
                }
                APIClient.getInterface().updateBaseAmount(body).execute()
            },
            mapper = { raw -> CashJson.asString(raw, "ResponseMsg") }
        )

    override suspend fun fetchDenominations(riderId: String): AppResult<List<DenominationOption>> =
        executeJsonCall(
            call = {
                if (ApiEnvironment.current() == ApiEnvironment.INTEGRATED_LAB) {
                    nestService().cashStatus().execute()
                } else {
                    APIClient.getInterface().getDenominations(JsonObject().apply {
                        addProperty("rid", riderId)
                    }).execute()
                }
            },
            mapper = { raw ->
                val arr: JsonArray? = raw.get("denominations")?.takeIf { it.isJsonArray }?.asJsonArray
                buildList {
                    if (arr != null) {
                        for (i in 0 until arr.size()) {
                            val row = arr.get(i)?.takeIf { it.isJsonObject }?.asJsonObject ?: continue
                            val id = CashJson.asString(row, "id").ifBlank { i.toString() }
                            val value = CashJson.asString(row, "value").toDoubleOrNull() ?: continue
                            val label = CashJson.asString(row, "label").ifBlank { value.toLong().toString() }
                            add(DenominationOption(id = id, value = value, label = label))
                        }
                    }
                }
            }
        )

    override suspend fun fetchRecharges(
        riderId: String,
        limit: Int,
        offset: Int,
        days: Int?
    ): AppResult<RechargePage> =
        executeJsonCall(
            call = {
                if (ApiEnvironment.usesNestJs()) {
                    nestService().ledger(limit, offset).execute()
                } else {
                    val body = JsonObject().apply {
                        addProperty("rider_id", riderId)
                        addProperty("limit", limit)
                        addProperty("offset", offset)
                        if (days != null) addProperty("days", days)
                    }
                    APIClient.getInterface().getRecharge(body).execute()
                }
            },
            mapper = { raw ->
                com.cscodetech.freshfastfooddeliveryboy.core.network.NestJsRiderJsonParsers
                    .parseRecharges(raw, offset, limit)
            }
        )

    override suspend fun submitRecharge(
        riderId: String,
        amount: String,
        jpegBytes: ByteArray
    ): AppResult<String> =
        executeJsonCall(
            call = {
                if (ApiEnvironment.current() == ApiEnvironment.INTEGRATED_LAB) {
                    val body = JsonObject().apply {
                        addProperty("amount", amount.trim().toDoubleOrNull() ?: 0.0)
                        addProperty("idempotency_key", "rch-${UUID.randomUUID().toString().replace("-", "")}")
                    }
                    nestService().createRecharge(body).execute()
                } else {
                    val imagePart = MultipartBody.Part.createFormData(
                        "img",
                        "image.jpg",
                        jpegBytes.toRequestBody("image/jpeg".toMediaType())
                    )
                    val riderBody = riderId.toRequestBody("text/plain".toMediaType())
                    val amountBody = amount.toRequestBody("text/plain".toMediaType())
                    APIClient.getInterface().updateRecharge(riderBody, amountBody, imagePart).execute()
                }
            },
            mapper = { raw ->
                CashJson.firstNonEmpty(
                    CashJson.asString(raw, "ResponseMsg"),
                    CashJson.asString(raw, "message"),
                    "Solicitud de recarga registrada."
                )
            }
        )

    private fun parseMovements(raw: JsonObject): CashMovementsSnapshot {
        val arr = raw.get("movements")?.takeIf { it.isJsonArray }?.asJsonArray
        val list = buildList {
            if (arr != null) {
                for (i in 0 until arr.size()) {
                    val row = arr.get(i)?.takeIf { it.isJsonObject }?.asJsonObject ?: continue
                    add(
                        CashMovementItem(
                            id = CashJson.asString(row, "id"),
                            type = CashJson.asString(row, "type"),
                            orderId = CashJson.asString(row, "order_id"),
                            amount = CashJson.asString(row, "amount"),
                            reason = CashJson.asString(row, "reason"),
                            happenedAt = CashJson.asString(row, "happened_at"),
                            handoverStatus = CashJson.asString(row, "handover_status")
                        )
                    )
                }
            }
        }
        return CashMovementsSnapshot(
            movements = list,
            responseMessage = CashJson.asString(raw, "ResponseMsg")
        )
    }

    private suspend fun <T> executeJsonCall(
        call: () -> retrofit2.Response<JsonObject>,
        mapper: (JsonObject) -> T
    ): AppResult<T> = withContext(Dispatchers.IO) {
        try {
            val response = call()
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
            if (ApiEnvironment.usesNestJs()) {
                if (!response.isSuccessful) {
                    val isUnauth = response.code() == 401
                    val nestMsg = CashJson.firstNonEmpty(
                        CashJson.asString(raw, "message"),
                        CashJson.asString(raw, "ResponseMsg")
                    )
                    return@withContext AppResult.Error(
                        nestMsg.ifBlank {
                            if (isUnauth) "Tu sesión expiró o fue revocada. Inicia sesión nuevamente."
                            else "No se pudo completar la operación (código ${response.code()})."
                        },
                        if (isUnauth) ErrorKind.UNAUTHORIZED else ErrorKind.SERVER,
                        response.code()
                    )
                }
                return@withContext AppResult.Success(mapper(raw))
            }
            val msg = CashJson.asString(raw, "ResponseMsg")
            if (!"true".equals(CashJson.asString(raw, "Result"), ignoreCase = true)) {
                return@withContext AppResult.Error(
                    msg.ifBlank { "No se pudo completar la operación." },
                    if (response.code() == 401) ErrorKind.UNAUTHORIZED else ErrorKind.SERVER,
                    response.code()
                )
            }
            AppResult.Success(mapper(raw))
        } catch (t: Throwable) {
            val kind = when (t) {
                is SocketTimeoutException -> ErrorKind.TIMEOUT
                is IOException -> ErrorKind.NETWORK
                else -> ErrorKind.UNKNOWN
            }
            AppResult.Error(ApiErrorMapper.mapFailure(t), kind)
        }
    }
}
