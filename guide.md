# DineRank 앱 개발 가이드

> GPS 기반 주변 맛집 추천 안드로이드 앱을 처음부터 완성까지 재현할 수 있도록 작성된 종합 가이드.

---

## 목차

1. [앱 개요](#1-앱-개요)
2. [개발 환경 준비](#2-개발-환경-준비)
3. [API 키 발급](#3-api-키-발급)
4. [프로젝트 구조](#4-프로젝트-구조)
5. [Gradle 설정](#5-gradle-설정)
6. [AndroidManifest 설정](#6-androidmanifest-설정)
7. [데이터 모델](#7-데이터-모델)
8. [정적 지역 데이터 (RegionData)](#8-정적-지역-데이터-regiondata)
9. [네트워크 레이어](#9-네트워크-레이어)
10. [Repository 레이어](#10-repository-레이어)
11. [Domain UseCase](#11-domain-usecase)
12. [UI 테마](#12-ui-테마)
13. [Navigation](#13-navigation)
14. [HomeViewModel (메인 상태 관리)](#14-homeviewmodel-메인-상태-관리)
15. [HomeScreen (메인 화면)](#15-homescreen-메인-화면)
16. [지역 선택 다이얼로그](#16-지역-선택-다이얼로그)
17. [식당 그리드 카드](#17-식당-그리드-카드)
18. [WebViewScreen (상세보기)](#18-webviewscreen-상세보기)
19. [Application / MainActivity](#19-application--mainactivity)
20. [local.properties (API 키 입력)](#20-localproperties-api-키-입력)
21. [빌드 및 설치](#21-빌드-및-설치)
22. [주요 동작 흐름 정리](#22-주요-동작-흐름-정리)
23. [개발 이력 및 변경 사항](#23-개발-이력-및-변경-사항)

---

## 1. 앱 개요

**DineRank**는 사용자의 현재 위치(GPS) 또는 직접 선택한 지역을 기반으로 주변 맛집을 Google Places API로 조회하여 2열 그리드로 보여주는 안드로이드 앱이다.

### 주요 기능

| 기능 | 설명 |
|---|---|
| 현위치 자동 감지 | GPS → Geocoder로 위치명 표시 |
| 지역 직접 선택 | 시/도 → 시/구/군 → 동/읍/면 3단계 법정동 선택 |
| 거리 필터 | 100m / 300m / 500m / 1000m / 2000m (GPS 모드 전용) |
| 카테고리 필터 | 전체 / 한식 / 양식·레스토랑 / 카페 / 고기 |
| 2열 그리드 목록 | 썸네일·별점·거리 표시 카드 |
| 무한 스크롤 | 초기 50개 로드, 스크롤 끝 도달 시 추가 로드 |
| 상세보기 | 내장 WebView (구글 검색 결과 페이지) |

### 기술 스택

| 항목 | 선택 |
|---|---|
| 언어 | Kotlin |
| UI | Jetpack Compose + Material 3 |
| 아키텍처 | MVVM + Clean Architecture |
| DI | Hilt |
| 네트워크 | Retrofit2 + OkHttp + Moshi |
| 이미지 | Coil |
| 위치 | FusedLocationProviderClient |
| WebView | Accompanist WebView |
| 비동기 | Coroutines + StateFlow |

---

## 2. 개발 환경 준비

### 필수 설치 항목

```bash
# Homebrew 설치 (macOS)
/bin/bash -c "$(curl -fsSL https://raw.githubusercontent.com/Homebrew/install/HEAD/install.sh)"

# JDK 17 설치 (AGP 8.4.2와 호환)
brew install openjdk@17

# 환경 변수 설정 (.zshrc 또는 .bash_profile에 추가)
export JAVA_HOME=/usr/local/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home
export PATH="$JAVA_HOME/bin:$PATH"

# Android Command Line Tools 설치
brew install android-commandlinetools
export ANDROID_HOME=/usr/local/share/android-commandlinetools
export PATH="$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/platform-tools:$PATH"

# Android SDK 설치
sdkmanager "platforms;android-34" "build-tools;34.0.0" "platform-tools"
```

> **중요:** JDK 21 이상은 AGP 8.4.2와 호환되지 않는다. 반드시 JDK 17을 사용해야 한다.

### Gradle Wrapper 설정

프로젝트 루트에 아래 파일들을 생성한다.

**`gradle/wrapper/gradle-wrapper.properties`**
```properties
distributionBase=GRADLE_USER_HOME
distributionPath=wrapper/dists
distributionUrl=https\://services.gradle.org/distributions/gradle-8.7-bin.zip
zipStoreBase=GRADLE_USER_HOME
zipStorePath=wrapper/dists
```

**`gradlew`** (실행 권한 필요: `chmod +x gradlew`)
```bash
#!/bin/sh
exec gradle "$@"
```

또는 공식 Gradle Wrapper jar를 `gradle/wrapper/gradle-wrapper.jar`에 위치시킨다.

---

## 3. API 키 발급

### Google Places API

1. [Google Cloud Console](https://console.cloud.google.com) 접속
2. 새 프로젝트 생성
3. **API 및 서비스 > 라이브러리** 에서 **Places API** 활성화
4. **API 및 서비스 > 사용자 인증 정보** 에서 API 키 생성
5. (권장) 키 제한: Android 앱, 패키지명 `com.dinerank.app`

### 사용 API

- **Google Places Nearby Search** (`nearbysearch`)  
  URL: `https://maps.googleapis.com/maps/api/place/nearbysearch/json`  
  파라미터: `location`, `radius`, `type`, `keyword`, `language`, `key`, `pagetoken`

---

## 4. 프로젝트 구조

```
DineRank/
├── build.gradle.kts
├── settings.gradle.kts
├── gradle.properties
├── local.properties                   ← API 키 (gitignore 필수)
├── gradle/
│   ├── libs.versions.toml
│   └── wrapper/
│       ├── gradle-wrapper.jar
│       └── gradle-wrapper.properties
└── app/
    ├── build.gradle.kts
    ├── proguard-rules.pro
    └── src/main/
        ├── AndroidManifest.xml
        ├── res/values/
        │   ├── strings.xml
        │   ├── colors.xml
        │   └── themes.xml
        └── java/com/dinerank/app/
            ├── DineRankApplication.kt
            ├── MainActivity.kt
            ├── data/
            │   ├── model/
            │   │   ├── Platform.kt
            │   │   ├── Region.kt          ← SiDo, GuGun 데이터 클래스
            │   │   ├── Restaurant.kt
            │   │   ├── RestaurantCategory.kt
            │   │   └── SearchResult.kt
            │   ├── local/
            │   │   └── RegionData.kt      ← 전국 법정동 정적 데이터
            │   ├── remote/
            │   │   ├── GooglePlacesApiService.kt
            │   │   ├── NetworkModule.kt
            │   │   └── dto/
            │   │       └── GooglePlacesResponse.kt
            │   └── repository/
            │       ├── RestaurantRepository.kt
            │       └── RestaurantRepositoryImpl.kt
            ├── domain/usecase/
            │   └── GetTopRestaurantsUseCase.kt
            └── ui/
                ├── theme/
                │   ├── Color.kt
                │   ├── Theme.kt
                │   └── Type.kt
                ├── navigation/
                │   ├── AppNavGraph.kt
                │   └── Screen.kt
                ├── home/
                │   ├── HomeScreen.kt
                │   └── HomeViewModel.kt
                ├── detail/
                │   └── WebViewScreen.kt
                └── components/
                    ├── RegionPickerDialog.kt
                    └── RestaurantGridCard.kt
```

---

## 5. Gradle 설정

### `gradle/libs.versions.toml`

```toml
[versions]
agp                    = "8.4.2"
kotlin                 = "1.9.24"
compose-bom            = "2024.06.00"
activity-compose       = "1.9.0"
navigation-compose     = "2.7.7"
lifecycle              = "2.8.2"
retrofit               = "2.11.0"
okhttp                 = "4.12.0"
coil                   = "2.6.0"
coroutines             = "1.8.1"
hilt                   = "2.51.1"
hilt-nav-compose       = "1.2.0"
moshi                  = "1.15.1"
accompanist            = "0.34.0"
play-services-location = "21.2.0"

[libraries]
androidx-core-ktx           = { module = "androidx.core:core-ktx",                              version = "1.13.1" }
androidx-activity-compose   = { module = "androidx.activity:activity-compose",                   version.ref = "activity-compose" }
compose-bom                 = { module = "androidx.compose:compose-bom",                         version.ref = "compose-bom" }
compose-ui                  = { module = "androidx.compose.ui:ui" }
compose-ui-tooling-preview  = { module = "androidx.compose.ui:ui-tooling-preview" }
compose-ui-tooling          = { module = "androidx.compose.ui:ui-tooling" }
compose-material3           = { module = "androidx.compose.material3:material3" }
compose-material-icons-ext  = { module = "androidx.compose.material:material-icons-extended" }
navigation-compose          = { module = "androidx.navigation:navigation-compose",               version.ref = "navigation-compose" }
lifecycle-viewmodel-compose = { module = "androidx.lifecycle:lifecycle-viewmodel-compose",       version.ref = "lifecycle" }
lifecycle-runtime-ktx       = { module = "androidx.lifecycle:lifecycle-runtime-ktx",            version.ref = "lifecycle" }
retrofit-core               = { module = "com.squareup.retrofit2:retrofit",                      version.ref = "retrofit" }
retrofit-moshi              = { module = "com.squareup.retrofit2:converter-moshi",               version.ref = "retrofit" }
okhttp-core                 = { module = "com.squareup.okhttp3:okhttp",                          version.ref = "okhttp" }
okhttp-logging              = { module = "com.squareup.okhttp3:logging-interceptor",             version.ref = "okhttp" }
moshi-kotlin                = { module = "com.squareup.moshi:moshi-kotlin",                      version.ref = "moshi" }
moshi-codegen               = { module = "com.squareup.moshi:moshi-kotlin-codegen",             version.ref = "moshi" }
coil-compose                = { module = "io.coil-kt:coil-compose",                             version.ref = "coil" }
coroutines-android          = { module = "org.jetbrains.kotlinx:kotlinx-coroutines-android",    version.ref = "coroutines" }
hilt-android                = { module = "com.google.dagger:hilt-android",                       version.ref = "hilt" }
hilt-compiler               = { module = "com.google.dagger:hilt-android-compiler",             version.ref = "hilt" }
hilt-navigation-compose     = { module = "androidx.hilt:hilt-navigation-compose",               version.ref = "hilt-nav-compose" }
accompanist-webview         = { module = "com.google.accompanist:accompanist-webview",          version.ref = "accompanist" }
play-services-location      = { module = "com.google.android.gms:play-services-location",       version.ref = "play-services-location" }
coroutines-play-services    = { module = "org.jetbrains.kotlinx:kotlinx-coroutines-play-services", version.ref = "coroutines" }

[plugins]
android-application = { id = "com.android.application",        version.ref = "agp" }
kotlin-android      = { id = "org.jetbrains.kotlin.android",   version.ref = "kotlin" }
kotlin-kapt         = { id = "org.jetbrains.kotlin.kapt",      version.ref = "kotlin" }
hilt                = { id = "com.google.dagger.hilt.android", version.ref = "hilt" }
```

### `settings.gradle.kts`

```kotlin
pluginManagement {
    repositories {
        google(); mavenCentral(); gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories { google(); mavenCentral() }
}
rootProject.name = "DineRank"
include(":app")
```

### `build.gradle.kts` (루트)

```kotlin
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.android)      apply false
    alias(libs.plugins.kotlin.kapt)         apply false
    alias(libs.plugins.hilt)                apply false
}
```

### `app/build.gradle.kts`

```kotlin
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.kapt)
    alias(libs.plugins.hilt)
}

val localProps = Properties().apply {
    val f = rootProject.file("local.properties")
    if (f.exists()) load(f.inputStream())
}

android {
    namespace   = "com.dinerank.app"
    compileSdk  = 34

    defaultConfig {
        applicationId = "com.dinerank.app"
        minSdk        = 26
        targetSdk     = 34
        versionCode   = 1
        versionName   = "1.0"

        buildConfigField("String", "GOOGLE_API_KEY", "\"${localProps["GOOGLE_API_KEY"] ?: ""}\"")
    }

    buildFeatures { compose = true; buildConfig = true }
    composeOptions { kotlinCompilerExtensionVersion = "1.5.14" }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.compose.material3)
    implementation(libs.compose.material.icons.ext)
    implementation(libs.navigation.compose)
    implementation(libs.lifecycle.viewmodel.compose)
    implementation(libs.lifecycle.runtime.ktx)
    implementation(libs.retrofit.core)
    implementation(libs.retrofit.moshi)
    implementation(libs.okhttp.core)
    implementation(libs.okhttp.logging)
    implementation(libs.moshi.kotlin)
    kapt(libs.moshi.codegen)
    implementation(libs.coil.compose)
    implementation(libs.coroutines.android)
    implementation(libs.hilt.android)
    kapt(libs.hilt.compiler)
    implementation(libs.hilt.navigation.compose)
    implementation(libs.accompanist.webview)
    implementation(libs.play.services.location)
    implementation(libs.coroutines.play.services)
    debugImplementation(libs.compose.ui.tooling)
}
```

---

## 6. AndroidManifest 설정

```xml
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android">

    <uses-permission android:name="android.permission.INTERNET" />
    <uses-permission android:name="android.permission.ACCESS_FINE_LOCATION" />
    <uses-permission android:name="android.permission.ACCESS_COARSE_LOCATION" />

    <application
        android:name=".DineRankApplication"
        android:label="@string/app_name"
        android:theme="@style/Theme.DineRank"
        android:supportsRtl="true"
        android:usesCleartextTraffic="false">

        <activity
            android:name=".MainActivity"
            android:exported="true"
            android:windowSoftInputMode="adjustResize">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>
    </application>
</manifest>
```

---

## 7. 데이터 모델

### `data/model/Platform.kt`

```kotlin
package com.dinerank.app.data.model

enum class Platform(val displayName: String) {
    GOOGLE("구글")
}
```

### `data/model/Region.kt`

```kotlin
package com.dinerank.app.data.model

data class GuGun(
    val name: String,       // 예: "강남구", "고양시 덕양구"
    val dongs: List<String> // 법정동 목록
)

data class SiDo(
    val name: String,      // 예: "서울특별시"
    val shortName: String, // 예: "서울" (UI 표시용 약칭)
    val guGuns: List<GuGun>
)
```

### `data/model/Restaurant.kt`

```kotlin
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
    val distanceMeters: Int? = null  // 사용자와의 실제 거리(미터)
)
```

### `data/model/RestaurantCategory.kt`

```kotlin
package com.dinerank.app.data.model

enum class RestaurantCategory(
    val displayName: String,
    val keyword: String?,     // Google Places keyword 파라미터
    val placeType: String     // Google Places type 파라미터
) {
    ALL    ("전체",       null,       "restaurant"),
    KOREAN ("한식",       "한식",      "restaurant"),
    WESTERN("양식·레스토랑","양식 레스토랑","restaurant"),
    CAFE   ("카페",       "카페",      "cafe"),
    MEAT   ("고기",       "고기구이",   "restaurant")
}
```

### `data/model/SearchResult.kt`

```kotlin
package com.dinerank.app.data.model

data class SearchResult(
    val restaurants: List<Restaurant>,
    val nextCursor: String?  // Google nextPageToken / null = 마지막 페이지
)
```

---

## 8. 정적 지역 데이터 (RegionData)

전국 17개 시/도 × 구/군 × 법정동을 정적 데이터로 관리한다.  
파일 경로: `data/local/RegionData.kt`

구조 예시 (서울/경기 일부):

```kotlin
package com.dinerank.app.data.local

import com.dinerank.app.data.model.GuGun
import com.dinerank.app.data.model.SiDo

object RegionData {
    val regions: List<SiDo> = listOf(

        SiDo("서울특별시", "서울", listOf(
            GuGun("강남구", listOf("개포동","논현동","대치동","도곡동","삼성동",
                                   "세곡동","수서동","신사동","압구정동","역삼동",
                                   "일원동","자곡동","청담동")),
            GuGun("강동구", listOf("강일동","고덕동","길동","둔촌동","명일동",
                                   "상일동","성내동","암사동","천호동")),
            // ... 25개 구 전체
        )),

        SiDo("경기도", "경기", listOf(
            GuGun("고양시 덕양구", listOf("강매동","고양동","관산동","내곡동",
                                         "내유동","대자동","대장동","도내동",
                                         "동산동","벽제동","성사동","행신동")),
            GuGun("고양시 일산동구", listOf("마두동","백석동","설문동","식사동",
                                            "장항동","정발산동","중산동","풍동")),
            // ... 경기 전 지역
        )),

        // 부산, 인천, 대구, 대전, 광주, 울산, 세종,
        // 강원, 충북, 충남, 전북, 전남, 경북, 경남, 제주
    )
}
```

> 실제 파일에는 전국 17개 시/도의 구/군과 법정동이 모두 포함되어 있다.  
> 법정동 기준이므로 행정동과 이름이 다를 수 있다.

---

## 9. 네트워크 레이어

### `data/remote/GooglePlacesApiService.kt`

```kotlin
package com.dinerank.app.data.remote

import com.dinerank.app.data.remote.dto.GooglePlacesResponse
import retrofit2.http.GET
import retrofit2.http.Query

interface GooglePlacesApiService {

    @GET("maps/api/place/nearbysearch/json")
    suspend fun nearbySearch(
        @Query("location")  location: String,   // "위도,경도"
        @Query("radius")    radius: Int,         // 반경(미터)
        @Query("type")      type: String,        // "restaurant" 또는 "cafe"
        @Query("keyword")   keyword: String?,    // null이면 파라미터 생략됨
        @Query("language")  language: String = "ko",
        @Query("key")       apiKey: String,
        @Query("pagetoken") pageToken: String? = null
    ): GooglePlacesResponse
}
```

### `data/remote/dto/GooglePlacesResponse.kt`

```kotlin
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
    val geometry: GoogleGeometry?      // 좌표 (거리 계산용)
)

@JsonClass(generateAdapter = true)
data class GoogleGeometry(val location: GoogleLatLng)

@JsonClass(generateAdapter = true)
data class GoogleLatLng(val lat: Double, val lng: Double)

@JsonClass(generateAdapter = true)
data class GooglePhoto(
    @Json(name = "photo_reference") val photoReference: String,
    val width: Int,
    val height: Int
)

@JsonClass(generateAdapter = true)
data class OpeningHours(@Json(name = "open_now") val openNow: Boolean?)
```

### `data/remote/NetworkModule.kt`

```kotlin
package com.dinerank.app.data.remote

import com.dinerank.app.BuildConfig
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides @Singleton
    fun provideMoshi(): Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    @Provides @Singleton
    fun provideOkHttpClient(): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .addInterceptor(HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BODY
                    else HttpLoggingInterceptor.Level.NONE
        })
        .build()

    @Provides @Singleton
    fun provideGooglePlacesApiService(client: OkHttpClient, moshi: Moshi): GooglePlacesApiService =
        Retrofit.Builder()
            .baseUrl("https://maps.googleapis.com/")
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(GooglePlacesApiService::class.java)
}
```

---

## 10. Repository 레이어

### `data/repository/RestaurantRepository.kt`

```kotlin
package com.dinerank.app.data.repository

import com.dinerank.app.data.model.RestaurantCategory
import com.dinerank.app.data.model.SearchResult

interface RestaurantRepository {
    suspend fun getNearbyRestaurants(
        lat: Double, lng: Double,
        radiusMeters: Int,
        category: RestaurantCategory
    ): Result<SearchResult>

    suspend fun getMoreNearbyRestaurants(
        lat: Double, lng: Double,
        radiusMeters: Int,
        category: RestaurantCategory,
        pageToken: String
    ): Result<SearchResult>
}
```

### `data/repository/RestaurantRepositoryImpl.kt`

```kotlin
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
        lat: Double, lng: Double, radiusMeters: Int, category: RestaurantCategory
    ): Result<SearchResult> = runCatching {
        fetchNearby(lat, lng, radiusMeters, category, pageToken = null)
    }

    override suspend fun getMoreNearbyRestaurants(
        lat: Double, lng: Double, radiusMeters: Int,
        category: RestaurantCategory, pageToken: String
    ): Result<SearchResult> = runCatching {
        delay(2000)  // Google nextPageToken은 2초 대기 후 사용
        fetchNearby(lat, lng, radiusMeters, category, pageToken = pageToken)
    }

    private suspend fun fetchNearby(
        lat: Double, lng: Double, radiusMeters: Int,
        category: RestaurantCategory, pageToken: String?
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
            .firstOrNull { it !in setOf("restaurant","food","establishment","point_of_interest","cafe") }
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

    // Haversine 공식: 두 좌표 사이 거리(미터)
    private fun haversineMeters(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
        val R    = 6371000.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLng = Math.toRadians(lng2 - lng1)
        val a    = sin(dLat / 2).pow(2) +
                   cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLng / 2).pow(2)
        return R * 2 * atan2(sqrt(a), sqrt(1 - a))
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds @Singleton
    abstract fun bindRestaurantRepository(impl: RestaurantRepositoryImpl): RestaurantRepository
}
```

---

## 11. Domain UseCase

```kotlin
package com.dinerank.app.domain.usecase

import com.dinerank.app.data.model.RestaurantCategory
import com.dinerank.app.data.model.SearchResult
import com.dinerank.app.data.repository.RestaurantRepository
import javax.inject.Inject

class GetTopRestaurantsUseCase @Inject constructor(
    private val repository: RestaurantRepository
) {
    suspend operator fun invoke(
        lat: Double, lng: Double,
        radiusMeters: Int,
        category: RestaurantCategory
    ): Result<SearchResult> = repository.getNearbyRestaurants(lat, lng, radiusMeters, category)

    suspend fun loadMore(
        lat: Double, lng: Double,
        radiusMeters: Int,
        category: RestaurantCategory,
        pageToken: String
    ): Result<SearchResult> = repository.getMoreNearbyRestaurants(lat, lng, radiusMeters, category, pageToken)
}
```

---

## 12. UI 테마

### `ui/theme/Color.kt`

```kotlin
package com.dinerank.app.ui.theme

import androidx.compose.ui.graphics.Color

val OrangePrimary     = Color(0xFFFF6B35)  // 주 색상 (주황)
val PastelSecondary   = Color(0xFFFFD166)  // 보조 색상 (파스텔 노랑)
val BackgroundLight   = Color(0xFFFFF8F5)  // 배경 (따뜻한 흰색)
val OnPrimaryWhite    = Color(0xFFFFFFFF)  // 텍스트/아이콘 on 주황
val TextPrimary       = Color(0xFF1C1B1F)
val TextSecondary     = Color(0xFF6B6B6B)
```

### `ui/theme/Theme.kt`

```kotlin
package com.dinerank.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val LightColors = lightColorScheme(
    primary        = OrangePrimary,
    onPrimary      = OnPrimaryWhite,
    secondary      = PastelSecondary,
    background     = BackgroundLight,
    surface        = BackgroundLight
)

@Composable
fun DineRankTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = LightColors, content = content)
}
```

---

## 13. Navigation

### `ui/navigation/Screen.kt`

```kotlin
package com.dinerank.app.ui.navigation

import android.net.Uri

sealed class Screen(val route: String) {
    object Main : Screen("main")

    object WebView : Screen("webview/{url}") {
        fun createRoute(url: String) = "webview/${Uri.encode(url)}"
    }
}
```

### `ui/navigation/AppNavGraph.kt`

```kotlin
package com.dinerank.app.ui.navigation

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.dinerank.app.ui.detail.WebViewScreen
import com.dinerank.app.ui.home.HomeScreen

@Composable
fun AppNavGraph() {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = Screen.Main.route) {
        composable(Screen.Main.route) {
            HomeScreen(navController = navController)
        }
        composable(
            route     = Screen.WebView.route,
            arguments = listOf(navArgument("url") { type = NavType.StringType })
        ) { backStackEntry ->
            val url = Uri.decode(backStackEntry.arguments?.getString("url") ?: "")
            WebViewScreen(url = url, onBack = { navController.popBackStack() })
        }
    }
}
```

---

## 14. HomeViewModel (메인 상태 관리)

```kotlin
package com.dinerank.app.ui.home

import android.content.Context
import android.location.Geocoder
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dinerank.app.data.model.Restaurant
import com.dinerank.app.data.model.RestaurantCategory
import com.dinerank.app.domain.usecase.GetTopRestaurantsUseCase
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.util.Locale
import javax.inject.Inject

/** 타지역(지역 직접 선택) 모드에서 사용하는 고정 반경 */
private const val REGION_FIXED_RADIUS = 2000

data class MainUiState(
    val locationName: String          = "위치 불러오는 중...",
    val lat: Double?                  = null,
    val lng: Double?                  = null,
    val distanceMeters: Int           = 500,
    val selectedCategory: RestaurantCategory = RestaurantCategory.ALL,
    val isLoading: Boolean            = false,
    val isLoadingMore: Boolean        = false,
    val restaurants: List<Restaurant> = emptyList(),
    val nextCursor: String?           = null,
    val error: String?                = null,
    val showRegionPicker: Boolean     = false,
    val selectedSiDo: String          = "",
    val selectedGuSi: String          = "",
    /** true = 현위치(GPS) 기반  /  false = 지역 직접 선택 */
    val isGpsMode: Boolean            = false
) {
    val hasMore: Boolean     get() = nextCursor != null
    /** GPS 모드: 사용자 선택 반경 / 지역 모드: 고정 2km */
    val effectiveRadius: Int get() = if (isGpsMode) distanceMeters else REGION_FIXED_RADIUS
}

@HiltViewModel
class HomeViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val getTopRestaurants: GetTopRestaurantsUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    // ── 지역 피커 ──────────────────────────────────────────────
    fun showRegionPicker() { _uiState.update { it.copy(showRegionPicker = true) } }
    fun hideRegionPicker() { _uiState.update { it.copy(showRegionPicker = false) } }

    fun onRegionApplied(siDo: String, guSi: String, dong: String) {
        val displayName = if (dong == "전체") guSi else "$guSi $dong"
        _uiState.update {
            it.copy(showRegionPicker = false, selectedSiDo = siDo,
                    selectedGuSi = guSi, isGpsMode = false)
        }
        viewModelScope.launch {
            try {
                val geocoder = Geocoder(context, Locale.KOREAN)
                val query    = if (dong == "전체") "$siDo $guSi" else "$siDo $guSi $dong"
                @Suppress("DEPRECATION")
                val addresses = geocoder.getFromLocationName(query, 1)
                if (!addresses.isNullOrEmpty()) {
                    val addr = addresses[0]
                    _uiState.update {
                        it.copy(lat = addr.latitude, lng = addr.longitude,
                                locationName = displayName)
                    }
                    searchRestaurants()
                } else {
                    _uiState.update { it.copy(error = "지역을 찾을 수 없습니다.") }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(error = "지역 검색 오류") }
            }
        }
    }

    // ── GPS 위치 조회 ────────────────────────────────────────────
    fun fetchCurrentLocation() {
        viewModelScope.launch {
            try {
                val fusedClient = LocationServices.getFusedLocationProviderClient(context)
                val cts      = CancellationTokenSource()
                val location = fusedClient
                    .getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, cts.token)
                    .await()

                if (location != null) {
                    val name = resolveLocationName(location.latitude, location.longitude)
                    _uiState.update {
                        it.copy(lat = location.latitude, lng = location.longitude,
                                locationName = name, isGpsMode = true)
                    }
                    searchRestaurants()
                } else {
                    _uiState.update { it.copy(locationName = "위치를 찾을 수 없습니다") }
                }
            } catch (e: SecurityException) {
                _uiState.update { it.copy(locationName = "위치 권한이 필요합니다") }
            } catch (e: Exception) {
                _uiState.update { it.copy(locationName = "위치 오류") }
            }
        }
    }

    // ── 필터 변경 ────────────────────────────────────────────────
    fun onDistanceSelected(meters: Int) {
        _uiState.update { it.copy(distanceMeters = meters) }
        searchRestaurants()
    }

    fun onCategorySelected(category: RestaurantCategory) {
        _uiState.update { it.copy(selectedCategory = category) }
        searchRestaurants()
    }

    // ── 검색 ─────────────────────────────────────────────────────
    fun searchRestaurants() {
        val state = _uiState.value
        val lat   = state.lat ?: return
        val lng   = state.lng ?: return

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null,
                                      restaurants = emptyList(), nextCursor = null) }
            getTopRestaurants(lat, lng, state.effectiveRadius, state.selectedCategory)
                .onSuccess { result ->
                    _uiState.update { it.copy(isLoading = false,
                                               restaurants = result.restaurants,
                                               nextCursor  = result.nextCursor) }
                    autoLoadMore()
                }
                .onFailure { e ->
                    _uiState.update { it.copy(isLoading = false,
                                               error = e.message ?: "오류가 발생했습니다.") }
                }
        }
    }

    /** 누적 50개 미만인 동안 자동으로 추가 페이지 로드 (최대 2회 = 총 60개) */
    private fun autoLoadMore() {
        viewModelScope.launch {
            repeat(2) {
                val state = _uiState.value
                if (state.restaurants.size >= 50 || state.nextCursor == null) return@launch
                loadMore()
            }
        }
    }

    fun loadMore() {
        val state = _uiState.value
        val lat   = state.lat ?: return
        val lng   = state.lng ?: return
        val token = state.nextCursor ?: return
        if (state.isLoadingMore) return

        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMore = true, error = null) }
            getTopRestaurants.loadMore(lat, lng, state.effectiveRadius, state.selectedCategory, token)
                .onSuccess { result ->
                    _uiState.update { s ->
                        s.copy(isLoadingMore = false,
                               restaurants   = s.restaurants + result.restaurants,
                               nextCursor    = result.nextCursor)
                    }
                }
                .onFailure { e ->
                    _uiState.update { it.copy(isLoadingMore = false, error = e.message) }
                }
        }
    }

    @Suppress("DEPRECATION")
    private fun resolveLocationName(lat: Double, lng: Double): String {
        return try {
            val geocoder  = Geocoder(context, Locale.KOREAN)
            val addresses = geocoder.getFromLocation(lat, lng, 1)
            if (addresses.isNullOrEmpty()) return "현재 위치"
            val addr = addresses[0]
            addr.subLocality ?: addr.locality ?: addr.subAdminArea ?: "현재 위치"
        } catch (e: Exception) { "현재 위치" }
    }
}
```

---

## 15. HomeScreen (메인 화면)

핵심 구조만 기술한다. 전체 코드는 `ui/home/HomeScreen.kt` 참조.

```
HomeScreen
├── GPS 권한 요청 (LaunchedEffect)
├── 스크롤 끝 감지 → loadMore() 트리거
├── RegionPickerDialog (showRegionPicker == true일 때)
└── Scaffold
    ├── TopAppBar
    │   ├── 위치 버튼 (LocationOn 아이콘 + 위치명 + ▼)
    │   │   → 클릭 시 showRegionPicker = true
    │   └── 새로고침(↺) 버튼 → fetchCurrentLocation()
    └── Column
        ├── 필터 행 (horizontalScroll)
        │   ├── DistanceChip (GPS 모드일 때만 enabled=true)
        │   │   → 100m / 300m / 500m / 1000m / 2000m
        │   └── 카테고리 FilterChip × 5
        │       → 전체 / 한식 / 양식·레스토랑 / 카페 / 고기
        └── LazyVerticalGrid (2열)
            ├── RestaurantGridCard × N
            └── 로딩 인디케이터 (isLoadingMore)
```

### 거리 필터 동작 규칙

| 상태 | 거리 칩 | 실제 검색 반경 |
|---|---|---|
| GPS 모드 (↺ 버튼 후) | 활성 (주황, 클릭 가능) | 사용자 선택값 |
| 지역 선택 모드 | 비활성 (회색, 클릭 불가) | 고정 2000m |

---

## 16. 지역 선택 다이얼로그

`ui/components/RegionPickerDialog.kt`

3열 구조의 Dialog:
- **시/도 열**: `SiDo.shortName` 목록 (서울, 경기, 부산 ...)
- **시/구/군 열**: 선택된 시/도의 `GuGun.name` 목록 + "전체" 상단 고정
- **동/읍/면 열**: 선택된 구/군의 `GuGun.dongs` 목록 + "전체" 상단 고정

선택 완료 후 "적용하기" → `onApply(siDo, guSi, dong)` 콜백 호출  
→ HomeViewModel.onRegionApplied()에서 Geocoding 후 검색 실행

---

## 17. 식당 그리드 카드

`ui/components/RestaurantGridCard.kt`

```
RestaurantGridCard
├── 썸네일 이미지 (150dp 높이, Coil AsyncImage)
│   └── 이미지 없으면 Restaurant 아이콘 + 회색 배경
└── 정보 영역
    ├── 음식점명 (bold, 1줄)
    ├── 카테고리 + 거리 (Place 아이콘 포함)
    └── 별점 (주황 원형 배지 + Star 아이콘) + 리뷰 수
```

거리 표시: 1000m 미만은 `${m}m`, 이상은 `${km}km`

---

## 18. WebViewScreen (상세보기)

`ui/detail/WebViewScreen.kt`

- Accompanist WebView 사용
- JavaScript, DOM Storage 활성화
- 커스텀 User Agent (앱 리다이렉트 방지)
- `intent://` URL 처리: `S.browser_fallback_url` 파라미터 추출 후 로드
- BackHandler: WebView 내 뒤로가기 가능하면 navigateBack(), 아니면 앱 뒤로가기

---

## 19. Application / MainActivity

### `DineRankApplication.kt`

```kotlin
package com.dinerank.app

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class DineRankApplication : Application()
```

### `MainActivity.kt`

```kotlin
package com.dinerank.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.dinerank.app.ui.navigation.AppNavGraph
import com.dinerank.app.ui.theme.DineRankTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DineRankTheme {
                AppNavGraph()
            }
        }
    }
}
```

---

## 20. local.properties (API 키 입력)

프로젝트 루트의 `local.properties` 파일에 키를 입력한다. 이 파일은 **절대 git에 커밋하지 않는다.**

```properties
# Android SDK 경로 (자동 생성됨)
sdk.dir=/Users/사용자명/Library/Android/sdk

# Google Places API 키
GOOGLE_API_KEY=여기에_구글_API_키_입력
```

`.gitignore`에 반드시 추가:
```
local.properties
```

---

## 21. 빌드 및 설치

### 빌드 명령어

```bash
# 환경 변수 설정 (터미널 세션마다 필요, 또는 .zshrc에 영구 등록)
export JAVA_HOME=/usr/local/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home
export ANDROID_HOME=/usr/local/share/android-commandlinetools

# 프로젝트 디렉토리로 이동
cd /Users/fourmoon/ai/DineRank

# 디버그 APK 빌드
./gradlew assembleDebug

# 빌드 결과물 위치
# app/build/outputs/apk/debug/app-debug.apk
```

### 핸드폰에 설치하는 방법

**방법 A — ADB 직접 설치 (USB 연결)**
```bash
# 핸드폰에서 개발자 옵션 → USB 디버깅 활성화
adb devices          # 기기 연결 확인
adb install app/build/outputs/apk/debug/app-debug.apk
```

**방법 B — 파일 전송**
1. `app-debug.apk`를 카카오톡, 이메일, 구글 드라이브 등으로 핸드폰에 전송
2. 핸드폰 설정 → 보안 → **출처를 알 수 없는 앱 설치** 허용
3. 전송된 APK 파일 탭하여 설치

---

## 22. 주요 동작 흐름 정리

```
앱 시작
  └─ GPS 권한 있음? ──Yes──→ fetchCurrentLocation()
  │                              ├─ FusedLocationProvider로 좌표 획득
  │                              ├─ Geocoder로 동/구 이름 변환
  │                              ├─ isGpsMode = true
  │                              └─ searchRestaurants() 호출
  └─ No ──→ 권한 요청 다이얼로그

searchRestaurants()
  └─ Google Nearby Search API 호출
       location = "위도,경도"
       radius   = effectiveRadius (GPS: 사용자 선택 / 지역: 2000m)
       type     = category.placeType ("restaurant" or "cafe")
       keyword  = category.keyword (null이면 파라미터 생략)
  └─ 결과: rating 내림차순 정렬 → Restaurant 목록
  └─ autoLoadMore(): 50개 미만이면 자동으로 page2, page3 로드

지역 직접 선택 (TopBar 위치 버튼 클릭)
  └─ RegionPickerDialog 표시
       3열: 시/도 | 시/구/군 | 동/읍/면
  └─ 적용하기 클릭
       └─ Geocoder.getFromLocationName("$siDo $guSi $dong") → 좌표
       └─ isGpsMode = false (거리 필터 비활성화)
       └─ searchRestaurants() 호출 (고정 2000m 반경)

카드 클릭
  └─ WebView 화면으로 이동
       detailUrl = "https://www.google.com/search?q={음식점명+주소+맛집}&hl=ko"
```

---

## 23. 개발 이력 및 변경 사항

### 1단계: 초기 구현

- Kotlin + Jetpack Compose MVVM 기본 구조 구성
- 시/도 → 구/시 드롭다운 + 플랫폼 탭(네이버/구글/카카오)으로 홈 화면 구성
- 네이버 Local Search API + Google Places Text Search API + 카카오 Local API 연동
- 결과 5개씩 페이지네이션 (이전/다음 버튼)
- GPS 자동 위치 감지 (FusedLocationClient + Geocoder)

### 2단계: UI 전면 개편 (sample.jpg 기준)

- 홈+결과 화면을 단일 메인 화면으로 통합
- 네이버·카카오 제거, 구글 단독
- Google Nearby Search API로 전환 (좌표+반경 기반)
- 2열 그리드 레이아웃 (LazyVerticalGrid)
- 거리 필터 (100/300/500/1000/2000m)
- 카테고리 필터 (전체/한식/양식·레스토랑/카페/고기)
- 무한 스크롤 (50개 자동 누적)
- 카드에 실제 거리 표시 (Haversine 공식)

### 3단계: 지역 선택 개선 (지역.jpg 기준)

- 위치 표시를 클릭 가능한 버튼으로 변경
- 지역 선택 다이얼로그: 시/도 | 시/구/군 | 동/읍/면 3열 구조

### 4단계: 법정동 데이터 추가 (법정동.jpg 기준)

- 데이터 모델 변경: `SiDo(name, shortName, guGuns: List<GuGun>)`
- `GuGun(name, dongs: List<String>)` 추가
- 전국 17개 시/도 × 구/군 × 실제 법정동 데이터 포함
- 동/읍/면 선택 시 해당 동까지 포함한 정밀 Geocoding

### 5단계: GPS/지역 모드 분리

- `isGpsMode: Boolean` 상태 추가
- GPS 모드: 거리 필터 활성 (주황 칩, 선택 가능)
- 지역 모드: 거리 필터 비활성 (회색 칩, 클릭 불가), 고정 2km 반경 사용
- `effectiveRadius` 속성으로 모드에 따른 반경 자동 결정
- 새로고침(↺) 버튼 → GPS 모드로 복귀

---

## 자주 발생하는 문제 해결

| 문제 | 원인 | 해결 |
|---|---|---|
| 빌드 오류: `IllegalArgumentException: 25.0.2` | JDK 25 사용 | JDK 17 설치 후 JAVA_HOME 변경 |
| `gradlew: command not found` | Wrapper 미생성 | gradle-wrapper.properties 및 gradlew 스크립트 수동 생성 |
| Google API 결과 없음 | Places API 비활성 or 키 오류 | Cloud Console에서 Places API 활성화 확인 |
| 지역 선택 후 결과 없음 | Geocoding 실패 | 시/도+구/군 조합으로 재시도, 동 이름 확인 |
| intent:// URL 앱 전환 | WebView URL 처리 문제 | WebViewClient에서 intent:// 차단 및 fallback URL 추출 |
| nextPageToken 오류 | 2초 대기 미적용 | `delay(2000)` 반드시 pageToken 호출 전 실행 |
