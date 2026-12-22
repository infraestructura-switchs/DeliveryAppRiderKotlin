package com.cscodetech.freshfastfooddeliveryboy.core.network

import com.google.gson.JsonElement
import com.google.gson.JsonObject
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Call
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

/**
 * Retrofit contract for CHASQUI NestJS Mobile API v1 (/api/mobile/v1/rider/...).
 * Activated strictly in INTEGRATED_LAB (e.g. http://127.0.0.1:6284/ or http://10.0.2.2:6284/).
 * MOCK_LAB (http://127.0.0.1:18080/) remains untouched on UserService.
 */
interface NestJsRiderMobileService {

    @POST("api/mobile/v1/rider/login")
    fun login(@Body body: JsonObject): Call<JsonObject>

    @GET("api/mobile/v1/rider/session")
    fun session(): Call<JsonObject>

    @POST("api/mobile/v1/rider/logout")
    fun logout(@Body body: JsonObject = JsonObject()): Call<JsonObject>

    @POST("api/mobile/v1/rider/password")
    fun changePassword(@Body body: JsonObject): Call<JsonObject>

    @POST("api/mobile/v1/rider/recovery/request")
    fun recoveryRequest(@Body body: JsonObject): Call<JsonObject>

    @POST("api/mobile/v1/rider/recovery/confirm")
    fun recoveryConfirm(@Body body: JsonObject): Call<JsonObject>

    @GET("api/mobile/v1/rider/profile")
    fun profile(): Call<JsonObject>

    @GET("api/mobile/v1/rider/orders")
    fun orders(
        @Query("limit") limit: Int = 20,
        @Query("offset") offset: Int = 0
    ): Call<JsonObject>

    @GET("api/mobile/v1/rider/orders/{id}")
    fun orderDetail(@Path("id") orderId: String): Call<JsonObject>

    @GET("api/mobile/v1/rider/orders/{id}/timeline")
    fun orderTimeline(@Path("id") orderId: String): Call<JsonObject>

    @POST("api/mobile/v1/rider/orders/{id}/respond")
    fun respondOrder(@Path("id") orderId: String, @Body body: JsonObject): Call<JsonObject>

    @POST("api/mobile/v1/rider/orders/{id}/complete")
    fun completeOrder(@Path("id") orderId: String, @Body body: JsonObject): Call<JsonObject>

    @POST("api/mobile/v1/rider/orders/{id}/cancel")
    fun cancelOrder(@Path("id") orderId: String, @Body body: JsonObject): Call<JsonObject>

    @GET("api/mobile/v1/rider/order-issues")
    fun orderIssues(): Call<JsonElement>

    @GET("api/mobile/v1/rider/notifications")
    fun notifications(): Call<JsonElement>

    @GET("api/mobile/v1/rider/cash")
    fun cashStatus(): Call<JsonObject>

    @POST("api/mobile/v1/rider/cash/open")
    fun cashOpen(@Body body: JsonObject): Call<JsonObject>

    @POST("api/mobile/v1/rider/cash/close")
    fun cashClose(@Body body: JsonObject): Call<JsonObject>

    @POST("api/mobile/v1/rider/cash/transactions/{id}/handover")
    fun cashHandover(@Path("id") txnId: String, @Body body: JsonObject): Call<JsonObject>

    @GET("api/mobile/v1/rider/earnings")
    fun earnings(): Call<JsonObject>

    @GET("api/mobile/v1/rider/cash/report")
    fun cashReport(@Query("from") from: String, @Query("to") to: String): Call<JsonObject>

    @GET("api/mobile/v1/rider/ledger")
    fun ledger(@Query("limit") limit: Int = 20, @Query("offset") offset: Int = 0): Call<JsonObject>

    @POST("api/mobile/v1/rider/recharges")
    fun createRecharge(@Body body: JsonObject): Call<JsonObject>

    companion object {
        fun create(baseUrl: String, tokenProvider: () -> String?): NestJsRiderMobileService =
            create(
                baseUrl = baseUrl,
                isDebug = com.cscodetech.freshfastfooddeliveryboy.BuildConfig.DEBUG,
                onUnauthorized = null,
                tokenProvider = tokenProvider
            )

        fun create(
            baseUrl: String,
            isDebug: Boolean,
            onUnauthorized: (() -> Unit)? = null,
            tokenProvider: () -> String?
        ): NestJsRiderMobileService {
            val normalized = if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/"
            val logging = HttpLoggingInterceptor().apply {
                redactHeader("Authorization")
                redactHeader("X-Session-Token")
                redactHeader("Cookie")
                redactHeader("Set-Cookie")
                level = if (isDebug) HttpLoggingInterceptor.Level.BASIC else HttpLoggingInterceptor.Level.NONE
            }
            val client = OkHttpClient.Builder()
                .connectTimeout(20, TimeUnit.SECONDS)
                .readTimeout(20, TimeUnit.SECONDS)
                .writeTimeout(20, TimeUnit.SECONDS)
                .addInterceptor { chain ->
                    val origReq = chain.request()
                    val builder: Request.Builder = origReq.newBuilder()
                        .header("Accept", "application/json")
                    val token = tokenProvider()?.trim().orEmpty()
                    val hasAuth = token.isNotEmpty()
                    if (hasAuth) {
                        builder.header("Authorization", "Bearer $token")
                    }
                    val resp = chain.proceed(builder.build())
                    val path = origReq.url.encodedPath.lowercase()
                    val isAuthRoute = path.endsWith("/login") || path.endsWith("/logout") || path.contains("/recovery/")
                    if (resp.code == 401 && hasAuth && !isAuthRoute) {
                        if (onUnauthorized != null) {
                            onUnauthorized.invoke()
                        } else {
                            AuthSessionCoordinator.handleHttpStatus(401, hasAuthHeader = true, isAuthEndpoint = false)
                        }
                    }
                    resp
                }
                .addInterceptor(logging)
                .build()

            return Retrofit.Builder()
                .baseUrl(normalized)
                .addConverterFactory(GsonConverterFactory.create())
                .client(client)
                .build()
                .create(NestJsRiderMobileService::class.java)
        }
    }
}
