package com.example.api

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

@Serializable
data class BibleApiResponse(
    val reference: String = "",
    val verses: List<ApiVerse> = emptyList(),
    val text: String = "",
    val translation_id: String = "",
    val translation_name: String = "",
    val error: String? = null
)

@Serializable
data class ApiVerse(
    val book_id: String,
    val book_name: String,
    val chapter: Int,
    val verse: Int,
    val text: String
)

interface BibleApiService {
    @GET("{reference}")
    suspend fun getPassage(
        @Path("reference") reference: String,
        @Query("translation") translation: String = "kjv"
    ): BibleApiResponse
}

object BibleApiRetrofitClient {
    private const val BASE_URL = "https://bible-api.com/"

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
        .readTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
        .build()

    val service: BibleApiService by lazy {
        val json = Json { ignoreUnknownKeys = true }
        val retrofit = Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
        retrofit.create(BibleApiService::class.java)
    }
}
