package com.dinerank.app.data.remote.dto

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class GooglePlacesResponse(
    val results: List<GooglePlace>,
    val status: String,
    @Json(name = "next_page_token") val nextPageToken: String?
)

@JsonClass(generateAdapter = true)
data class GooglePlace(
    @Json(name = "place_id")           val placeId: String,
    val name: String,
    val rating: Double?,
    @Json(name = "user_ratings_total") val userRatingsTotal: Int?,
    val vicinity: String?,
    val types: List<String>,
    val photos: List<GooglePhoto>?,
    @Json(name = "opening_hours")      val openingHours: OpeningHours?,
    val geometry: GoogleGeometry?
)

@JsonClass(generateAdapter = true)
data class GoogleGeometry(
    val location: GoogleLatLng
)

@JsonClass(generateAdapter = true)
data class GoogleLatLng(
    val lat: Double,
    val lng: Double
)

@JsonClass(generateAdapter = true)
data class GooglePhoto(
    @Json(name = "photo_reference") val photoReference: String,
    val width: Int,
    val height: Int
)

@JsonClass(generateAdapter = true)
data class OpeningHours(
    @Json(name = "open_now") val openNow: Boolean?
)
