package com.example.starter.data

import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.http.GET

interface PlacesApi {
    @GET("places.json")
    suspend fun places(): List<Place>
}

fun placesApi(url: String): PlacesApi {
    // The server can add new fields without breaking older versions of the app.
    val json = Json { ignoreUnknownKeys = true }
    return Retrofit.Builder()
        .baseUrl(url)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(PlacesApi::class.java)
}
