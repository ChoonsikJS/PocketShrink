package com.pocketshrink.app.ui.theme

import androidx.compose.ui.graphics.Color

// ==========================================
// Brand Key Colors
// ==========================================
val ElectricViolet = Color(0xFF6366F1) // Primary
val CleanMint = Color(0xFF10B981)      // Secondary / Keep
val CyberAmber = Color(0xFFF59E0B)     // Tertiary / Warning
val VividCoral = Color(0xFFEF4444)     // Action Delete / Trash
val OceanBlue = Color(0xFF0284C7)      // Action Move / Folder
val DeepAmethyst = Color(0xFF8B5CF6)   // Killer: In-Folder ZIP Archive

// ==========================================
// Dark Theme Colors (Deep Dark Slate)
// ==========================================
val DarkPrimary = Color(0xFF818CF8)
val DarkOnPrimary = Color(0xFF0F172A)
val DarkPrimaryContainer = Color(0xFF312E81)
val DarkOnPrimaryContainer = Color(0xFFE0E7FF)

val DarkSecondary = Color(0xFF34D399)
val DarkOnSecondary = Color(0xFF064E3B)
val DarkSecondaryContainer = Color(0xFF065F46)
val DarkOnSecondaryContainer = Color(0xFFA7F3D0)

val DarkTertiary = Color(0xFFFBBF24)
val DarkOnTertiary = Color(0xFF451A03)
val DarkTertiaryContainer = Color(0xFF78350F)
val DarkOnTertiaryContainer = Color(0xFFFEF3C7)

val DarkError = Color(0xFFF87171)
val DarkOnError = Color(0xFF450A0A)
val DarkErrorContainer = Color(0xFF7F1D1D)
val DarkOnErrorContainer = Color(0xFFFECACA)

val DarkBackground = Color(0xFF090D16)
val DarkOnBackground = Color(0xFFF1F5F9)
val DarkSurface = Color(0xFF0F172A)
val DarkOnSurface = Color(0xFFF8FAFC)
val DarkSurfaceVariant = Color(0xFF1E293B)
val DarkOnSurfaceVariant = Color(0xFF94A3B8)
val DarkSurfaceContainerHigh = Color(0xFF1E293B)
val DarkSurfaceContainerHighest = Color(0xFF334155)
val DarkOutline = Color(0xFF475569)
val DarkOutlineVariant = Color(0xFF1E293B)

// ==========================================
// Light Theme Colors (Clean Light)
// ==========================================
val LightPrimary = Color(0xFF4F46E5)
val LightOnPrimary = Color(0xFFFFFFFF)
val LightPrimaryContainer = Color(0xFFEEF2FF)
val LightOnPrimaryContainer = Color(0xFF312E81)

val LightSecondary = Color(0xFF059669)
val LightOnSecondary = Color(0xFFFFFFFF)
val LightSecondaryContainer = Color(0xFFD1FAE5)
val LightOnSecondaryContainer = Color(0xFF065F46)

val LightTertiary = Color(0xFFD97706)
val LightOnTertiary = Color(0xFFFFFFFF)
val LightTertiaryContainer = Color(0xFFFEF3C7)
val LightOnTertiaryContainer = Color(0xFF78350F)

val LightError = Color(0xFFDC2626)
val LightOnError = Color(0xFFFFFFFF)
val LightErrorContainer = Color(0xFFFEE2E2)
val LightOnErrorContainer = Color(0xFF991B1B)

val LightBackground = Color(0xFFF8FAFC)
val LightOnBackground = Color(0xFF0F172A)
val LightSurface = Color(0xFFFFFFFF)
val LightOnSurface = Color(0xFF0F172A)
val LightSurfaceVariant = Color(0xFFF1F5F9)
val LightOnSurfaceVariant = Color(0xFF64748B)
val LightSurfaceContainerHigh = Color(0xFFFFFFFF)
val LightSurfaceContainerHighest = Color(0xFFF8FAFC)
val LightOutline = Color(0xFFCBD5E1)
val LightOutlineVariant = Color(0xFFE2E8F0)

// ==========================================
// Custom Action & Feedback Semantic Colors
// ==========================================
object PocketColors {
    // Gesture Overlays
    val KeepOverlay = Color(0xFF10B981)
    val KeepOverlayContainer = Color(0x3310B981)
    val DeleteOverlay = Color(0xFFEF4444)
    val DeleteOverlayContainer = Color(0x33EF4444)
    val FolderOverlay = Color(0xFF0284C7)
    val FolderOverlayContainer = Color(0x330284C7)

    // ZIP Archive Tokens
    val ZipBadge = Color(0xFF8B5CF6)
    val ZipGradientStart = Color(0xFF7C3AED)
    val ZipGradientEnd = Color(0xFFC084FC)

    // Storage Gauge Colors
    val StorageUsed = Color(0xFF64748B)
    val StorageSaved = Color(0xFF10B981)
    val StoragePhotos = Color(0xFF6366F1)
    val StorageZip = Color(0xFF8B5CF6)
}
