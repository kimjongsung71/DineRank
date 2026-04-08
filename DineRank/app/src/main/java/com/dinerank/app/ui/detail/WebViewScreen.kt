package com.dinerank.app.ui.detail

import android.net.Uri
import android.webkit.WebResourceRequest
import android.webkit.WebView
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import com.google.accompanist.web.AccompanistWebViewClient
import com.google.accompanist.web.WebView
import com.google.accompanist.web.rememberWebViewNavigator
import com.google.accompanist.web.rememberWebViewState
import com.dinerank.app.ui.theme.OrangePrimary
import com.dinerank.app.ui.theme.OnPrimaryWhite

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WebViewScreen(
    url: String,
    onBack: () -> Unit
) {
    val webViewState = rememberWebViewState(url = url)
    val navigator    = rememberWebViewNavigator()

    // 하드웨어/제스처 뒤로가기 처리
    BackHandler {
        if (navigator.canGoBack) navigator.navigateBack()
        else onBack()
    }

    val webClient = remember {
        object : AccompanistWebViewClient() {
            override fun shouldOverrideUrlLoading(
                view: WebView,
                request: WebResourceRequest
            ): Boolean {
                val reqUrl = request.url.toString()
                return when {
                    // intent:// 스킴: browser_fallback_url 추출 후 로드
                    reqUrl.startsWith("intent://") -> {
                        val fallback = extractFallbackUrl(reqUrl)
                        if (fallback != null) view.loadUrl(fallback)
                        true
                    }
                    // http/https만 허용, 나머지 스킴 차단
                    reqUrl.startsWith("http://") || reqUrl.startsWith("https://") ->
                        super.shouldOverrideUrlLoading(view, request)
                    else -> true
                }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text     = webViewState.pageTitle ?: "상세보기",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style    = MaterialTheme.typography.titleMedium
                    )
                },
                navigationIcon = {
                    IconButton(onClick = {
                        if (navigator.canGoBack) navigator.navigateBack()
                        else onBack()
                    }) {
                        Icon(
                            imageVector        = Icons.Filled.ArrowBack,
                            contentDescription = "뒤로가기",
                            tint               = OnPrimaryWhite
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor    = OrangePrimary,
                    titleContentColor = OnPrimaryWhite
                )
            )
        }
    ) { paddingValues ->
        WebView(
            state     = webViewState,
            navigator = navigator,
            modifier  = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            client    = webClient,
            onCreated = { webView ->
                webView.settings.javaScriptEnabled  = true
                webView.settings.domStorageEnabled  = true
                webView.settings.setSupportZoom(true)
                webView.settings.builtInZoomControls  = true
                webView.settings.displayZoomControls  = false
                // 모바일 앱 리다이렉트 방지용 User Agent
                webView.settings.userAgentString =
                    "Mozilla/5.0 (Linux; Android 10; Mobile) " +
                    "AppleWebKit/537.36 (KHTML, like Gecko) " +
                    "Chrome/120.0.6099.144 Mobile Safari/537.36"
            }
        )
    }
}

private fun extractFallbackUrl(intentUrl: String): String? {
    val regex = Regex("S\\.browser_fallback_url=([^;]+)")
    return regex.find(intentUrl)?.groupValues?.get(1)?.let { Uri.decode(it) }
}
