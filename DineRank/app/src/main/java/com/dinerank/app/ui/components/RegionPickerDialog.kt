package com.dinerank.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.dinerank.app.data.local.RegionData
import com.dinerank.app.ui.theme.OrangePrimary

private const val ALL = "전체"

@Composable
fun RegionPickerDialog(
    initialSiDo: String,
    initialGuSi: String,
    onDismiss: () -> Unit,
    onApply: (siDo: String, guSi: String, dong: String) -> Unit
) {
    val sidoList  = RegionData.regions

    var selSiDo   by remember { mutableStateOf(
        sidoList.find { it.name == initialSiDo } ?: sidoList.first()
    ) }
    var selGuGun  by remember { mutableStateOf(
        selSiDo.guGuns.find { it.name == initialGuSi } ?: selSiDo.guGuns.first()
    ) }
    var selDong   by remember { mutableStateOf(ALL) }

    // 시/도 변경 시 구/군 + 동 초기화
    LaunchedEffect(selSiDo) {
        selGuGun = selSiDo.guGuns.first()
        selDong  = ALL
    }
    // 구/군 변경 시 동 초기화
    LaunchedEffect(selGuGun) {
        selDong = ALL
    }

    val dongList by remember(selGuGun) {
        derivedStateOf { selGuGun.dongs }
    }

    val sidoScrollState  = rememberLazyListState()
    val gusiScrollState  = rememberLazyListState()
    val dongScrollState  = rememberLazyListState()

    // 초기 스크롤
    LaunchedEffect(Unit) {
        val idx = sidoList.indexOf(selSiDo).coerceAtLeast(0)
        if (idx > 0) sidoScrollState.scrollToItem(idx)
    }
    LaunchedEffect(selSiDo) {
        val idx = selSiDo.guGuns.indexOf(selGuGun).coerceAtLeast(0)
        gusiScrollState.scrollToItem(0)
        if (idx > 0) gusiScrollState.scrollToItem(idx)
    }
    LaunchedEffect(selGuGun) {
        dongScrollState.scrollToItem(0)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties       = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.88f),
            shape  = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
            color  = Color.White
        ) {
            Column(modifier = Modifier.fillMaxSize()) {

                // ── 헤더 ──────────────────────────────
                Row(
                    modifier          = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text       = "지역 선택",
                        style      = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        modifier   = Modifier.weight(1f)
                    )
                    Text(
                        text     = "✕",
                        style    = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.clickable(onClick = onDismiss),
                        color    = Color.Gray
                    )
                }

                HorizontalDivider()

                // ── 열 헤더 ───────────────────────────
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFF5F5F5))
                        .padding(vertical = 10.dp)
                ) {
                    ColHeader("시/도",    Modifier.weight(0.85f))
                    ColHeader("시/구/군", Modifier.weight(1.3f))
                    ColHeader("동/읍/면", Modifier.weight(1.3f))
                }

                HorizontalDivider()

                // ── 3열 리스트 ─────────────────────────
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    // ① 시/도 열
                    LazyColumn(
                        state    = sidoScrollState,
                        modifier = Modifier
                            .weight(0.85f)
                            .fillMaxHeight()
                            .background(Color(0xFFF8F8F8))
                    ) {
                        itemsIndexed(sidoList) { _, sido ->
                            val selected = sido == selSiDo
                            RegionCell(
                                text     = sido.shortName,
                                selected = selected,
                                bold     = selected,
                                onClick  = { selSiDo = sido }
                            )
                        }
                    }

                    ColDivider()

                    // ② 시/구/군 열
                    LazyColumn(
                        state    = gusiScrollState,
                        modifier = Modifier
                            .weight(1.3f)
                            .fillMaxHeight()
                    ) {
                        // 전체
                        item {
                            val selected = selGuGun.name == ALL
                            RegionCell(
                                text     = ALL,
                                selected = selected,
                                bold     = selected,
                                onClick  = {
                                    // 전체 선택 시 첫 번째 구/군으로 설정하되 dong을 전체로
                                    selGuGun = selSiDo.guGuns.first()
                                    selDong  = ALL
                                }
                            )
                        }
                        itemsIndexed(selSiDo.guGuns) { _, gugun ->
                            val selected = gugun == selGuGun
                            RegionCell(
                                text     = gugun.name,
                                selected = selected,
                                bold     = selected,
                                onClick  = { selGuGun = gugun }
                            )
                        }
                    }

                    ColDivider()

                    // ③ 동/읍/면 열
                    LazyColumn(
                        state    = dongScrollState,
                        modifier = Modifier
                            .weight(1.3f)
                            .fillMaxHeight()
                    ) {
                        // 전체
                        item {
                            RegionCell(
                                text     = ALL,
                                selected = selDong == ALL,
                                bold     = selDong == ALL,
                                onClick  = { selDong = ALL }
                            )
                        }
                        itemsIndexed(dongList) { _, dong ->
                            RegionCell(
                                text     = dong,
                                selected = dong == selDong,
                                bold     = dong == selDong,
                                onClick  = { selDong = dong }
                            )
                        }
                    }
                }

                HorizontalDivider()

                // ── 하단 버튼 ─────────────────────────
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    OutlinedButton(
                        onClick  = onDismiss,
                        modifier = Modifier.weight(1f).height(52.dp)
                    ) {
                        Text("닫기", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(Modifier.width(12.dp))
                    Button(
                        onClick  = { onApply(selSiDo.name, selGuGun.name, selDong) },
                        modifier = Modifier.weight(1f).height(52.dp),
                        colors   = ButtonDefaults.buttonColors(containerColor = Color(0xFF1A1A1A))
                    ) {
                        Text("적용하기", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
private fun ColHeader(text: String, modifier: Modifier) {
    Text(
        text       = text,
        style      = MaterialTheme.typography.labelLarge,
        color      = Color.Gray,
        textAlign  = TextAlign.Center,
        fontWeight = FontWeight.Medium,
        modifier   = modifier.padding(vertical = 4.dp)
    )
}

@Composable
private fun ColDivider() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .fillMaxHeight()
            .background(Color(0xFFE0E0E0))
    )
}

@Composable
private fun RegionCell(
    text: String,
    selected: Boolean,
    bold: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .background(if (selected) Color(0xFFFFF0EA) else Color.Transparent)
            .padding(horizontal = 12.dp, vertical = 13.dp)
    ) {
        Text(
            text       = text,
            style      = MaterialTheme.typography.bodyMedium,
            color      = if (selected) OrangePrimary else Color(0xFF333333),
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
            maxLines   = 1,
            overflow   = TextOverflow.Ellipsis
        )
    }
}
