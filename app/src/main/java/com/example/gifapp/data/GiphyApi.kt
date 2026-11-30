package com.example.gifapp.data

import retrofit2.http.GET
import retrofit2.http.Query

/** Описание запросов к серверу. Retrofit сам превратит это в рабочий код. */
interface GiphyApi {

    /** Популярные гифки. offset — с какой по счёту начинать, limit — сколько вернуть. */
    @GET("v1/gifs/trending")
    suspend fun trending(
        @Query("api_key") apiKey: String,
        @Query("limit") limit: Int,
        @Query("offset") offset: Int,
        @Query("rating") rating: String = "g"
    ): GiphyResponse
}
