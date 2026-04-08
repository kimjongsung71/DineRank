package com.dinerank.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val LightColors = lightColorScheme(
    primary            = OrangePrimary,
    onPrimary          = OnPrimaryWhite,
    primaryContainer   = PastelTertiary,
    onPrimaryContainer = TextPrimary,
    secondary          = PastelSecondary,
    onSecondary        = TextPrimary,
    tertiary           = PastelTertiary,
    background         = BackgroundLight,
    onBackground       = TextPrimary,
    surface            = SurfaceLight,
    onSurface          = TextPrimary,
    surfaceVariant     = BackgroundLight,
    onSurfaceVariant   = TextSecondary,
    error              = ErrorRed
)

@Composable
fun DineRankTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColors,
        typography  = Typography,
        content     = content
    )
}
