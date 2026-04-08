# 저녁 식사 맛집 추천 안드로이드 앱

## 프로젝트 개요

사용자가 선택한 지역과 평점 플랫폼(네이버/구글/다음)을 기반으로 상위 5개 저녁 맛집을 추천하는 안드로이드 앱.

## 기술 스택

- **언어:** Kotlin
- **UI:** Jetpack Compose (선언형 UI)
- **아키텍처:** MVVM + Clean Architecture
- **네트워크:** Retrofit2, OkHttp
- **비동기:** Coroutines & Flow
- **이미지:** Coil
- **디자인:** Material Design 3 (Light, 오렌지/파스텔 톤)

## 주요 API

| 플랫폼 | API |
|--------|-----|
| 구글 | Google Places API |
| 네이버 | 네이버 지역 검색 API |
| 다음 | 카카오 로컬 API |

API 키는 설정 파일(`local.properties` 또는 `BuildConfig`)에서 주입받는다. 코드에 하드코딩하지 않는다.

## 구현 순서

코드 작성 시 반드시 아래 순서를 따른다:

1. **프로젝트 설정** — `build.gradle` 의존성, `Color.kt`/`Theme.kt` 테마
2. **정적 데이터** — 시/도 + 구/시 지역 데이터 클래스 및 하드코딩 리스트
3. **네트워크 레이어** — 공통 `Restaurant` 모델, Retrofit 인터페이스, Repository
4. **ViewModel** — `StateFlow`로 지역/플랫폼 선택 상태, 로딩/결과/에러 관리
5. **UI 화면** — HomeScreen, LoadingScreen, ResultScreen, WebViewScreen

## 화면 구성

- **HomeScreen:** 지역 드롭다운(시/도 → 구/시), 플랫폼 탭(`TabRow` 또는 `SegmentedButton`), 검색 버튼
- **LoadingScreen:** 심플 로딩 애니메이션
- **ResultScreen:** `LazyColumn` + `Card` (상호명, 카테고리, 평점, 썸네일)
- **WebViewScreen:** 내장 WebView 또는 `Intent.ACTION_VIEW`로 외부 브라우저

## 코드 규칙

- 지역 데이터는 서버 통신 없이 앱 내부 정적 리스트로 관리한다.
- API 결과는 평점 내림차순 정렬 후 상위 5개만 노출한다.
- 각 플랫폼 API 인터페이스는 공통 `Restaurant` 모델로 매핑한다.
- UI는 정보 중심으로 단순하게 유지하고, 불필요한 그래픽 요소를 배제한다.
