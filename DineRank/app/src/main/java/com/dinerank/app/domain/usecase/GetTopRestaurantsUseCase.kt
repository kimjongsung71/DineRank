package com.dinerank.app.domain.usecase

import com.dinerank.app.data.model.RestaurantCategory
import com.dinerank.app.data.model.SearchResult
import com.dinerank.app.data.repository.RestaurantRepository
import javax.inject.Inject

class GetTopRestaurantsUseCase @Inject constructor(
    private val repository: RestaurantRepository
) {
    suspend operator fun invoke(
        lat: Double,
        lng: Double,
        radiusMeters: Int,
        category: RestaurantCategory
    ): Result<SearchResult> = repository.getNearbyRestaurants(lat, lng, radiusMeters, category)

    suspend fun loadMore(
        lat: Double,
        lng: Double,
        radiusMeters: Int,
        category: RestaurantCategory,
        pageToken: String
    ): Result<SearchResult> = repository.getMoreNearbyRestaurants(lat, lng, radiusMeters, category, pageToken)
}
