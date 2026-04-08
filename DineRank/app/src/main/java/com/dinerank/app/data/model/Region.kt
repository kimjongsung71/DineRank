package com.dinerank.app.data.model

data class GuGun(
    val name: String,       // 예: "강남구", "고양시 덕양구", "가평군"
    val dongs: List<String> // 법정동 목록 (전체 제외)
)

data class SiDo(
    val name: String,      // 예: "서울특별시"
    val shortName: String, // 예: "서울"
    val guGuns: List<GuGun>
)
