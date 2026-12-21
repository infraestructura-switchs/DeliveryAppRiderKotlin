package com.cscodetech.freshfastfooddeliveryboy.feature.home

import com.cscodetech.freshfastfooddeliveryboy.MyApplication
import com.cscodetech.freshfastfooddeliveryboy.core.network.ApiEnvironment
import com.cscodetech.freshfastfooddeliveryboy.core.network.NestJsRiderMobileService
import com.cscodetech.freshfastfooddeliveryboy.core.result.AppResult
import com.cscodetech.freshfastfooddeliveryboy.core.result.ErrorKind
import com.cscodetech.freshfastfooddeliveryboy.feature.integration.NestJsRiderMappers
import com.cscodetech.freshfastfooddeliveryboy.model.City
import com.cscodetech.freshfastfooddeliveryboy.model.CityD
import com.cscodetech.freshfastfooddeliveryboy.model.Neighborhood
import com.cscodetech.freshfastfooddeliveryboy.model.Noti
import com.cscodetech.freshfastfooddeliveryboy.model.NotiItem
import com.cscodetech.freshfastfooddeliveryboy.model.OrderData
import com.cscodetech.freshfastfooddeliveryboy.model.Ostatus
import com.cscodetech.freshfastfooddeliveryboy.model.PendingOrder
import com.cscodetech.freshfastfooddeliveryboy.model.RestResponse
import com.cscodetech.freshfastfooddeliveryboy.retrofit.APIClient
import com.cscodetech.freshfastfooddeliveryboy.retrofit.ApiErrorMapper
import com.cscodetech.freshfastfooddeliveryboy.retrofit.AppGson
import com.cscodetech.freshfastfooddeliveryboy.utils.CashJson
import com.cscodetech.freshfastfooddeliveryboy.utils.SessionManager
import com.google.gson.Gson
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.SocketTimeoutException

interface RiderHomeRepository {
    suspend fun getPendingOrders(riderId: String, limit: Int, offset: Int): AppResult<PendingOrder>
    suspend fun getDeliveredOrders(riderId: String, limit: Int, offset: Int): AppResult<PendingOrder>
    suspend fun getNotifications(riderId: String): AppResult<List<NotiItem>>
    suspend fun getOrderStats(riderId: String): AppResult<Ostatus>
    suspend fun updateAvailabilityStatus(riderId: String, status: String): AppResult<RestResponse>
    suspend fun getCities(): AppResult<List<CityD>>
    suspend fun getNeighborhoods(cityId: String): AppResult<List<Neighborhood>>
    suspend fun updateRiderLocation(
        riderId: String,
        neighborhoodId: Long,
        latitude: Double,
        longitude: Double
    ): AppResult<RestResponse>
}

