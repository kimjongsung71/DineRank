package com.dinerank.app.data.remote

import com.dinerank.app.data.remote.dto.NaverSearchResponse
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Query

interface NaverApiService {
    @GET("v1/search/local.json")
    suspend fun searchRestaurants(
        @Header("X-Naver-Client-Id")     clientId: String,
        @Header("X-Naver-Client-Secret") clientSecret: String,
        @Query("query")   query: String,
        @Query("display") display: Int = 20,
        @Query("start")   start: Int = 1,
        @Query("sort")    sort: String = "comment"
    ): NaverSearchResponse
}
