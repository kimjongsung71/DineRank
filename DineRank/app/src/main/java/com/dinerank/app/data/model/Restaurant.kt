package com.dinerank.app.data.model

data class Restaurant(
    val id: String,
    val name: String,
    val category: String,
    val rating: Double,
    val reviewCount: Int,
    val address: String,
    val thumbnailUrl: String?,
    val detailUrl: String,
    val platform: Platform,
    val distanceMeters: Int? = null
)
