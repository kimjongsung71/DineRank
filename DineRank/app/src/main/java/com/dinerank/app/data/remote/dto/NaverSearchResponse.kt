package com.dinerank.app.data.remote.dto

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class NaverSearchResponse(
    val total: Int,
    val start: Int,
    val display: Int,
    val items: List<NaverItem>
)

@JsonClass(generateAdapter = true)
data class NaverItem(
    val title: String,
    val link: String,
    val category: String,
    val description: String,
    val telephone: String,
    val address: String,
    val roadAddress: String,
    val mapx: String,
    val mapy: String
)
