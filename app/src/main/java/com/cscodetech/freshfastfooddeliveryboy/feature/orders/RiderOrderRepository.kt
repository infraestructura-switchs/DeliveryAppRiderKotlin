package com.cscodetech.freshfastfooddeliveryboy.feature.orders

import com.cscodetech.freshfastfooddeliveryboy.MyApplication
import com.cscodetech.freshfastfooddeliveryboy.core.network.ApiEnvironment
import com.cscodetech.freshfastfooddeliveryboy.core.network.NestJsRiderMobileService
import com.cscodetech.freshfastfooddeliveryboy.core.result.AppResult
import com.cscodetech.freshfastfooddeliveryboy.core.result.ErrorKind
import com.cscodetech.freshfastfooddeliveryboy.model.OrderIssueReason
import com.cscodetech.freshfastfooddeliveryboy.model.RestResponse
import com.cscodetech.freshfastfooddeliveryboy.retrofit.APIClient
import com.cscodetech.freshfastfooddeliveryboy.retrofit.ApiErrorMapper
import com.cscodetech.freshfastfooddeliveryboy.utils.SessionManager
import com.google.gson.Gson
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.SocketTimeoutException

data class OrderTimelineStep(
    val code: String,
    val label: String,
    val done: Boolean,
    val at: String
)

interface RiderOrderRepository {
    suspend fun getOrderTimeline(riderId: String, orderId: String): AppResult<List<OrderTimelineStep>>
    suspend fun getOrderIssues(riderId: String, lang: String): AppResult<List<String>>
    suspend fun updateOrderStatus(riderId: String, orderId: String, status: String): AppResult<RestResponse>
    suspend fun cancelOrderWithIssue(riderId: String, orderId: String, comment: String): AppResult<RestResponse>
}

