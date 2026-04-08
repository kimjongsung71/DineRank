package com.dinerank.app.data.model

data class SearchResult(
    val restaurants: List<Restaurant>,
    val nextCursor: String?  // Naver: "21","41",... / Google: nextPageToken / null = 마지막
)
