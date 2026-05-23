package com.example.data.api

import com.example.data.model.HotSearchResponse
import retrofit2.http.GET
import retrofit2.http.Path

interface NewsNowApi {
    @GET("api/hotlist/{type}")
    suspend fun getHotSearchList(
        @Path("type") type: String
    ): HotSearchResponse
}
