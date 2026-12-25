package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val StoreDarkColorScheme = darkColorScheme(
    primary = GoldPrimary,
    onPrimary = GoldDarkInk,
    primaryContainer = CardElevated,
    onPrimaryContainer = GoldPrimary,
    secondary = SuccessEmerald,
    onSecondary = BgPrimary,
    secondaryContainer = SuccessSoft,
    onSecondaryContainer = SuccessEmerald,
    tertiary = GoldPrimary,
    onTertiary = GoldDarkInk,
    background = BgPrimary,
    onBackground = TextPrimary,
    surface = CardSurface,
    onSurface = TextPrimary,
    surfaceVariant = CardElevated,
    onSurfaceVariant = TextMuted,
    outline = BorderGold,
    outlineVariant = SubtleDivider,
    error = DangerCoral,
    onError = TextPrimary,
    errorContainer = DangerSoft,
    onErrorContainer = DangerCoral
)

private val StoreShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun AsifWanStoreTheme(
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = StoreDarkColorScheme,
            typography = AppTypography,
            shapes = StoreShapes,
            content = content
        )
    }
}
