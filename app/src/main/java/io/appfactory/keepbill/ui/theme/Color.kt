package io.appfactory.keepbill.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// Light Mode — Archival Stone & Forest-Teal Vault
val ArchivalStoneBg = Color(0xFFF6F4EE)
val ArchivalPaperCard = Color(0xFFFFFFFF)
val ArchivalTrayLow = Color(0xFFEFECE3)
val ArchivalTrayMid = Color(0xFFE8E4D8)
val ArchivalTrayHigh = Color(0xFFDFDACB)
val ForestTealPrimary = Color(0xFF0F4C5C)
val ForestTealContainer = Color(0xFFCBE7EE)
val OnForestTealContainer = Color(0xFF072B35)
val ArchivalSealGreen = Color(0xFF1B6B56)
val ArchivalSealGreenContainer = Color(0xFFD1EFE5)
val OnArchivalSealGreenContainer = Color(0xFF083A2C)
val AmberReturn = Color(0xFFD97706)
val AmberReturnInk = Color(0xFF92400E)
val AmberReturnContainer = Color(0xFFFEF3C7)
val OnAmberReturnContainer = Color(0xFF5A2D00)
val ExpiryCrimson = Color(0xFFC81E1E)
val ExpiryCrimsonContainer = Color(0xFFFEE2E2)
val OnExpiryCrimsonContainer = Color(0xFF5F0A0A)
val ArchivalInk = Color(0xFF15181C)
val ArchivalMutedInk = Color(0xFF4E555E)
val ArchivalOutline = Color(0xFF7B8087)
val ArchivalOutlineHairline = Color(0xFFD7D2C5)

// Dark Mode — Vault Obsidian & Luminous Teal
val VaultObsidianBg = Color(0xFF111316)
val VaultCardLowest = Color(0xFF171A1F)
val VaultTrayLow = Color(0xFF1C2026)
val VaultTrayMid = Color(0xFF232830)
val VaultTrayHigh = Color(0xFF2C323D)
val LuminousTealPrimary = Color(0xFF5CC3D8)
val OnLuminousTeal = Color(0xFF042C36)
val LuminousTealContainer = Color(0xFF0C3F4D)
val OnLuminousTealContainer = Color(0xFFC2EEF7)
val LuminousSealGreen = Color(0xFF4ADEA8)
val OnLuminousSealGreen = Color(0xFF032D1F)
val LuminousSealContainer = Color(0xFF0A4636)
val OnLuminousSealContainer = Color(0xFFB9F7DE)
val LuminousAmber = Color(0xFFFBBF24)
val OnLuminousAmber = Color(0xFF3E2200)
val LuminousAmberContainer = Color(0xFF593502)
val OnLuminousAmberContainer = Color(0xFFFEF3C7)
val LuminousCrimson = Color(0xFFF87171)
val OnLuminousCrimson = Color(0xFF460808)
val LuminousCrimsonContainer = Color(0xFF5C1111)
val OnLuminousCrimsonContainer = Color(0xFFFEE2E2)
val VaultInk = Color(0xFFF2F0EA)
val VaultMutedInk = Color(0xFFB0B6BF)
val VaultOutline = Color(0xFF7D8591)
val VaultOutlineHairline = Color(0xFF2E343F)

val KeepBillLightColorScheme =
    lightColorScheme(
        primary = ForestTealPrimary,
        onPrimary = Color.White,
        primaryContainer = ForestTealContainer,
        onPrimaryContainer = OnForestTealContainer,
        secondary = ArchivalSealGreen,
        onSecondary = Color.White,
        secondaryContainer = ArchivalSealGreenContainer,
        onSecondaryContainer = OnArchivalSealGreenContainer,
        tertiary = AmberReturn,
        onTertiary = Color.White,
        tertiaryContainer = AmberReturnContainer,
        onTertiaryContainer = OnAmberReturnContainer,
        error = ExpiryCrimson,
        onError = Color.White,
        errorContainer = ExpiryCrimsonContainer,
        onErrorContainer = OnExpiryCrimsonContainer,
        background = ArchivalStoneBg,
        onBackground = ArchivalInk,
        surface = ArchivalStoneBg,
        onSurface = ArchivalInk,
        surfaceVariant = ArchivalTrayMid,
        onSurfaceVariant = ArchivalMutedInk,
        surfaceContainerLowest = ArchivalPaperCard,
        surfaceContainerLow = ArchivalTrayLow,
        surfaceContainer = ArchivalTrayMid,
        surfaceContainerHigh = ArchivalTrayHigh,
        surfaceContainerHighest = ArchivalTrayHigh,
        outline = ArchivalOutline,
        outlineVariant = ArchivalOutlineHairline,
    )

val KeepBillDarkColorScheme =
    darkColorScheme(
        primary = LuminousTealPrimary,
        onPrimary = OnLuminousTeal,
        primaryContainer = LuminousTealContainer,
        onPrimaryContainer = OnLuminousTealContainer,
        secondary = LuminousSealGreen,
        onSecondary = OnLuminousSealGreen,
        secondaryContainer = LuminousSealContainer,
        onSecondaryContainer = OnLuminousSealContainer,
        tertiary = LuminousAmber,
        onTertiary = OnLuminousAmber,
        tertiaryContainer = LuminousAmberContainer,
        onTertiaryContainer = OnLuminousAmberContainer,
        error = LuminousCrimson,
        onError = OnLuminousCrimson,
        errorContainer = LuminousCrimsonContainer,
        onErrorContainer = OnLuminousCrimsonContainer,
        background = VaultObsidianBg,
        onBackground = VaultInk,
        surface = VaultObsidianBg,
        onSurface = VaultInk,
        surfaceVariant = VaultTrayMid,
        onSurfaceVariant = VaultMutedInk,
        surfaceContainerLowest = VaultCardLowest,
        surfaceContainerLow = VaultTrayLow,
        surfaceContainer = VaultTrayMid,
        surfaceContainerHigh = VaultTrayHigh,
        surfaceContainerHighest = VaultTrayHigh,
        outline = VaultOutline,
        outlineVariant = VaultOutlineHairline,
    )
