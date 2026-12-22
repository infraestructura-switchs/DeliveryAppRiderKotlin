package com.cscodetech.freshfastfooddeliveryboy.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * CHASQUI V1 Mobile Design Tokens — aligned with DESIGN_SYSTEM.md (Admin React V1).
 */
object ChasquiColors {
    val BrandPrimary = Color(0xFF4D0D7E)
    val BrandAction = Color(0xFF7912C8)
    val BrandSoft = Color(0xFFF3E8F8)

    val Background = Color(0xFFF7F6FC)
    val Surface = Color(0xFFFFFFFF)
    val Border = Color(0xFFE9E6F1)
    val InputSoft = Color(0xFFF0EEF3)

    val TextPrimary = Color(0xFF171536)
    // M02-A09..A11: WCAG AA >= 4.5:1 on Surface (#FFFFFF) and Background (#F7F6FC)
    val TextSecondary = Color(0xFF5A5770)

    val Success = Color(0xFF0E7C40)
    val SuccessSoft = Color(0xFFE6F6EA)
    val Info = Color(0xFF1565C0)
    val InfoSoft = Color(0xFFE8EFFC)
    val Warning = Color(0xFFB85000)
    val WarningSoft = Color(0xFFFFF4E5)
    val Danger = Color(0xFFC62835)
    val DangerSoft = Color(0xFFFDECEC)
    val Highlight = Color(0xFF9A6F00)
    val HighlightSoft = Color(0xFFFFF4D6)
}

private val ChasquiLightColorScheme = lightColorScheme(
    primary = ChasquiColors.BrandAction,
    onPrimary = Color.White,
    primaryContainer = ChasquiColors.BrandSoft,
    onPrimaryContainer = ChasquiColors.BrandPrimary,
    secondary = ChasquiColors.BrandPrimary,
    onSecondary = Color.White,
    background = ChasquiColors.Background,
    onBackground = ChasquiColors.TextPrimary,
    surface = ChasquiColors.Surface,
    onSurface = ChasquiColors.TextPrimary,
    surfaceVariant = ChasquiColors.InputSoft,
    onSurfaceVariant = ChasquiColors.TextSecondary,
    outline = ChasquiColors.Border,
    error = ChasquiColors.Danger,
    onError = Color.White,
    errorContainer = ChasquiColors.DangerSoft,
    onErrorContainer = ChasquiColors.Danger
)

private val ChasquiTypography = Typography(
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        color = ChasquiColors.TextPrimary
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        color = ChasquiColors.TextPrimary
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        color = ChasquiColors.TextPrimary
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
        color = ChasquiColors.TextPrimary
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        color = ChasquiColors.TextSecondary
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        color = ChasquiColors.TextSecondary
    )
)

private val ChasquiShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(16.dp)
)

@Composable
fun ChasquiTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ChasquiLightColorScheme,
        typography = ChasquiTypography,
        shapes = ChasquiShapes,
        content = content
    )
}
