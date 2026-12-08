package com.dslabel.donbangpae.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density

/** 돈방패 팔레트 — 깊은 남색 방패 + 민트(절약) + 금색(경고). */
val ShieldNavy = Color(0xFF0B1220)
val ShieldPanel = Color(0xFF141D2E)
val ShieldPanelAlt = Color(0xFF1B2740)
val ShieldLine = Color(0xFF2A3A55)
val ShieldMint = Color(0xFF2DD4BF)
val ShieldGold = Color(0xFFFBBF24)
val ShieldRed = Color(0xFFF87171)
val ShieldText = Color(0xFFE8EEF9)
val ShieldDim = Color(0xFF93A4BF)

private val DarkColors = darkColorScheme(
    primary = ShieldMint,
    onPrimary = Color(0xFF00201C),
    secondary = ShieldGold,
    onSecondary = Color(0xFF241A00),
    background = ShieldNavy,
    onBackground = ShieldText,
    surface = ShieldPanel,
    onSurface = ShieldText,
    surfaceVariant = ShieldPanelAlt,
    onSurfaceVariant = ShieldDim,
    outline = ShieldLine,
    error = ShieldRed,
    onError = Color(0xFF2B0A0A)
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF0F766E),
    onPrimary = Color.White,
    secondary = Color(0xFFB45309),
    onSecondary = Color.White,
    background = Color(0xFFF6F8FB),
    onBackground = Color(0xFF101827),
    surface = Color.White,
    onSurface = Color(0xFF101827),
    surfaceVariant = Color(0xFFEDF2F8),
    onSurfaceVariant = Color(0xFF475569),
    outline = Color(0xFFCBD5E1),
    error = Color(0xFFB91C1C)
)

/**
 * 큰 글씨(어르신·부모님) 모드는 글자 크기만 1.3배로 키운다.
 * 화면 배치는 그대로라서 버튼이 잘리지 않고, 모든 글자가 같이 커진다.
 */
@Composable
fun DonbangpaeTheme(bigFont: Boolean = false, content: @Composable () -> Unit) {
    val density = LocalDensity.current
    val scale = if (bigFont) 1.3f else 1f
    val colors = if (isSystemInDarkTheme()) DarkColors else DarkColors // 다크 고정: 방패 화면은 밤에도 눈이 편하게
    CompositionLocalProvider(
        LocalDensity provides Density(density.density, density.fontScale * scale)
    ) {
        MaterialTheme(colorScheme = colors, content = content)
    }
}
