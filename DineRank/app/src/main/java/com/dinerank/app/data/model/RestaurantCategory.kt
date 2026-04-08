package com.dinerank.app.data.model

enum class RestaurantCategory(
    val displayName: String,
    val keyword: String?,
    val placeType: String
) {
    ALL("전체", null, "restaurant"),
    KOREAN("한식", "한식", "restaurant"),
    WESTERN("양식·레스토랑", "양식 레스토랑", "restaurant"),
    CAFE("카페", "카페", "cafe"),
    MEAT("고기", "고기구이", "restaurant")
}
