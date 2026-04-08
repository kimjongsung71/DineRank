package com.dinerank.app.data.remote.dto

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class KakaoSearchResponse(
    val documents: List<KakaoDocument>,
    val meta: KakaoMeta
)

@JsonClass(generateAdapter = true)
data class KakaoDocument(
    val id: String,
    @Json(name = "place_name")          val placeName: String,
    @Json(name = "category_name")       val categoryName: String,
    @Json(name = "category_group_code") val categoryGroupCode: String,
    val address: String?,
    @Json(name = "road_address_name")   val roadAddressName: String?,
    val phone: String?,
    @Json(name = "place_url")           val placeUrl: String,
    val distance: String?,
    val x: String,
    val y: String
)

@JsonClass(generateAdapter = true)
data class KakaoMeta(
    @Json(name = "total_count")     val totalCount: Int,
    @Json(name = "pageable_count")  val pageableCount: Int,
    @Json(name = "is_end")          val isEnd: Boolean
)
