package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Perceptually balanced (OKLCH/HSL-calibrated) fixed 8-digit ARGB HEX palette
// Base: OLED True Black + Deep Mystical Blue (Hue ~222 deg)

// 1. OLED True Black & Obsidian Surfaces
val TrueBlack = Color(0xFF000000)       // OKLCH(0.00, 0.00, 0)
val VoidBlack = Color(0xFF02040A)       // OKLCH(0.08, 0.02, 255)
val ObsidianBg = Color(0xFF040710)      // OKLCH(0.11, 0.025, 258)
val SurfaceDark = Color(0xFF0A1020)     // OKLCH(0.17, 0.035, 260)
val SurfaceElevated = Color(0xFF111A33) // OKLCH(0.22, 0.055, 262)

// 2. Deep Mystical Blue Scale
val AbyssalBlue = Color(0xFF05112E)       // OKLCH(0.16, 0.065, 262)
val MidnightSapphire = Color(0xFF071B4A)  // OKLCH(0.22, 0.095, 262)
val DeepMysticalBlue = Color(0xFF0B2A6F)  // Signature brand mystical blue (OKLCH 0.29, 0.13, 263)
val DeepCobalt = Color(0xFF103B99)        // OKLCH(0.37, 0.16, 263)
val TemporalBlue = Color(0xFF1E5AE0)      // OKLCH(0.49, 0.19, 262)
val ElectricCyan = Color(0xFF38BDF8)      // OKLCH(0.75, 0.14, 232)
val AstralMist = Color(0xFF9AC8FF)        // OKLCH(0.83, 0.09, 248)

// 3. Glassmorphism Layers (8-digit HEX alpha)
val GlassBarFill = Color(0xCC091022)          // 80% dark midnight glass shell
val GlassBarRimTop = Color(0x4D9AC8FF)        // 30% specular cyan-blue top rim
val GlassBarRimBottom = Color(0x1AFFFFFF)     // 10% subtle lower rim
val GlassLensTop = Color(0xF5EFF6FF)          // 96% luminous frosted glass indicator highlight
val GlassLensBottom = Color(0xD9BDD8FF)       // 85% icy sapphire glass lens depth
val GlassLensBorder = Color(0xE6FFFFFF)       // 90% crystal refraction rim
val GlassSurface = Color(0xB3070D1D)          // 70% translucent card glass
val GlassReaderFill = Color(0xAD040814)       // 68% reader overlay allowing flame/rain depth
val GlassReaderBorder = Color(0x3B60A5FA)     // 23% airy luminous frame
val GlassPopoverFill = Color(0xEB0C1734)      // 92% floating word-selection toolbar
val SubtleBorder = Color(0x3338BDF8)
val SubtleDivider = Color(0x1FFFFFFF)

// 4. Shimmer Skeleton Tokens
val ShimmerBase = Color(0xFF0B1224)
val ShimmerHighlight = Color(0xFF1B2E59)

// 5. Scroll-Driven Organic & Interactive Accents
val SpiderSilk = Color(0xB8DCEBFF)
val SpiderSilkFaint = Color(0x478EC5FF)
val SpiderSilhouette = Color(0xFF080D1A)
val SpiderRim = Color(0xFF60A5FA)

val BranchBarkDark = Color(0xFF2B1F1B)
val BranchBarkMid = Color(0xFF4F382F)
val BranchBarkRim = Color(0xFF7D5A4C)
val RosePinkDeep = Color(0xFFE11D6C)
val RosePinkMid = Color(0xFFF472B6)
val RosePinkSoft = Color(0xFFFBCFE8)
val LeafEmerald = Color(0xFF10B981)
val LeafDeep = Color(0xFF065F46)

// 6. Micro-Interaction & Ambient Highlights
val HeartCrimson = Color(0xFFFF2E63)
val HeartRose = Color(0xFFFF7597)
val RainDropBright = Color(0x99BAE6FD)
val RainDropSoft = Color(0x4760A5FA)

val WarmAmber = Color(0xFFF59E0B)
val WarmAmberGlow = Color(0x5292400E)
val TemporalBlueGlow = Color(0x661547B8)
val AuroraEmerald = Color(0xFF10B981)
val AuroraEmeraldGlow = Color(0x52065F46)
val CrimsonEclipse = Color(0xFFF43F5E)

// 7. High-Contrast Typography Tokens
val PureWhite = Color(0xFFFFFFFF)
val TextPrimary = Color(0xFFF8FAFC)
val TextSecondary = Color(0xFFBBD0EB)
val TextMuted = Color(0xFF7B90B3)
val ErrorCrimson = Color(0xFFFB7185)
