package com.cscodetech.freshfastfooddeliveryboy.feature.delivery

import com.cscodetech.freshfastfooddeliveryboy.MyApplication
import com.cscodetech.freshfastfooddeliveryboy.core.network.ApiEnvironment
import com.cscodetech.freshfastfooddeliveryboy.core.network.NestJsRiderMobileService
import com.cscodetech.freshfastfooddeliveryboy.core.result.AppResult
import com.cscodetech.freshfastfooddeliveryboy.core.result.ErrorKind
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

data class PaymentMethodOption(val key: String, val label: String)
data class CashDenomination(val id: String, val value: Long, val label: String)

interface RiderDeliveryRepository {
    suspend fun getPaymentMethods(): AppResult<List<PaymentMethodOption>>
    suspend fun getDenominations(riderId: String): AppResult<List<CashDenomination>>
    suspend fun completeOrder(
        riderId: String,
        orderId: String,
        signatureBase64: String,
        collectPayment: Boolean,
        collectedMethod: String?,
        collectedAmount: String?
    ): AppResult<RestResponse>
}

class RemoteRiderDeliveryRepository(
    private val gson: Gson = Gson()
) : RiderDeliveryRepository {

    private fun nestService(): NestJsRiderMobileService =
        NestJsRiderMobileService.create(APIClient.baseUrl) {
            MyApplication.mContext?.let { SessionManager(it).getStringData(SessionManager.KEY_TOKEN) }
        }

    override suspend fun getPaymentMethods(): AppResult<List<PaymentMethodOption>> =
        withContext(Dispatchers.IO) {
            executeJson(
                call = { APIClient.getInterface().getPaymentMethods(JsonObject()).execute() },
                parse = { raw ->
                    val arr = when {
                        raw.has("payment_methods") && raw.get("payment_methods").isJsonArray -> raw.getAsJsonArray("payment_methods")
                        raw.has("data") && raw.get("data").isJsonArray -> raw.getAsJsonArray("data")
                        else -> null
                    }
                    val out = mutableListOf<PaymentMethodOption>()
                    arr?.forEach { elem ->
                        if (elem.isJsonObject) {
                            val o = elem.asJsonObject
                            val title = o.get("title")?.takeIf { !it.isJsonNull }?.asString?.trim().orEmpty()
                            val key = o.get("name")?.takeIf { !it.isJsonNull }?.asString?.trim()
                                ?.ifBlank { title } ?: title
                            if (key.isNotBlank()) out.add(PaymentMethodOption(key, title.ifBlank { key }))
                        }
                    }
                    out
                }
            )
        }

    override suspend fun getDenominations(riderId: String): AppResult<List<CashDenomination>> =
        withContext(Dispatchers.IO) {
            executeJson(
                call = {
                    val body = JsonObject().apply { addProperty("rid", riderId) }
                    APIClient.getInterface().getDenominations(body).execute()
                },
                parse = { raw ->
                    val arr = when {
                        raw.has("denominations") && raw.get("denominations").isJsonArray -> raw.getAsJsonArray("denominations")
                        raw.has("data") && raw.get("data").isJsonArray -> raw.getAsJsonArray("data")
                        else -> null
                    }
                    val out = mutableListOf<CashDenomination>()
                    arr?.forEach { elem ->
                        if (elem.isJsonObject) {
                            val o = elem.asJsonObject
                            val id = o.get("id")?.takeIf { !it.isJsonNull }?.asString.orEmpty()
                            val value = o.get("value")?.takeIf { !it.isJsonNull }?.asLong ?: 0L
                            val label = o.get("label")?.takeIf { !it.isJsonNull }?.asString.orEmpty()
                            if (value > 0L) out.add(CashDenomination(id, value, label.ifBlank { "$$value" }))
                        }
                    }
                    out
                }
            )
        }

    override suspend fun completeOrder(
        riderId: String,
        orderId: String,
        signatureBase64: String,
        collectPayment: Boolean,
        collectedMethod: String?,
        collectedAmount: String?
    ): AppResult<RestResponse> = withContext(Dispatchers.IO) {
        if (ApiEnvironment.current() == ApiEnvironment.INTEGRATED_LAB) {
            return@withContext executeJson(
                call = {
                    val dataUri = if (signatureBase64.startsWith("data:image/")) {
                        signatureBase64
                    } else {
                        "data:image/png;base64,$signatureBase64"
                    }
                    val body = JsonObject().apply {
                        addProperty("signature", dataUri)
                        if (collectPayment) {
                            val methodId = collectedMethod?.trim()?.toIntOrNull()
                                ?: when (collectedMethod?.trim()?.lowercase()) {
                                    "efectivo", "cash", "cash on delivery" -> 1
                                    else -> 1
                                }
                            addProperty("payment_method_id", methodId)
                            val received = collectedAmount?.replace(",", ".")?.toDoubleOrNull() ?: 0.0
                            addProperty("received_amount", received)
                        }
                    }
                    nestService().completeOrder(orderId, body).execute()
                },
                parse = { raw ->
                    val mapped = JsonObject().apply {
                        val isError = raw.has("statusCode") && raw.get("statusCode").asInt >= 400
                        addProperty("Result", if (isError) "false" else "true")
                        addProperty("ResponseCode", if (isError) raw.get("statusCode").asString else "200")
                        addProperty(
                            "ResponseMsg",
                            raw.get("message")?.takeIf { !it.isJsonNull }?.asString
                                ?: "Pedido completado correctamente."
                        )
                    }
                    gson.fromJson(mapped, RestResponse::class.java)
                }
            )
        }
        executeJson(
            call = {
                val body = JsonObject().apply {
                    addProperty("rid", riderId)
                    addProperty("oid", orderId)
                    addProperty("status", "complete")
                    addProperty("sign", signatureBase64)
                    addProperty("payment_collected", 1)
                    if (collectPayment) {
                        if (!collectedMethod.isNullOrBlank()) {
                            addProperty("collected_p_method", collectedMethod.trim())
                        }
                        if (!collectedAmount.isNullOrBlank()) {
                            addProperty("collected_amount", collectedAmount.trim())
                        }
                    }
                }
                APIClient.getInterface().getOstatus(body).execute()
            },
            parse = { raw -> gson.fromJson(raw, RestResponse::class.java) }
        )
    }

    private inline fun <T> executeJson(
        call: () -> retrofit2.Response<JsonObject>,
        parse: (JsonObject) -> T?
    ): AppResult<T> {
        return try {
            val response = call()
            val raw = response.body() ?: response.errorBody()?.string()?.let {
                runCatching { JsonParser.parseString(it).asJsonObject }.getOrNull()
            }
            if (raw == null) {
                return AppResult.Error(
                    message = "El servidor respondió ${response.code()} sin datos.",
                    kind = if (response.code() == 401) ErrorKind.UNAUTHORIZED else ErrorKind.SERVER,
                    httpCode = response.code()
                )
            }
            val parsed = parse(raw)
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
