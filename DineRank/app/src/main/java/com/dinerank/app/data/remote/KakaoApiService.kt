package com.dinerank.app.data.remote

import com.dinerank.app.data.remote.dto.KakaoSearchResponse
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Query

interface KakaoApiService {
    @GET("v2/local/search/keyword.json")
    suspend fun searchRestaurants(
        @Header("Authorization")              authorization: String,
        @Query("query")                       query: String,
        @Query("category_group_code")         categoryGroupCode: String = "FD6",
        @Query("size")                        size: Int = 15,
        @Query("sort")                        sort: String = "accuracy"
    ): KakaoSearchResponse
}
