package com.signready.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val TealPrimary = Color(0xFF0B5D5B)
val TealContainer = Color(0xFFD3ECEA)
val OnTealContainer = Color(0xFF062F2E)

val AmberSecondary = Color(0xFF9A5B00)
val AmberContainer = Color(0xFFFEF0D1)
val OnAmberContainer = Color(0xFF452700)

val SuccessGreen = Color(0xFF166534)
val SuccessContainer = Color(0xFFDCFCE7)
val RetryOrange = Color(0xFF9A3412)
val RetryContainer = Color(0xFFFFEDD5)

val SurfaceBg = Color(0xFFF6F9F8)
val CardSurface = Color(0xFFFFFFFF)
val BorderOutline = Color(0xFFD0DBD9)
val InkDark = Color(0xFF0F172A)
val InkMuted = Color(0xFF475569)

private val SignReadyColorScheme = lightColorScheme(
    primary = TealPrimary,
    onPrimary = Color.White,
    primaryContainer = TealContainer,
    onPrimaryContainer = OnTealContainer,
    secondary = AmberSecondary,
    onSecondary = Color.White,
    secondaryContainer = AmberContainer,
    onSecondaryContainer = OnAmberContainer,
    background = SurfaceBg,
    onBackground = InkDark,
    surface = CardSurface,
    onSurface = InkDark,
    surfaceVariant = Color(0xFFEAF1EF),
    onSurfaceVariant = InkMuted,
    outline = BorderOutline,
    error = Color(0xFFB91C1C),
    onError = Color.White
)

private val SignReadyTypography = Typography(
    headlineLarge = TextStyle(
        fontSize = 28.sp,
        lineHeight = 34.sp,
        fontWeight = FontWeight.Bold,
        color = InkDark
    ),
    headlineMedium = TextStyle(
        fontSize = 22.sp,
        lineHeight = 28.sp,
        fontWeight = FontWeight.Bold,
        color = InkDark
    ),
    titleLarge = TextStyle(
        fontSize = 19.sp,
        lineHeight = 26.sp,
        fontWeight = FontWeight.SemiBold,
        color = InkDark
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.SemiBold,
        color = InkDark
    ),
    bodyLarge = TextStyle(
        fontSize = 16.sp,
        lineHeight = 24.sp,
        fontWeight = FontWeight.Normal,
        color = InkDark
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Normal,
        color = InkMuted
    ),
    labelLarge = TextStyle(
        fontSize = 15.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.SemiBold
    )
)

@Composable
fun SignReadyTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = SignReadyColorScheme,
        typography = SignReadyTypography,
        content = content
    )
}
