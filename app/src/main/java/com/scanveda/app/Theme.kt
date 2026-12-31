package com.scanveda.app

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// ScanVeda Classic Teal Pro Document Scanner Palette
val CsTeal = Color(0xFF14B8A6)
val CsTealDark = Color(0xFF0F766E)
val CsTealSoft = Color(0xFFE6F7F5)
val CsBg = Color(0xFFF3F5F7)
val CsCard = Color(0xFFFFFFFF)
val CsInk = Color(0xFF111827)
val CsMuted = Color(0xFF6B7280)
val CsDivider = Color(0xFFE5E7EB)
val CsDanger = Color(0xFFDC2626)
val CsGold = Color(0xFFF59E0B)

// Quick Tool Badge Colors
val ToolBlue = Color(0xFF2563EB)
val ToolBlueBg = Color(0xFFEFF6FF)
val ToolTeal = Color(0xFF0D9488)
val ToolTealBg = Color(0xFFCCFBF1)
val ToolPurple = Color(0xFF7C3AED)
val ToolPurpleBg = Color(0xFFF5F3FF)
val ToolAmber = Color(0xFFD97706)
val ToolAmberBg = Color(0xFFFFFBEB)
val ToolCoral = Color(0xFFEA580C)
val ToolCoralBg = Color(0xFFFFF7ED)
val ToolRose = Color(0xFFE11D48)
val ToolRoseBg = Color(0xFFFFF1F2)
val ToolIndigo = Color(0xFF4F46E5)
val ToolIndigoBg = Color(0xFFEEF2FF)
val ToolEmerald = Color(0xFF059669)
val ToolEmeraldBg = Color(0xFFECFDF5)

private val ScanVedaColorScheme = lightColorScheme(
    primary = CsTeal,
    onPrimary = Color.White,
    primaryContainer = CsTealSoft,
    onPrimaryContainer = CsTealDark,
    secondary = CsTealDark,
    onSecondary = Color.White,
    background = CsBg,
    surface = CsCard,
    onBackground = CsInk,
    onSurface = CsInk,
    surfaceVariant = Color(0xFFEEF2F4),
    onSurfaceVariant = CsMuted,
    outline = CsDivider,
    error = CsDanger
)

@Composable
fun ScanVedaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ScanVedaColorScheme,
        content = content
    )
}
