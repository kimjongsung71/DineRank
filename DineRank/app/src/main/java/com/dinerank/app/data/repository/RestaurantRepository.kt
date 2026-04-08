package com.dinerank.app.data.repository

import com.dinerank.app.data.model.RestaurantCategory
import com.dinerank.app.data.model.SearchResult

interface RestaurantRepository {

    /** 첫 번째 근처 검색 */
    suspend fun getNearbyRestaurants(
        lat: Double,
        lng: Double,
        radiusMeters: Int,
        category: RestaurantCategory
    ): Result<SearchResult>

    /** 다음 페이지 (pageToken 기반) */
    suspend fun getMoreNearbyRestaurants(
        lat: Double,
        lng: Double,
        radiusMeters: Int,
        category: RestaurantCategory,
        pageToken: String
    ): Result<SearchResult>
}
