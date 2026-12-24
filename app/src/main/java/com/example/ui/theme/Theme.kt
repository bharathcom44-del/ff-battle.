package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val FFBattleColorScheme = darkColorScheme(
    primary = NeonMint,
    onPrimary = OnNeonMint,
    primaryContainer = NeonMintDark,
    onPrimaryContainer = NeonMint,
    secondary = ElectricIndigo,
    onSecondary = OnElectricIndigo,
    secondaryContainer = ElectricIndigoDark,
    onSecondaryContainer = TextPrimary,
    tertiary = CoralFlame,
    onTertiary = OnCoralFlame,
    tertiaryContainer = CoralFlameDark,
    onTertiaryContainer = CoralFlame,
    background = ArenaBackground,
    onBackground = TextPrimary,
    surface = ArenaSurface,
    onSurface = TextPrimary,
    surfaceVariant = ArenaSurfaceContainer,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ArenaSurfaceLowest,
    surfaceContainerLow = ArenaSurface,
    surfaceContainer = ArenaSurfaceContainer,
    surfaceContainerHigh = ArenaSurfaceHigh,
    surfaceContainerHighest = ArenaSurfaceHighest,
    outline = ArenaBorder,
    outlineVariant = ArenaSurfaceHigh,
    error = CoralFlame,
    onError = OnCoralFlame,
    errorContainer = CoralFlameDark,
    onErrorContainer = TextPrimary,
)

private val FFBattleShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun FFBattleTheme(content: @Composable () -> Unit) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = false
                isAppearanceLightNavigationBars = false
            }
        }
    }

    MaterialTheme(
        colorScheme = FFBattleColorScheme,
        typography = Typography,
        shapes = FFBattleShapes,
        content = content,
    )
}
