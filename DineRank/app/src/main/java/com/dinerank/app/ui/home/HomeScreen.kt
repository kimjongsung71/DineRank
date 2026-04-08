package com.dinerank.app.ui.home

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.dinerank.app.data.model.Restaurant
import com.dinerank.app.data.model.RestaurantCategory
import com.dinerank.app.ui.components.RegionPickerDialog
import com.dinerank.app.ui.components.RestaurantGridCard
import com.dinerank.app.ui.navigation.Screen
import com.dinerank.app.ui.theme.OrangePrimary
import com.dinerank.app.ui.theme.OnPrimaryWhite
import com.dinerank.app.ui.theme.TextSecondary
import kotlinx.coroutines.flow.distinctUntilChanged

private val DISTANCE_OPTIONS = listOf(100, 300, 500, 1000, 2000)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    navController: NavController,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val state   by viewModel.uiState.collectAsState()

    val locationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true
                   || permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) viewModel.fetchCurrentLocation()
    }

    LaunchedEffect(Unit) {
        // 이미 위치가 설정되어 있으면 재조회하지 않음 (타지역 선택 유지)
        if (viewModel.uiState.value.lat != null) return@LaunchedEffect

        val fine   = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)   == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (fine || coarse) viewModel.fetchCurrentLocation()
        else locationLauncher.launch(arrayOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ))
    }

    val gridState = rememberLazyGridState()

    // 끝 근처 감지 → 자동 추가 로드
    val shouldLoadMore by remember {
        derivedStateOf {
            val info = gridState.layoutInfo
            val total = info.totalItemsCount
            val last  = info.visibleItemsInfo.lastOrNull()?.index ?: 0
            total > 0 && last >= total - 4
        }
    }
    LaunchedEffect(shouldLoadMore) {
        snapshotFlow { shouldLoadMore }
            .distinctUntilChanged()
            .collect { atEnd ->
                if (atEnd && state.hasMore && !state.isLoadingMore && !state.isLoading) {
                    viewModel.loadMore()
                }
            }
    }

    // 랜덤 추천 다이얼로그
    state.randomRestaurant?.let { restaurant ->
        RandomPickDialog(
            restaurant = restaurant,
            onDismiss  = viewModel::dismissRandom,
            onReroll   = viewModel::pickRandom,
            onDetail   = { url ->
                viewModel.dismissRandom()
                navController.navigate(Screen.WebView.createRoute(url))
            }
        )
    }

    // 지역 선택 다이얼로그
    if (state.showRegionPicker) {
        RegionPickerDialog(
            initialSiDo = state.selectedSiDo,
            initialGuSi = state.selectedGuSi,
            onDismiss   = viewModel::hideRegionPicker,
            onApply     = { siDo, guSi, dong -> viewModel.onRegionApplied(siDo, guSi, dong) }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // 지역 선택 버튼
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier          = Modifier.clickable { viewModel.showRegionPicker() }
                        ) {
                            Text(
                                text       = state.locationName,
                                style      = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color      = OnPrimaryWhite
                            )
                            Icon(
                                imageVector        = Icons.Filled.ArrowDropDown,
                                contentDescription = null,
                                tint               = OnPrimaryWhite,
                                modifier           = Modifier.size(20.dp)
                            )
                        }

                        Spacer(Modifier.width(10.dp))

                        // GPS 원형 버튼 (gps.jpg 스타일)
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .background(Color.White, CircleShape)
                                .clickable { viewModel.fetchCurrentLocation() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector        = Icons.Filled.GpsFixed,
                                contentDescription = "현위치 조회",
                                tint               = OrangePrimary,
                                modifier           = Modifier.size(18.dp)
                            )
                        }
                    }
                },
                actions = {
                    // 오늘의 추천메뉴 버튼
                    androidx.compose.material3.TextButton(
                        onClick  = viewModel::pickRandom,
                        enabled  = state.restaurants.isNotEmpty()
                    ) {
                        Text(
                            text       = "오늘의 추천메뉴",
                            style      = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color      = if (state.restaurants.isNotEmpty()) OnPrimaryWhite
                                         else OnPrimaryWhite.copy(alpha = 0.4f)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = OrangePrimary
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // ── 필터 행 ──────────────────────────────
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment     = Alignment.CenterVertically
            ) {
                // 거리 설정 — GPS 모드일 때만 활성
                DistanceChip(
                    selectedMeters = state.distanceMeters,
                    enabled        = state.isGpsMode,
                    onSelected     = viewModel::onDistanceSelected
                )

                // 카테고리 칩
                RestaurantCategory.values().forEach { cat ->
                    FilterChip(
                        selected = state.selectedCategory == cat,
                        onClick  = { viewModel.onCategorySelected(cat) },
                        label    = { Text(cat.displayName, style = MaterialTheme.typography.labelLarge) },
                        colors   = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = OrangePrimary,
                            selectedLabelColor     = OnPrimaryWhite
                        )
                    )
                }
            }

            // ── 콘텐츠 ──────────────────────────────
            when {
                state.isLoading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = OrangePrimary)
                            Spacer(Modifier.height(12.dp))
                            Text("맛집을 찾고 있어요...", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                state.error != null && state.restaurants.isEmpty() -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("오류가 발생했습니다", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(8.dp))
                            Text(state.error ?: "", style = MaterialTheme.typography.bodySmall)
                            Spacer(Modifier.height(12.dp))
                            Button(
                                onClick = { viewModel.searchRestaurants() },
                                colors  = ButtonDefaults.buttonColors(containerColor = OrangePrimary)
                            ) { Text("다시 시도", color = OnPrimaryWhite) }
                        }
                    }
                }
                state.restaurants.isEmpty() && state.lat != null -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("근처에 음식점이 없습니다.", style = MaterialTheme.typography.bodyLarge)
                    }
                }
                else -> {
                    RestaurantGrid(
                        state     = state,
                        gridState = gridState,
                        onClick   = { restaurant ->
                            navController.navigate(Screen.WebView.createRoute(restaurant.detailUrl))
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun DistanceChip(
    selectedMeters: Int,
    enabled: Boolean,
    onSelected: (Int) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Box {
        FilterChip(
            selected = enabled,           // GPS 모드일 때만 선택(주황) 상태로 표시
            enabled  = enabled,           // 지역 모드일 때 클릭 불가
            onClick  = { if (enabled) expanded = true },
            label    = {
                Text(
                    text  = "거리 ${if (selectedMeters >= 1000) "${selectedMeters / 1000}km" else "${selectedMeters}m"}",
                    style = MaterialTheme.typography.labelLarge
                )
            },
            colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor         = OrangePrimary,
                selectedLabelColor             = OnPrimaryWhite,
                disabledContainerColor         = androidx.compose.ui.graphics.Color(0xFFE0E0E0),
                disabledLabelColor             = androidx.compose.ui.graphics.Color(0xFFAAAAAA),
                disabledSelectedContainerColor = androidx.compose.ui.graphics.Color(0xFFE0E0E0)
            )
        )
        if (enabled) {
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                DISTANCE_OPTIONS.forEach { meters ->
                    DropdownMenuItem(
                        text    = { Text(if (meters >= 1000) "${meters / 1000}km" else "${meters}m") },
                        onClick = {
                            onSelected(meters)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun RandomPickDialog(
    restaurant: Restaurant,
    onDismiss:  () -> Unit,
    onReroll:   () -> Unit,
    onDetail:   (String) -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = androidx.compose.foundation.shape.RoundedCornerShape(20.dp),
            color = Color.White
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {

                // 헤더
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(OrangePrimary)
                        .padding(horizontal = 20.dp, vertical = 14.dp)
                ) {
                    Text(
                        text       = "🎲 오늘의 랜덤 추천",
                        color      = OnPrimaryWhite,
                        style      = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                // 썸네일
                if (restaurant.thumbnailUrl != null) {
                    AsyncImage(
                        model              = restaurant.thumbnailUrl,
                        contentDescription = restaurant.name,
                        contentScale       = ContentScale.Crop,
                        modifier           = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                    )
                } else {
                    Box(
                        modifier         = Modifier
                            .fillMaxWidth()
                            .height(100.dp)
                            .background(Color(0xFFF5F5F5)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("🍽️", fontSize = 48.sp)
                    }
                }

                // 식당 정보
                Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)) {
                    Text(
                        text       = restaurant.name,
                        style      = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines   = 2,
                        overflow   = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text  = restaurant.category,
                        style = MaterialTheme.typography.bodyMedium,
                        color = OrangePrimary,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (restaurant.rating > 0.0) {
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = null,
                                tint     = OrangePrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(3.dp))
                            Text(
                                text  = "%.1f".format(restaurant.rating),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold
                            )
                            if (restaurant.reviewCount > 0) {
                                Text(
                                    text  = " (${restaurant.reviewCount})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                        }
                        restaurant.distanceMeters?.let { d ->
                            Text(
                                text  = if (d < 1000) "${d}m" else "${"%.1f".format(d / 1000.0)}km",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text     = restaurant.address,
                        style    = MaterialTheme.typography.bodySmall,
                        color    = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                HorizontalDivider()

                // 주요 버튼 행
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick  = onReroll,
                        modifier = Modifier.weight(1f).height(50.dp),
                        border   = androidx.compose.foundation.BorderStroke(1.5.dp, OrangePrimary)
                    ) {
                        Text(
                            text       = "다시 추천",
                            color      = OrangePrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Button(
                        onClick  = { onDetail(restaurant.detailUrl) },
                        modifier = Modifier.weight(1f).height(50.dp),
                        colors   = ButtonDefaults.buttonColors(containerColor = OrangePrimary)
                    ) {
                        Text(
                            text       = "상세보기",
                            color      = OnPrimaryWhite,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // 닫기 (보조)
                androidx.compose.material3.TextButton(
                    onClick  = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp)
                ) {
                    Text(
                        text  = "닫기",
                        color = TextSecondary,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }
    }
}

@Composable
private fun RestaurantGrid(
    state: MainUiState,
    gridState: LazyGridState,
    onClick: (com.dinerank.app.data.model.Restaurant) -> Unit
) {
    LazyVerticalGrid(
        columns             = GridCells.Fixed(2),
        state               = gridState,
        contentPadding      = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier            = Modifier.fillMaxSize()
    ) {
        itemsIndexed(state.restaurants) { _, restaurant ->
            RestaurantGridCard(
                restaurant = restaurant,
                onClick    = { onClick(restaurant) }
            )
        }

        if (state.isLoadingMore) {
            item {
                Box(
                    modifier         = Modifier
                        .fillMaxWidth()
                        .height(80.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = OrangePrimary, modifier = Modifier.size(28.dp))
                }
            }
        }
    }
}
