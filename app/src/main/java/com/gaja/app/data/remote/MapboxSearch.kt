package com.gaja.app.data.remote

import com.gaja.app.domain.Geo
import com.gaja.app.domain.LatLng
import com.gaja.app.domain.Place
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query

/** Mapbox Search Box API, forward search: finds places from English text, which Seoul's API can't. */
interface MapboxSearchApi {
    @GET("search/searchbox/v1/forward")
    suspend fun forward(
        @Query("q") query: String,
        @Query("access_token") token: String,
        @Query("language") language: String = "en",
        @Query("country") country: String = "kr",
        @Query("proximity") proximity: String = "126.978,37.566",
        @Query("bbox") bbox: String = "126.76,37.40,127.20,37.72", // the area routes are planned in
        @Query("limit") limit: Int = 8,
    ): Response

    @Serializable data class Response(val features: List<Feature> = emptyList())
    @Serializable data class Feature(val geometry: Geometry, val properties: Properties)
    @Serializable data class Geometry(val coordinates: List<Double>)
    @Serializable data class Properties(
        val mapbox_id: String = "",
        val name: String = "",
        val full_address: String? = null,
        val place_formatted: String? = null,
    )
}

/** English place search. Each request is billed after Mapbox's free monthly allowance, so results are cached. */
class MapboxPlaceSearch(private val api: MapboxSearchApi, private val token: String) {
    private val cache = mutableMapOf<String, List<Place>>()

    suspend fun search(query: String): List<Place> {
        val q = query.trim()
        cache[q.lowercase()]?.let { return it }
        val places = api.forward(q, token).features.mapNotNull { f ->
            val (lng, lat) = f.geometry.coordinates.takeIf { it.size >= 2 } ?: return@mapNotNull null
            val at = LatLng(lat, lng)
            if (f.properties.name.isBlank() || !Geo.isInSeoul(at)) return@mapNotNull null
            val address = (f.properties.full_address ?: f.properties.place_formatted).orEmpty()
                .removeSuffix(", South Korea").removeSuffix(", Republic of Korea")
            Place("mapbox:${f.properties.mapbox_id}", f.properties.name, address, at)
        }
        cache[q.lowercase()] = places
        return places
    }

    companion object {
        fun create(json: Json, token: String, debug: Boolean): MapboxPlaceSearch {
            val client = OkHttpClient.Builder().apply {
                if (debug) addInterceptor(HttpLoggingInterceptor().apply {
                    level = HttpLoggingInterceptor.Level.BASIC
                    redactQueryParams("access_token")
                })
            }.build()
            val api = Retrofit.Builder().baseUrl("https://api.mapbox.com/").client(client)
                .addConverterFactory(json.asConverterFactory("application/json".toMediaType())).build()
                .create(MapboxSearchApi::class.java)
            return MapboxPlaceSearch(api, token)
        }
    }
}
