package com.cscodetech.freshfastfooddeliveryboy.feature.profile

import com.cscodetech.freshfastfooddeliveryboy.core.result.AppResult
import com.cscodetech.freshfastfooddeliveryboy.core.result.ErrorKind
import com.cscodetech.freshfastfooddeliveryboy.model.Area
import com.cscodetech.freshfastfooddeliveryboy.model.AreaD
import com.cscodetech.freshfastfooddeliveryboy.model.City
import com.cscodetech.freshfastfooddeliveryboy.model.CityD
import com.cscodetech.freshfastfooddeliveryboy.model.IdentificationDocument
import com.cscodetech.freshfastfooddeliveryboy.model.LoginUser
import com.cscodetech.freshfastfooddeliveryboy.retrofit.APIClient
import com.cscodetech.freshfastfooddeliveryboy.retrofit.ApiErrorMapper
import com.google.gson.Gson
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.SocketTimeoutException

data class RiderProfileUpdateRequest(
    val uid: String,
    val name: String,
    val email: String,
    val mobile: String,
    val cityId: String,
    val aid: String,
    val address: String,
    val identificationDocumentId: String,
    val identificationNumber: String,
    val imei: String
)

interface RiderProfileRepository {
    suspend fun fetchCities(): AppResult<List<CityD>>
    suspend fun fetchAreas(cityId: String): AppResult<List<AreaD>>
    suspend fun fetchIdentificationDocuments(): AppResult<List<IdentificationDocument>>
    suspend fun updateProfile(request: RiderProfileUpdateRequest): AppResult<LoginUser>
}

class RemoteRiderProfileRepository(
    private val gson: Gson = Gson()
) : RiderProfileRepository {

    override suspend fun fetchCities(): AppResult<List<CityD>> = execute(
        call = { APIClient.getInterface().getCities(JsonObject()).execute() },
        mapper = { raw ->
            val city = gson.fromJson(raw, City::class.java)
            city?.data.orEmpty().filter {
                it != null && !it.cityId.isNullOrBlank() && !it.cityName.isNullOrBlank()
            }
        }
    )

    override suspend fun fetchAreas(cityId: String): AppResult<List<AreaD>> = execute(
        call = {
            val body = JsonObject().apply {
                cityId.trim().toIntOrNull()?.let { addProperty("city_id", it) }
            }
            APIClient.getInterface().getArea(body).execute()
        },
        mapper = { raw ->
            val area = gson.fromJson(raw, Area::class.java)
            area?.data.orEmpty().filter {
                it != null && !it.name.isNullOrBlank() && isAreaActive(it.status)
            }
        }
    )

    override suspend fun fetchIdentificationDocuments(): AppResult<List<IdentificationDocument>> = execute(
        call = { APIClient.getInterface().getIdentificationDocuments(JsonObject()).execute() },
        mapper = { raw ->
            val arr = raw.get("identification_documents")?.takeIf { it.isJsonArray }?.asJsonArray
            if (arr == null) {
                emptyList()
            } else {
                val type = object : TypeToken<List<IdentificationDocument>>() {}.type
                gson.fromJson<List<IdentificationDocument>>(arr, type).orEmpty()
            }
        }
    )

    override suspend fun updateProfile(request: RiderProfileUpdateRequest): AppResult<LoginUser> = execute(
        call = {
            val body = JsonObject().apply {
                addProperty("uid", request.uid)
                addProperty("name", request.name.trim())
                addProperty("email", request.email.trim())
                addProperty("mobile", request.mobile.trim())
                addProperty("city_id", request.cityId.trim())
                addProperty("aid", request.aid.trim())
                addProperty("address", request.address.trim())
                addProperty("identification_document_id", request.identificationDocumentId.trim())
                addProperty("identification_number", request.identificationNumber.trim())
                addProperty("imei", request.imei)
            }
            APIClient.getInterface().updateProfile(body).execute()
        },
        mapper = { raw ->
            gson.fromJson(raw, LoginUser::class.java)
        }
    )

    private suspend fun <T> execute(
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

    companion object {
        fun isAreaActive(status: String?): Boolean {
            if (status.isNullOrBlank()) return true
            val v = status.trim()
            return !(v.equals("inactivo", ignoreCase = true)
                || v.equals("inactive", ignoreCase = true)
                || v == "0"
                || v.equals("false", ignoreCase = true))
        }
    }
}
