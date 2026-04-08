package com.dinerank.app.ui.components

import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.dinerank.app.data.model.Platform

@Composable
fun PlatformTabRow(
    selectedPlatform: Platform,
    onPlatformSelected: (Platform) -> Unit,
    modifier: Modifier = Modifier
) {
    val platforms = Platform.values()
    val selectedIndex = platforms.indexOf(selectedPlatform)

    TabRow(
        selectedTabIndex = selectedIndex,
        modifier         = modifier
    ) {
        platforms.forEachIndexed { index, platform ->
            Tab(
                selected = index == selectedIndex,
                onClick  = { onPlatformSelected(platform) },
                text     = { Text(platform.displayName) }
            )
        }
    }
}
