package com.cscodetech.freshfastfooddeliveryboy.feature.compliance

import com.cscodetech.freshfastfooddeliveryboy.core.result.AppResult
import com.cscodetech.freshfastfooddeliveryboy.core.result.ErrorKind
import com.cscodetech.freshfastfooddeliveryboy.model.RiderComplianceProfile
import com.cscodetech.freshfastfooddeliveryboy.retrofit.APIClient
import com.cscodetech.freshfastfooddeliveryboy.retrofit.ApiErrorMapper
import com.cscodetech.freshfastfooddeliveryboy.utils.CashJson
import com.google.gson.Gson
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.net.SocketTimeoutException

data class ComplianceDraftPayload(
    val hasLicense: Boolean,
    val licenseNumber: String,
    val licenseExpiry: String,
    val vehiclePlate: String,
    val vehicleBrand: String,
    val vehicleModel: String,
    val vehicleYear: String,
    val isOwnVehicle: Boolean,
    val hasMandatoryInsurance: Boolean,
    val insuranceExpiry: String
)

interface RiderComplianceRepository {
    suspend fun fetchStatus(riderId: String): AppResult<RiderComplianceProfile?>
    suspend fun saveDraft(riderId: String, draft: ComplianceDraftPayload): AppResult<RiderComplianceProfile?>
    suspend fun submit(riderId: String): AppResult<RiderComplianceProfile?>
    suspend fun uploadDocument(
        riderId: String,
        docType: String,
        jpegBytes: ByteArray
    ): AppResult<RiderComplianceProfile?>
}

class RemoteRiderComplianceRepository(
    private val gson: Gson = Gson()
) : RiderComplianceRepository {

    override suspend fun fetchStatus(riderId: String): AppResult<RiderComplianceProfile?> =
        execute {
            APIClient.getInterface().riderCompliance(JsonObject().apply {
                addProperty("rid", riderId)
                addProperty("action", "status")
            }).execute()
        }

    override suspend fun saveDraft(
        riderId: String,
        draft: ComplianceDraftPayload
    ): AppResult<RiderComplianceProfile?> =
        execute {
            APIClient.getInterface().riderCompliance(JsonObject().apply {
                addProperty("rid", riderId)
                addProperty("action", "save")
                addProperty("has_license", if (draft.hasLicense) "1" else "0")
                addProperty("license_number", draft.licenseNumber.trim())
                addProperty("license_expiry", draft.licenseExpiry.trim())
                addProperty("vehicle_plate", draft.vehiclePlate.trim())
                addProperty("vehicle_brand", draft.vehicleBrand.trim())
                addProperty("vehicle_model", draft.vehicleModel.trim())
                addProperty("vehicle_year", draft.vehicleYear.trim())
                addProperty("is_own_vehicle", if (draft.isOwnVehicle) "1" else "0")
                addProperty("has_mandatory_insurance", if (draft.hasMandatoryInsurance) "1" else "0")
                addProperty("insurance_expiry", draft.insuranceExpiry.trim())
            }).execute()
        }

    override suspend fun submit(riderId: String): AppResult<RiderComplianceProfile?> =
        execute {
            APIClient.getInterface().riderCompliance(JsonObject().apply {
                addProperty("rid", riderId)
                addProperty("action", "submit")
            }).execute()
        }

    override suspend fun uploadDocument(
        riderId: String,
        docType: String,
        jpegBytes: ByteArray
    ): AppResult<RiderComplianceProfile?> =
        execute {
            val filePart = MultipartBody.Part.createFormData(
                "file",
                "$docType.jpg",
                jpegBytes.toRequestBody("image/jpeg".toMediaType())
            )
            val riderBody = riderId.toRequestBody("text/plain".toMediaType())
            val actionBody = "upload".toRequestBody("text/plain".toMediaType())
            val docTypeBody = docType.toRequestBody("text/plain".toMediaType())
            APIClient.getInterface().riderComplianceUpload(
                riderBody, actionBody, docTypeBody, filePart
            ).execute()
        }

    private suspend fun execute(
        call: () -> retrofit2.Response<JsonObject>
    ): AppResult<RiderComplianceProfile?> = withContext(Dispatchers.IO) {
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
                    msg.ifBlank { "No se pudo consultar el cumplimiento vehicular." },
                    if (response.code() == 401) ErrorKind.UNAUTHORIZED else ErrorKind.SERVER,
                    response.code()
                )
            }
            val parsed = raw.get("compliance")
                ?.takeIf { it.isJsonObject }
                ?.asJsonObject
                ?.let { gson.fromJson(it, RiderComplianceProfile::class.java) }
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