class RemoteRiderOrderRepository(
    private val gson: Gson = Gson()
) : RiderOrderRepository {

    private fun nestService(): NestJsRiderMobileService =
        NestJsRiderMobileService.create(APIClient.baseUrl) {
            MyApplication.mContext?.let { SessionManager(it).getStringData(SessionManager.KEY_TOKEN) }
        }

    override suspend fun getOrderTimeline(
        riderId: String,
        orderId: String
    ): AppResult<List<OrderTimelineStep>> = withContext(Dispatchers.IO) {
        if (ApiEnvironment.current() == ApiEnvironment.INTEGRATED_LAB) {
            return@withContext executeJson(
                call = { nestService().orderTimeline(orderId).execute() },
                parse = { raw -> parseTimeline(raw) }
            )
        }
        executeJson(
            call = {
                val body = JsonObject().apply {
                    addProperty("rid", riderId)
                    addProperty("oid", orderId)
                }
                APIClient.getInterface().getOrderTimeline(body).execute()
            },
            parse = { raw -> parseTimeline(raw) }
        )
    }

    private fun parseTimeline(raw: JsonObject): List<OrderTimelineStep> {
        val arr = when {
            raw.has("steps") && raw.get("steps").isJsonArray -> raw.getAsJsonArray("steps")
            raw.has("timeline") && raw.get("timeline").isJsonArray -> raw.getAsJsonArray("timeline")
            else -> null
        }
        val out = mutableListOf<OrderTimelineStep>()
        arr?.forEach { elem ->
            if (elem.isJsonObject) {
                val obj = elem.asJsonObject
                val code = obj.get("code")?.takeIf { !it.isJsonNull }?.asString.orEmpty()
                val label = obj.get("label")?.takeIf { !it.isJsonNull }?.asString.orEmpty()
                val done = obj.get("done")?.takeIf { !it.isJsonNull }?.asBoolean ?: false
                val at = obj.get("at")?.takeIf { !it.isJsonNull }?.asString.orEmpty()
                if (label.isNotBlank()) {
                    out.add(OrderTimelineStep(code, label, done, at))
                }
            }
        }
        return out
    }

    override suspend fun getOrderIssues(riderId: String, lang: String): AppResult<List<String>> =
        withContext(Dispatchers.IO) {
            if (ApiEnvironment.current() == ApiEnvironment.INTEGRATED_LAB) {
                return@withContext try {
                    val resp = nestService().orderIssues().execute()
                    if (!resp.isSuccessful || resp.body() == null) {
                        AppResult.Error("El servidor respondió ${resp.code()}.", ErrorKind.SERVER, resp.code())
                    } else {
                        val el = resp.body()!!
                        val arr = when {
                            el.isJsonArray -> el.asJsonArray
                            el.isJsonObject && el.asJsonObject.has("items") -> el.asJsonObject.getAsJsonArray("items")
                            el.isJsonObject && el.asJsonObject.has("order_issues") -> el.asJsonObject.getAsJsonArray("order_issues")
                            else -> null
                        }
                        val labels = mutableListOf<String>()
                        arr?.forEach { item ->
                            if (item.isJsonObject) {
                                val obj = item.asJsonObject
                                val title = obj.get("title")?.takeIf { !it.isJsonNull }?.asString
                                    ?: obj.get("label")?.takeIf { !it.isJsonNull }?.asString
                                    ?: obj.get("name")?.takeIf { !it.isJsonNull }?.asString
                                if (!title.isNullOrBlank()) labels.add(title.trim())
                            }
                        }
                        AppResult.Success(labels)
                    }
                } catch (t: Throwable) {
                    AppResult.Error(ApiErrorMapper.mapFailure(t), ErrorKind.NETWORK)
                }
            }
            executeJson(
                call = {
                    val body = JsonObject().apply {
                        addProperty("rid", riderId)
                        addProperty("lang", lang)
                    }
                    APIClient.getInterface().getOrderIssues(body).execute()
                },
                parse = { raw ->
                    val arr = when {
                        raw.has("order_issues") && raw.get("order_issues").isJsonArray -> raw.getAsJsonArray("order_issues")
                        raw.has("data") && raw.get("data").isJsonArray -> raw.getAsJsonArray("data")
                        else -> null
                    }
                    val labels = mutableListOf<String>()
                    arr?.forEach { el ->
                        if (el.isJsonObject) {
                            val reason = gson.fromJson(el, OrderIssueReason::class.java)
                            val title = reason?.title?.trim().orEmpty()
                            if (title.isNotEmpty()) labels.add(title)
                        }
                    }
                    labels
                }
            )
        }

    override suspend fun updateOrderStatus(
        riderId: String,
        orderId: String,
        status: String
    ): AppResult<RestResponse> = withContext(Dispatchers.IO) {
        if (ApiEnvironment.current() == ApiEnvironment.INTEGRATED_LAB) {
            val action = when (status.lowercase()) {
                "accept", "accepted", "processing" -> "accept"
                "reject", "rejected" -> "reject"
                else -> status.lowercase()
            }
            return@withContext executeJson(
                call = {
                    nestService().respondOrder(
                        orderId,
                        JsonObject().apply {
                            addProperty("decision", action)
                            addProperty("action", action)
                            addProperty("status", status)
                        }
                    ).execute()
                },
                parse = { raw -> toRestResponse(raw) }
            )
        }
        executeJson(
            call = {
                val body = JsonObject().apply {
                    addProperty("rid", riderId)
                    addProperty("oid", orderId)
                    addProperty("status", status)
                }
                APIClient.getInterface().getOstatus(body).execute()
            },
            parse = { raw -> gson.fromJson(raw, RestResponse::class.java) }
        )
    }

    override suspend fun cancelOrderWithIssue(
        riderId: String,
        orderId: String,
        comment: String
    ): AppResult<RestResponse> = withContext(Dispatchers.IO) {
        if (ApiEnvironment.current() == ApiEnvironment.INTEGRATED_LAB) {
            return@withContext executeJson(
                call = {
                    nestService().cancelOrder(
                        orderId,
                        JsonObject().apply {
                            addProperty("reason", comment)
                            addProperty("comment", comment)
                        }
                    ).execute()
                },
                parse = { raw -> toRestResponse(raw) }
            )
        }
        executeJson(
            call = {
                val body = JsonObject().apply {
                    addProperty("rid", riderId)
                    addProperty("oid", orderId)
                    addProperty("status", "cancel")
                    addProperty("comment", comment)
                }
                APIClient.getInterface().getOstatus(body).execute()
            },
            parse = { raw -> gson.fromJson(raw, RestResponse::class.java) }
        )
    }

    private fun toRestResponse(raw: JsonObject): RestResponse {
        val mapped = JsonObject().apply {
            val ok = raw.get("result")?.takeIf { !it.isJsonNull }?.asString
                ?: if (raw.has("statusCode") && raw.get("statusCode").asInt >= 400) "false" else "true"
            val code = raw.get("ResponseCode")?.takeIf { !it.isJsonNull }?.asString
                ?: raw.get("statusCode")?.takeIf { !it.isJsonNull }?.asString ?: "200"
            val msg = raw.get("ResponseMsg")?.takeIf { !it.isJsonNull }?.asString
                ?: raw.get("message")?.takeIf { !it.isJsonNull }?.asString
                ?: "Operación realizada correctamente."
            addProperty("Result", ok)
            addProperty("ResponseCode", code)
            addProperty("ResponseMsg", msg)
        }
        return gson.fromJson(mapped, RestResponse::class.java)
    }

    private inline fun <T> executeJson(
        call: () -> retrofit2.Response<JsonObject>,
        parse: (JsonObject) -> T?
    ): AppResult<T> {
        return try {
            val response = call()
            val rawJson = response.body() ?: response.errorBody()?.string()?.let { raw ->
                runCatching { JsonParser.parseString(raw).asJsonObject }.getOrNull()
            }
            if (rawJson == null) {
                return AppResult.Error(
                    message = "El servidor respondió ${response.code()} sin datos.",
                    kind = if (response.code() == 401) ErrorKind.UNAUTHORIZED else ErrorKind.SERVER,
                    httpCode = response.code()
                )
            }
            val parsed = parse(rawJson)
                ?: return AppResult.Error("Respuesta inválida del servidor.", ErrorKind.SERVER, response.code())
            AppResult.Success(parsed)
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
