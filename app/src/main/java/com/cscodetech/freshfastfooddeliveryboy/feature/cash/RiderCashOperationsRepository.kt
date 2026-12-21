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
                if (ApiEnvironment.current() == ApiEnvironment.INTEGRATED_LAB) {
                    nestService().earnings().execute()
                } else {
                    APIClient.getInterface().cashRegister(JsonObject().apply {
                        addProperty("rid", riderId)
                        addProperty("action", "status")
                    }).execute()
                }
            },
            mapper = { raw ->
                val shift = raw.get("shift")?.takeIf { it.isJsonObject }?.asJsonObject
                if (shift == null) {
                    CashOrdersSnapshot(hasShift = false)
                } else {
                    val ordersJson = shift.get("orders")?.takeIf { it.isJsonArray }?.asJsonArray
                    val orders = buildList {
                        if (ordersJson != null) {
                            for (i in 0 until ordersJson.size()) {
                                val row = ordersJson.get(i)?.takeIf { it.isJsonObject }?.asJsonObject ?: continue
                                add(
                                    CashEarnOrderItem(
                                        orderId = CashJson.asString(row, "order_id"),
                                        riderAmount = CashJson.asString(row, "rider_amount"),
                                        deliveryFee = CashJson.asString(row, "delivery_fee"),
                                        completedAt = CashJson.asString(row, "completed_at")
                                    )
                                )
                            }
                        }
                    }
                    CashOrdersSnapshot(
                        ordersCount = CashJson.asString(shift, "orders_count").ifBlank { "0" },
                        riderPct = CashJson.asString(shift, "rider_pct").ifBlank { "0" },
                        rechargeBalance = CashJson.asString(shift, "recharge_balance").ifBlank { "0" },
                        orders = orders,
                        hasShift = true
                    )
                }
            }
        )

    override suspend fun fetchCashMovements(riderId: String): AppResult<CashMovementsSnapshot> =
        executeJsonCall(
            call = {
                if (ApiEnvironment.current() == ApiEnvironment.INTEGRATED_LAB) {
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
        executeJsonCall(
            call = {
                if (ApiEnvironment.current() == ApiEnvironment.INTEGRATED_LAB) {
                    nestService().cashHandover(
                        transactionId,
                        JsonObject().apply { addProperty("status", handoverStatus) }
                    ).execute()
                } else {
                    APIClient.getInterface().cashRegister(JsonObject().apply {
                        addProperty("rid", riderId)
                        addProperty("action", "handover")
                        addProperty("transaction_id", transactionId)
                        addProperty("handover_status", handoverStatus)
                    }).execute()
                }
            },
            mapper = { raw -> parseMovements(raw) }
        )

    override suspend fun fetchCashReport(
        riderId: String,
        from: String,
        to: String
    ): AppResult<CashReportSnapshot> =
        executeJsonCall(
            call = {
                if (ApiEnvironment.current() == ApiEnvironment.INTEGRATED_LAB) {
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
                val report = raw.get("report")?.takeIf { it.isJsonObject }?.asJsonObject
                val dashboard = raw.get("dashboard")?.takeIf { it.isJsonObject }?.asJsonObject ?: report
                val fromRes = CashJson.asString(report, "from").ifBlank { from }
                val toRes = CashJson.asString(report, "to").ifBlank { to }
                val sessionsCount = CashJson.firstNonEmpty(
                    CashJson.asString(dashboard, "sessions_count"),
                    if (report?.has("sessions") == true && report.get("sessions").isJsonArray)
                        report.getAsJsonArray("sessions").size().toString() else "0"
                )
                val chart = when {
                    report?.has("chart") == true && report.get("chart").isJsonObject -> report.getAsJsonObject("chart")
                    dashboard?.has("chart") == true && dashboard.get("chart").isJsonObject -> dashboard.getAsJsonObject("chart")
                    else -> null
                }
                val movements = report?.get("movements")?.takeIf { it.isJsonArray }?.asJsonArray
                val openingFloat = CashJson.firstNonEmpty(
                    CashJson.asString(dashboard, "opening_float"),
                    CashJson.asString(dashboard, "opening_float_total"),
                    "0"
                )
                val onHand = CashJson.firstNonEmpty(
                    CashJson.asString(chart, "balance_on_hand"),
                    CashJson.sumStrings(CashJson.asString(dashboard, "cash_held"), openingFloat)
                ).ifBlank { "0" }
                var totalIn = CashJson.asString(chart, "total_in")
                var totalOut = CashJson.asString(chart, "total_out")
                var points = CashJson.parseChartPoints(chart)
                if (points.isEmpty() && movements != null) {
                    val fakeShift = JsonObject().apply { addProperty("opening_float", openingFloat) }
                    val fallback = CashJson.buildChartFromMovements(fakeShift, movements)
                    points = fallback.points
                    if (totalIn.isBlank()) totalIn = fallback.totalIn
                    if (totalOut.isBlank()) totalOut = fallback.totalOut
                }
                if (totalIn.isBlank()) {
                    totalIn = CashJson.firstNonEmpty(
                        CashJson.asString(dashboard, "received_total"),
                        CashJson.asString(dashboard, "cash_collected"),
                        "0"
                    )
                }
                if (totalOut.isBlank()) {
                    totalOut = CashJson.firstNonEmpty(CashJson.asString(dashboard, "cash_delivered"), "0")
                }
                CashReportSnapshot(
                    from = fromRes,
                    to = toRes,
                    sessionsCount = sessionsCount,
                    ordersCount = CashJson.firstNonEmpty(CashJson.asString(dashboard, "orders_count"), "0"),
                    openingFloat = openingFloat,
                    receivedTotal = CashJson.firstNonEmpty(
                        CashJson.asString(dashboard, "received_total"),
                        CashJson.asString(dashboard, "cash_collected"),
                        "0"
                    ),
                    earnedTotal = CashJson.asString(dashboard, "earned_total").ifBlank { "0" },
                    expectedCash = CashJson.firstNonEmpty(
                        CashJson.asString(dashboard, "expected_cash"),
                        CashJson.asString(dashboard, "expected_cash_total"),
                        "0"
                    ),
                    cashDelivered = CashJson.asString(dashboard, "cash_delivered").ifBlank { "0" },
                    cashHeld = CashJson.asString(dashboard, "cash_held").ifBlank { "0" },
                    onHand = onHand,
                    totalIn = totalIn,
                    totalOut = totalOut,
                    chartPoints = points
                )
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
                if (ApiEnvironment.current() == ApiEnvironment.INTEGRATED_LAB) {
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
                val balance = CashJson.firstNonEmpty(
                    CashJson.asString(raw, "balance"),
                    CashJson.asString(raw, "max_total"),
                    "0"
                )
                val hasMoreStr = CashJson.asString(raw, "has_more")
                val hasMore = hasMoreStr == "1" || hasMoreStr.equals("true", ignoreCase = true)
                val nextOffset = CashJson.asString(raw, "next_offset").toIntOrNull() ?: (offset + limit)
                val arr = raw.get("recharges")?.takeIf { it.isJsonArray }?.asJsonArray
                val list = buildList {
                    if (arr != null) {
                        for (i in 0 until arr.size()) {
                            val row = arr.get(i)?.takeIf { it.isJsonObject }?.asJsonObject ?: continue
                            add(
                                RechargeRecord(
                                    amount = CashJson.asString(row, "amount"),
                                    status = CashJson.asString(row, "status"),
                                    reloadDate = CashJson.asString(row, "reload_date")
                                )
                            )
                        }
                    }
                }
                RechargePage(
                    balance = balance,
                    recharges = list,
                    hasMore = hasMore,
                    nextOffset = nextOffset
                )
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
