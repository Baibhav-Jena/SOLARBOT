package com.example.solarbot.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val SolarbotColorScheme = darkColorScheme(
    primary = SolarbotCyan,
    onPrimary = SolarbotBackground,
    secondary = SolarbotGreen,
    onSecondary = SolarbotBackground,
    tertiary = SolarbotAmber,
    onTertiary = SolarbotBackground,
    background = SolarbotBackground,
    onBackground = Color(0xFFE6EDF3),
    surface = SolarbotSurface,
    onSurface = Color(0xFFE6EDF3),
    error = SolarbotRed,
    onError = SolarbotBackground
)

@Composable
fun SOLARBOTTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = SolarbotColorScheme,
        typography = Typography,
        content = content
    )
}