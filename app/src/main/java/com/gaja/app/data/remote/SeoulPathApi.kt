package com.gaja.app.data.remote

import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.ResponseBody
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query

/**
 * Seoul transit route API. Returns raw bodies so the same [PathParser] reads both
 * live responses and the JSON files in assets/mock.
 * Operation and parameter names to confirm against the .docx guide.
 */
interface SeoulPathApi {
    @GET("getLocationInfo")
    suspend fun locations(
        @Query("stSrch") query: String,
        @Query("serviceKey", encoded = true) key: String,
        @Query("resultType") type: String = "json",
    ): ResponseBody

    @GET("getPathInfoByBusNSub")
    suspend fun pathBusAndSubway(
        @Query("startX") startX: Double, @Query("startY") startY: Double,
        @Query("endX") endX: Double, @Query("endY") endY: Double,
        @Query("serviceKey", encoded = true) key: String,
        @Query("resultType") type: String = "json",
    ): ResponseBody

    @GET("getPathInfoBySubway")
    suspend fun pathSubway(
        @Query("startX") startX: Double, @Query("startY") startY: Double,
        @Query("endX") endX: Double, @Query("endY") endY: Double,
        @Query("serviceKey", encoded = true) key: String,
        @Query("resultType") type: String = "json",
    ): ResponseBody

    @GET("getPathInfoByBus")
    suspend fun pathBus(
        @Query("startX") startX: Double, @Query("startY") startY: Double,
        @Query("endX") endX: Double, @Query("endY") endY: Double,
        @Query("serviceKey", encoded = true) key: String,
        @Query("resultType") type: String = "json",
    ): ResponseBody

    companion object {
        // HTTP only: allowed by res/xml/network_security_config.xml for this host.
        private const val BASE_URL = "http://ws.bus.go.kr/api/rest/pathinfo/"

        fun create(json: Json, debug: Boolean): SeoulPathApi {
            val client = OkHttpClient.Builder()
                .apply {
                    if (debug) addInterceptor(HttpLoggingInterceptor().apply {
                        level = HttpLoggingInterceptor.Level.BASIC
                        redactQueryParams("serviceKey")
                    })
                }
                .build()
            return Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(client)
                .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
                .build()
                .create(SeoulPathApi::class.java)
        }
    }
}
