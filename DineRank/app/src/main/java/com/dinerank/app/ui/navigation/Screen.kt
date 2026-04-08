package com.dinerank.app.ui.navigation

import android.net.Uri

sealed class Screen(val route: String) {
    object Main : Screen("main")

    object WebView : Screen("webview/{url}") {
        fun createRoute(url: String) = "webview/${Uri.encode(url)}"
    }
}