class RemoteRiderHomeRepository(
    private val gson: Gson = AppGson.get()
) : RiderHomeRepository {

    private fun nestService(): NestJsRiderMobileService =
        NestJsRiderMobileService.create(APIClient.baseUrl) {
            MyApplication.mContext?.let { SessionManager(it).getStringData(SessionManager.KEY_TOKEN) }
        }

    override suspend fun getPendingOrders(
        riderId: String,
        limit: Int,
        offset: Int
    ): AppResult<PendingOrder> = withContext(Dispatchers.IO) {
        if (ApiEnvironment.current() == ApiEnvironment.INTEGRATED_LAB) {
            return@withContext fetchIntegratedOrders(completedOnly = false, limit = limit, offset = offset)
        }
        executeJson(
            call = {
                val body = JsonObject().apply {
                    addProperty("rid", riderId)
                    addProperty("limit", limit)
                    addProperty("offset", offset)
                }
                APIClient.getInterface().getOlist(body).execute()
            },
            parse = { raw -> gson.fromJson(raw, PendingOrder::class.java) }
        )
    }

    override suspend fun getDeliveredOrders(
        riderId: String,
        limit: Int,
        offset: Int
    ): AppResult<PendingOrder> = withContext(Dispatchers.IO) {
        if (ApiEnvironment.current() == ApiEnvironment.INTEGRATED_LAB) {
            return@withContext fetchIntegratedOrders(completedOnly = true, limit = limit, offset = offset)
        }
        executeJson(
            call = {
                val body = JsonObject().apply {
                    addProperty("rid", riderId)
                    addProperty("limit", limit)
                    addProperty("offset", offset)
                }
                APIClient.getInterface().getComplete(body).execute()
            },
            parse = { raw -> gson.fromJson(raw, PendingOrder::class.java) }
        )
    }

    override suspend fun getNotifications(riderId: String): AppResult<List<NotiItem>> =
        withContext(Dispatchers.IO) {
            if (ApiEnvironment.current() == ApiEnvironment.INTEGRATED_LAB) {
                return@withContext runCatching {
                    val resp = nestService().notifications().execute()
                    if (!resp.isSuccessful) {
                        return@runCatching AppResult.Error(
                            "Error ${resp.code()} al consultar notificaciones.",
                            if (resp.code() == 401) ErrorKind.UNAUTHORIZED else ErrorKind.SERVER,
                            resp.code()
                        )
                    }
                    val arr = resp.body()?.takeIf { it.isJsonArray }?.asJsonArray
                    val list = buildList {
                        if (arr != null) {
                            for (i in 0 until arr.size()) {
                                val obj = arr.get(i)?.takeIf { it.isJsonObject }?.asJsonObject ?: continue
                                add(NotiItem().apply {
                                    id = CashJson.asString(obj, "id")
                                    msg = CashJson.asString(obj, "msg").ifBlank { CashJson.asString(obj, "title") }
                                    date = CashJson.asString(obj, "date")
                                    imageUrl = CashJson.asString(obj, "image_url")
                                    iconUrl = CashJson.asString(obj, "icon_url")
                                })
                            }
                        }
                    }
                    AppResult.Success(list)
                }.getOrElse { AppResult.Error(ApiErrorMapper.mapFailure(it), ErrorKind.NETWORK) }
            }
            executeJson(
                call = {
                    val body = JsonObject().apply { addProperty("uid", riderId) }
                    APIClient.getInterface().getNoti(body).execute()
                },
                parse = { raw ->
                    val noti = gson.fromJson(raw, Noti::class.java)
                    if (noti != null && "true".equals(noti.result, ignoreCase = true)) {
                        noti.data.orEmpty()
                    } else {
                        emptyList()
                    }
                }
            )
        }

    override suspend fun getOrderStats(riderId: String): AppResult<Ostatus> =
        withContext(Dispatchers.IO) {
            if (ApiEnvironment.current() == ApiEnvironment.INTEGRATED_LAB) {
                return@withContext runCatching {
                    val resp = nestService().earnings().execute()
                    val body = resp.body()
                    val count = CashJson.asString(body, "orders_count").ifBlank { "0" }
                    val earned = CashJson.asString(body, "earned_total").ifBlank { "0" }
                    val data = OrderData().apply {
                        totalCompleteOrder = count
                        totalAcceptOrder = count
                        totalRejectOrder = "0"
                        totalSale = earned
                        riderStatus = "1"
                    }
                    val ostatus = Ostatus().apply {
                        result = "true"
                        responseCode = "200"
                        orderData = data
                    }
                    AppResult.Success(ostatus)
                }.getOrElse { AppResult.Error(ApiErrorMapper.mapFailure(it), ErrorKind.NETWORK) }
            }
            executeJson(
                call = {
                    val body = JsonObject().apply { addProperty("rid", riderId) }
                    APIClient.getInterface().orderStatus(body).execute()
                },
                parse = { raw -> gson.fromJson(raw, Ostatus::class.java) }
            )
        }

    override suspend fun updateAvailabilityStatus(
        riderId: String,
        status: String
    ): AppResult<RestResponse> = withContext(Dispatchers.IO) {
        executeJson(
            call = {
                val body = JsonObject().apply {
                    addProperty("uid", riderId)
                    addProperty("status", status)
                }
                APIClient.getInterface().getStatus(body).execute()
            },
            parse = { raw -> gson.fromJson(raw, RestResponse::class.java) }
        )
    }

    override suspend fun getCities(): AppResult<List<CityD>> = withContext(Dispatchers.IO) {
        executeJson(
            call = { APIClient.getInterface().getCities(JsonObject()).execute() },
            parse = { raw ->
                val city = gson.fromJson(raw, City::class.java)
                city?.data
                    ?.filter { !it.cityId.isNullOrBlank() && !it.cityName.isNullOrBlank() }
                    .orEmpty()
            }
        )
    }

    override suspend fun getNeighborhoods(cityId: String): AppResult<List<Neighborhood>> =
        withContext(Dispatchers.IO) {
            executeJson(
                call = {
                    val body = JsonObject().apply {
                        addProperty("search", "")
                        val numeric = cityId.trim().toIntOrNull()
                        if (numeric != null) {
                            addProperty("city_id", numeric)
                        } else {
                            addProperty("city_id", cityId.trim())
                        }
                    }
                    APIClient.getInterface().getNeighborhoods(body).execute()
                },
                parse = { raw ->
                    val arr = if (raw.has("data") && raw.get("data").isJsonArray) {
                        raw.getAsJsonArray("data")
                    } else null
                    val out = mutableListOf<Neighborhood>()
                    arr?.forEach { elem ->
                        val obj = elem.asJsonObject
                        val id = runCatching { obj.get("neighborhood_id").asLong }.getOrNull()
                        val desc = runCatching { obj.get("description").asString }.getOrNull()
                        if (id != null && !desc.isNullOrBlank()) {
                            out.add(Neighborhood(id, desc))
                        }
                    }
                    out
                }
            )
        }

    override suspend fun updateRiderLocation(
        riderId: String,
        neighborhoodId: Long,
        latitude: Double,
        longitude: Double
    ): AppResult<RestResponse> = withContext(Dispatchers.IO) {
        executeJson(
            call = {
                val body = JsonObject().apply {
                    addProperty("rider_id", riderId)
                    addProperty("neighborhood_id", neighborhoodId)
                    addProperty("latitude", latitude)
                    addProperty("longitude", longitude)
                }
                APIClient.getInterface().updateRiderLocation(body).execute()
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
                ?: return AppResult.Error(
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

    private fun fetchIntegratedOrders(
        completedOnly: Boolean,
        limit: Int,
        offset: Int
    ): AppResult<PendingOrder> = try {
        val resp = nestService().orders(limit = limit, offset = offset).execute()
        val raw = resp.body()
        if (!resp.isSuccessful || raw == null) {
            AppResult.Error(
                "Error ${resp.code()} al consultar pedidos.",
                if (resp.code() == 401) ErrorKind.UNAUTHORIZED else ErrorKind.SERVER,
                resp.code()
            )
        } else {
            val all = NestJsRiderMappers.mapOrdersPage(raw)
            val filtered = all.filter { item ->
                val st = item.status?.lowercase().orEmpty()
                val isDone = st.contains("complet") || st.contains("entreg") || st.contains("deliver")
                if (completedOnly) isDone else !isDone
            }
            val page = PendingOrder().apply {
                result = "true"
                responseCode = "200"
                orderData = filtered
            }
            AppResult.Success(page)
        }
    } catch (t: Throwable) {
        AppResult.Error(ApiErrorMapper.mapFailure(t), ErrorKind.NETWORK)
    }
}
