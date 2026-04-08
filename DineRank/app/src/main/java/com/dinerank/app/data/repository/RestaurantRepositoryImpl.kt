package com.dinerank.app.data.repository

import android.net.Uri
import com.dinerank.app.BuildConfig
import com.dinerank.app.data.model.Platform
import com.dinerank.app.data.model.Restaurant
import com.dinerank.app.data.model.RestaurantCategory
import com.dinerank.app.data.model.SearchResult
import com.dinerank.app.data.remote.GooglePlacesApiService
import com.dinerank.app.data.remote.dto.GooglePlace
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.delay
import kotlin.math.*
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RestaurantRepositoryImpl @Inject constructor(
    private val googleApi: GooglePlacesApiService
) : RestaurantRepository {

    override suspend fun getNearbyRestaurants(
        lat: Double,
        lng: Double,
        radiusMeters: Int,
        category: RestaurantCategory
    ): Result<SearchResult> = runCatching {
        fetchNearby(lat, lng, radiusMeters, category, pageToken = null)
    }

    override suspend fun getMoreNearbyRestaurants(
        lat: Double,
        lng: Double,
        radiusMeters: Int,
        category: RestaurantCategory,
        pageToken: String
    ): Result<SearchResult> = runCatching {
        // Google은 nextPageToken 사용 전 2초 대기 필요
        delay(2000)
        fetchNearby(lat, lng, radiusMeters, category, pageToken = pageToken)
    }

    private suspend fun fetchNearby(
        lat: Double,
        lng: Double,
        radiusMeters: Int,
        category: RestaurantCategory,
        pageToken: String?
    ): SearchResult {
        val response = googleApi.nearbySearch(
            location  = "$lat,$lng",
            radius    = radiusMeters,
            type      = category.placeType,
            keyword   = category.keyword,
            apiKey    = BuildConfig.GOOGLE_API_KEY,
            pageToken = pageToken
        )
        val restaurants = response.results
            .sortedByDescending { it.rating ?: 0.0 }
            .map { it.toRestaurant(lat, lng) }

        return SearchResult(restaurants, response.nextPageToken)
    }

    private fun GooglePlace.toRestaurant(userLat: Double, userLng: Double): Restaurant {
        val categoryLabel = types
            .firstOrNull { it !in setOf("restaurant", "food", "establishment", "point_of_interest", "cafe") }
            ?.replace("_", " ")
            ?.split(" ")
            ?.joinToString(" ") { w -> w.replaceFirstChar { it.uppercase() } }
            ?: "음식점"

        val photoUrl = photos?.firstOrNull()?.let { photo ->
            "https://maps.googleapis.com/maps/api/place/photo" +
                "?maxwidth=400&photo_reference=${photo.photoReference}&key=${BuildConfig.GOOGLE_API_KEY}"
        }

        val distanceM = geometry?.location?.let { loc ->
            haversineMeters(userLat, userLng, loc.lat, loc.lng).toInt()
        }

        val searchQuery = Uri.encode("$name ${vicinity ?: ""} 맛집")
        return Restaurant(
            id             = placeId,
            name           = name,
            category       = categoryLabel,
            rating         = rating ?: 0.0,
            reviewCount    = userRatingsTotal ?: 0,
            address        = vicinity ?: "",
            thumbnailUrl   = photoUrl,
            detailUrl      = "https://www.google.com/search?q=$searchQuery&hl=ko",
            platform       = Platform.GOOGLE,
            distanceMeters = distanceM
        )
    }

    /** Haversine 공식으로 두 좌표 간 거리(미터) 계산 */
    private fun haversineMeters(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
        val R = 6371000.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLng = Math.toRadians(lng2 - lng1)
        val a = sin(dLat / 2).pow(2) +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLng / 2).pow(2)
        return R * 2 * atan2(sqrt(a), sqrt(1 - a))
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds
    @Singleton
    abstract fun bindRestaurantRepository(impl: RestaurantRepositoryImpl): RestaurantRepository
}
