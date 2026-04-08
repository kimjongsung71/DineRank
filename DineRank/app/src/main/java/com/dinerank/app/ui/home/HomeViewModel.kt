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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.util.Calendar
import java.util.Locale
import javax.inject.Inject

/** 지역 모드(타지역 선택)일 때 사용하는 고정 반경 (2km) */
private const val REGION_FIXED_RADIUS = 2000

data class MainUiState(
    val locationName: String        = "위치 불러오는 중...",
    val lat: Double?                = null,
    val lng: Double?                = null,
    val distanceMeters: Int         = 500,
    val selectedCategory: RestaurantCategory = RestaurantCategory.ALL,
    val isLoading: Boolean          = false,
    val isLoadingMore: Boolean      = false,
    val restaurants: List<Restaurant> = emptyList(),
    val nextCursor: String?         = null,
    val error: String?              = null,
    val showRegionPicker: Boolean   = false,
    val selectedSiDo: String        = "",
    val selectedGuSi: String        = "",
    /** true = 현위치(GPS) 기반  /  false = 지역 직접 선택 */
    val isGpsMode: Boolean            = false,
    /** 랜덤 추천으로 선택된 식당 (null이면 다이얼로그 미표시) */
    val randomRestaurant: Restaurant? = null
) {
    val hasMore: Boolean get() = nextCursor != null
    /** 실제 검색에 사용하는 반경: GPS 모드는 사용자 선택값, 지역 모드는 고정 2km */
    val effectiveRadius: Int get() = if (isGpsMode) distanceMeters else REGION_FIXED_RADIUS
}

@HiltViewModel
class HomeViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val getTopRestaurants: GetTopRestaurantsUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    // ── 랜덤 추천 ────────────────────────────────────────────────
    fun pickRandom() {
        val list = _uiState.value.restaurants
        if (list.isEmpty()) return
        _uiState.update { it.copy(randomRestaurant = list.random()) }
    }

    fun dismissRandom() {
        _uiState.update { it.copy(randomRestaurant = null) }
    }

    // ── 지역 피커 ──────────────────────────────────────────────
    fun showRegionPicker() {
        _uiState.update { it.copy(showRegionPicker = true) }
    }

    fun hideRegionPicker() {
        _uiState.update { it.copy(showRegionPicker = false) }
    }

    fun onRegionApplied(siDo: String, guSi: String, dong: String) {
        val displayName = if (dong == "전체") guSi else "$guSi $dong"
        _uiState.update {
            it.copy(
                showRegionPicker = false,
                selectedSiDo     = siDo,
                selectedGuSi     = guSi,
                isGpsMode        = false   // 지역 직접 선택 → GPS 모드 해제
            )
        }
        viewModelScope.launch {
            try {
                val geocoder  = Geocoder(context, Locale.KOREAN)
                val query     = if (dong == "전체") "$siDo $guSi" else "$siDo $guSi $dong"
                @Suppress("DEPRECATION")
                val addresses = geocoder.getFromLocationName(query, 1)
                if (!addresses.isNullOrEmpty()) {
                    val addr = addresses[0]
                    _uiState.update {
                        it.copy(
                            lat          = addr.latitude,
                            lng          = addr.longitude,
                            locationName = displayName
                        )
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

    fun fetchCurrentLocation() {
        viewModelScope.launch {
            try {
                val fusedClient = LocationServices.getFusedLocationProviderClient(context)
                val cts = CancellationTokenSource()
                val location = fusedClient
                    .getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, cts.token)
                    .await()

                if (location != null) {
                    val name = resolveLocationName(location.latitude, location.longitude)
                    _uiState.update {
                        it.copy(
                            lat          = location.latitude,
                            lng          = location.longitude,
                            locationName = name,
                            isGpsMode    = true    // 현위치 조회 → GPS 모드 활성화
                        )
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

    fun onDistanceSelected(meters: Int) {
        _uiState.update { it.copy(distanceMeters = meters) }
        searchRestaurants()
    }

    fun onCategorySelected(category: RestaurantCategory) {
        _uiState.update { it.copy(selectedCategory = category) }
        searchRestaurants()
    }

    fun searchRestaurants() {
        val state = _uiState.value
        val lat = state.lat ?: return
        val lng = state.lng ?: return

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null, restaurants = emptyList(), nextCursor = null) }
            getTopRestaurants(lat, lng, state.effectiveRadius, state.selectedCategory)
                .onSuccess { result ->
                    _uiState.update {
                        it.copy(
                            isLoading   = false,
                            restaurants = result.restaurants,
                            nextCursor  = result.nextCursor
                        )
                    }
                    // 50개 미만이면 자동으로 추가 페이지 로드
                    autoLoadMore()
                }
                .onFailure { e ->
                    _uiState.update { it.copy(isLoading = false, error = e.message ?: "오류가 발생했습니다.") }
                }
        }
    }

    /** 누적 50개 미만인 동안 자동으로 추가 페이지 로드 */
    private fun autoLoadMore() {
        viewModelScope.launch {
            repeat(2) {  // 최대 2번 추가 호출 (최대 60개)
                val state = _uiState.value
                if (state.restaurants.size >= 50 || state.nextCursor == null) return@launch
                loadMore()
            }
        }
    }

    fun loadMore() {
        val state = _uiState.value
        val lat    = state.lat ?: return
        val lng    = state.lng ?: return
        val token  = state.nextCursor ?: return
        if (state.isLoadingMore) return

        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMore = true, error = null) }
            getTopRestaurants.loadMore(lat, lng, state.effectiveRadius, state.selectedCategory, token)
                .onSuccess { result ->
                    _uiState.update { s ->
                        s.copy(
                            isLoadingMore = false,
                            restaurants   = s.restaurants + result.restaurants,
                            nextCursor    = result.nextCursor
                        )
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
            // subLocality(동) → locality(시) → subAdminArea(구) 순 우선
            addr.subLocality ?: addr.locality ?: addr.subAdminArea ?: "현재 위치"
        } catch (e: Exception) {
            "현재 위치"
        }
    }
}
