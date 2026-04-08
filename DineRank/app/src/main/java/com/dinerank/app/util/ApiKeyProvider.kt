package com.dinerank.app.util

import com.dinerank.app.BuildConfig

object ApiKeyProvider {
    val naverClientId:     String get() = BuildConfig.NAVER_CLIENT_ID
    val naverClientSecret: String get() = BuildConfig.NAVER_CLIENT_SECRET
    val googleApiKey:      String get() = BuildConfig.GOOGLE_API_KEY
    val kakaoRestApiKey:   String get() = BuildConfig.KAKAO_REST_API_KEY
}
