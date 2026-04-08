package com.dinerank.app.data.remote

import com.dinerank.app.data.remote.dto.GooglePlacesResponse
import retrofit2.http.GET
import retrofit2.http.Query

interface GooglePlacesApiService {

    /** GPS 좌표 + 반경 기반 근처 검색 */
    @GET("maps/api/place/nearbysearch/json")
    suspend fun nearbySearch(
        @Query("location")  location: String,   // "lat,lng"
        @Query("radius")    radius: Int,
        @Query("type")      type: String,
        @Query("keyword")   keyword: String?,
        @Query("language")  language: String = "ko",
        @Query("key")       apiKey: String,
        @Query("pagetoken") pageToken: String? = null
    ): GooglePlacesResponse
}
