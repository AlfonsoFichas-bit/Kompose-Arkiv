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

object ArkivColors {
    // Fluent 2 / Enterprise Architect Stitch Mica Shell & Surface colors
    val MicaTitleBar = Color(0xFF1A2332)
    val MicaRibbonTabStrip = Color(0xFF191D26)
    val MicaInputSurface = Color(0xFF0F1623)
    val MicaInputBorder = Color(0xFF2E3B52)

    val ShellBackground = Color(0xFFF3F3F3)
    val ShellHeaderBackground = Color(0xFF1A2332)
    val SurfaceWhite = Color(0xFFFFFFFF)
    val SurfaceSubtle = Color(0xFFF8F9FA)
    val CanvasBackground = Color(0xFFFAFBFD)
    val DockStripBackground = Color(0xFFF8F9FA)
    val CopilotInputBackground = Color(0xFFF9FAFC)

    // Brand & Fluent Accent Blues
    val AccentBlue = Color(0xFF0078D4)
    val AccentBlueHover = Color(0xFF106EBE)
    val FluentSkyIndicator = Color(0xFF38BDF8)
    val TitleBlue = Color(0xFF0A4A8F)
    val SelectionBlue = Color(0xFFCFE4FA)
    val SelectionBlueSubtle = Color(0xFFEFF6FC)
    val UnreadIndicatorBlue = Color(0xFF0078D4)

    // Borders & Dividers
    val PaneBorder = Color(0xFFE5E5E5)
    val ControlBorder = Color(0xFFD1D5DB)
    val DividerHairline = Color(0xFFEBEBEB)
    val ToolbarDivider = Color(0xFFE2E8F0)

    // Text
    val TextPrimary = Color(0xFF1E293B)
    val TextSecondary = Color(0xFF334155)
    val TextMuted = Color(0xFF64748B)
    val TextSubtle = Color(0xFF78859B)
    val TextDisabled = Color(0xFFA6A6A6)
    val DisabledButtonBg = Color(0xFFF3F4F6)
    val DisabledButtonBorder = Color(0xFFE6E8EC)

    // Semantic / Status Accents
    val StatusReadyGreen = Color(0xFF22C55E)
    val PurpleAccent = Color(0xFF7B4FBF)
    val PurpleBadge = Color(0xFF6238A8)
    val RedFlag = Color(0xFFD13438)
    val CloseHoverRed = Color(0xFFE81123)
    val AmberBolt = Color(0xFFDAA520)
    val GreenArchive = Color(0xFF107C41)
}

private val ArkivLightColorScheme = lightColorScheme(
    primary = ArkivColors.AccentBlue,
    onPrimary = Color.White,
    background = ArkivColors.ShellBackground,
    onBackground = ArkivColors.TextPrimary,
    surface = ArkivColors.SurfaceWhite,
    onSurface = ArkivColors.TextPrimary,
    surfaceVariant = ArkivColors.SurfaceSubtle,
    onSurfaceVariant = ArkivColors.TextMuted,
    outline = ArkivColors.PaneBorder,
)

private fun buildArkivTypography(fontFamily: FontFamily): Typography {
    val base = Typography()
    return Typography(
        displayLarge = base.displayLarge.copy(fontFamily = fontFamily),
        displayMedium = base.displayMedium.copy(fontFamily = fontFamily),
        displaySmall = base.displaySmall.copy(fontFamily = fontFamily),
        headlineLarge = base.headlineLarge.copy(fontFamily = fontFamily),
        headlineMedium = base.headlineMedium.copy(fontFamily = fontFamily),
        headlineSmall = base.headlineSmall.copy(fontFamily = fontFamily),
        titleLarge = base.titleLarge.copy(fontFamily = fontFamily),
        titleMedium = base.titleMedium.copy(fontFamily = fontFamily),
        titleSmall = base.titleSmall.copy(fontFamily = fontFamily),
        bodyLarge = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            color = ArkivColors.TextPrimary,
        ),
        bodyMedium = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            color = ArkivColors.TextPrimary,
        ),
        bodySmall = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            color = ArkivColors.TextMuted,
        ),
        labelLarge = base.labelLarge.copy(fontFamily = fontFamily),
        labelMedium = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            color = ArkivColors.TextSecondary,
        ),
        labelSmall = base.labelSmall.copy(fontFamily = fontFamily),
    )
}

@Composable
fun ArkivTheme(
    uiFontFamilyName: String = "",
    uiFontScalePercent: Int = 100,
    content: @Composable () -> Unit,
) {
    val resolvedFontFamily = androidx.compose.runtime.remember(uiFontFamilyName) {
        if (uiFontFamilyName.isBlank()) {
            FontFamily.SansSerif
        } else {
            com.example.komposearkiv.diagram.typography.SystemFontRegistry.resolveFontFamily(uiFontFamilyName)
        }
    }
    val typography = androidx.compose.runtime.remember(resolvedFontFamily) {
        buildArkivTypography(resolvedFontFamily)
    }
    val baseDensity = androidx.compose.ui.platform.LocalDensity.current
    val scaledDensity = androidx.compose.runtime.remember(baseDensity, uiFontScalePercent) {
        val factor = (uiFontScalePercent.coerceIn(85, 125) / 100f)
        androidx.compose.ui.unit.Density(
            density = baseDensity.density,
            fontScale = baseDensity.fontScale * factor,
        )
    }

    androidx.compose.runtime.CompositionLocalProvider(
        com.example.komposearkiv.settings.LocalAppUiFontFamily provides resolvedFontFamily,
        androidx.compose.ui.platform.LocalDensity provides scaledDensity,
    ) {
        MaterialTheme(
            colorScheme = ArkivLightColorScheme,
            typography = typography,
            content = content,
        )
    }
}
