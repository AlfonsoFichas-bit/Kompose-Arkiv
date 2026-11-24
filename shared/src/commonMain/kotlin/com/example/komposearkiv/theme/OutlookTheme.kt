package com.example.komposearkiv.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object OutlookColors {
    // Fluent 2 / New Outlook Shell & Surface colors
    val ShellBackground = Color(0xFFF0F3F9)
    val ShellHeaderBackground = Color(0xFFEBF0F8)
    val SurfaceWhite = Color(0xFFFFFFFF)
    val SurfaceSubtle = Color(0xFFF8F9FC)
    val CopilotInputBackground = Color(0xFFF9FAFC)

    // Brand & Accent Blues
    val OutlookBlue = Color(0xFF0F6CBD)
    val OutlookBlueHover = Color(0xFF115EA3)
    val OutlookTitleBlue = Color(0xFF0A4A8F)
    val SelectionBlue = Color(0xFFCFE4FA)
    val SelectionBlueSubtle = Color(0xFFE3EFFC)
    val UnreadIndicatorBlue = Color(0xFF0F6CBD)

    // Borders & Dividers
    val PaneBorder = Color(0xFFE3E6EC)
    val ControlBorder = Color(0xFFD5D8DF)
    val DividerHairline = Color(0xFFEBEDF0)
    val ToolbarDivider = Color(0xFFE0E2E7)

    // Text
    val TextPrimary = Color(0xFF242424)
    val TextSecondary = Color(0xFF424242)
    val TextMuted = Color(0xFF616161)
    val TextSubtle = Color(0xFF707070)
    val TextDisabled = Color(0xFFA6A6A6)
    val DisabledButtonBg = Color(0xFFF3F4F6)
    val DisabledButtonBorder = Color(0xFFE6E8EC)

    // Semantic / Icon Accents
    val PurpleAccent = Color(0xFF7B4FBF)
    val PurpleBadge = Color(0xFF6238A8)
    val RedFlag = Color(0xFFD13438)
    val AmberBolt = Color(0xFFDAA520)
    val GreenArchive = Color(0xFF5D7A67)

    // Copilot Iridescent Bottom Gradient
    val CopilotGradient = listOf(
        Color(0xFF1AC9F5),
        Color(0xFF2B7BF6),
        Color(0xFF8C45EE),
        Color(0xFFD946EF),
        Color(0xFFF43F5E),
    )
}

private val OutlookLightColorScheme = lightColorScheme(
    primary = OutlookColors.OutlookBlue,
    onPrimary = Color.White,
    background = OutlookColors.ShellBackground,
    onBackground = OutlookColors.TextPrimary,
    surface = OutlookColors.SurfaceWhite,
    onSurface = OutlookColors.TextPrimary,
    surfaceVariant = OutlookColors.SurfaceSubtle,
    onSurfaceVariant = OutlookColors.TextMuted,
    outline = OutlookColors.PaneBorder,
)

private val OutlookTypography = Typography(
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        color = OutlookColors.TextPrimary,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        color = OutlookColors.TextPrimary,
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        color = OutlookColors.TextMuted,
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        color = OutlookColors.TextSecondary,
    ),
)

@Composable
fun OutlookTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = OutlookLightColorScheme,
        typography = OutlookTypography,
        content = content,
    )
}
