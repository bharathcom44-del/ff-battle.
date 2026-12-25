package com.example.ui.theme

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Extra Free Fire–inspired neon battle stops (kept strictly inside ui.theme)
val BattleAmber = Color(0xFFFF6B00)
val BattleMagenta = Color(0xFFFF2E88)
val BattleViolet = Color(0xFF8B5CF6)
val BattleTeal = Color(0xFF00F5D4)
val ObsidianDeep = Color(0xFF0B0E18)
val ObsidianEmber = Color(0xFF281224)
val ObsidianPulse = Color(0xFF10242A)

/**
 * Reusable Free Fire–inspired neon battle gradient brushes and animated shimmer helpers.
 */
object BattleGradients {

    val HeroOverlayBrush: Brush = Brush.linearGradient(
        colors = listOf(
            ObsidianDeep.copy(alpha = 0.96f),
            ObsidianEmber.copy(alpha = 0.62f),
            ElectricIndigoDark.copy(alpha = 0.35f),
            Color.Transparent,
        ),
        start = Offset(0f, 600f),
        end = Offset(900f, 0f),
    )

    val NeonFireBorderBrush: Brush = Brush.linearGradient(
        colors = listOf(CoralFlame, BattleAmber, CyberGold, NeonMint),
        start = Offset(0f, 0f),
        end = Offset(600f, 200f),
    )

    val LiveRadarCardBrush: Brush = Brush.linearGradient(
        colors = listOf(
            CoralFlameDark.copy(alpha = 0.85f),
            ArenaSurfaceContainer,
            ObsidianDeep,
        ),
        start = Offset(0f, 0f),
        end = Offset(750f, 220f),
    )

    val ChampionGoldBrush: Brush = Brush.linearGradient(
        colors = listOf(
            CyberGoldDark.copy(alpha = 0.9f),
            ArenaSurfaceContainer,
            ObsidianEmber.copy(alpha = 0.65f),
        ),
        start = Offset(0f, 0f),
        end = Offset(700f, 240f),
    )

    val CyberSurfaceBrush: Brush = Brush.linearGradient(
        colors = listOf(
            ElectricIndigoDark.copy(alpha = 0.65f),
            ArenaSurfaceContainer,
            ObsidianPulse.copy(alpha = 0.55f),
        ),
        start = Offset(0f, 0f),
        end = Offset(680f, 260f),
    )

    val MintButtonBrush: Brush = Brush.horizontalGradient(
        colors = listOf(NeonMint, BattleTeal),
    )

    val FireButtonBrush: Brush = Brush.horizontalGradient(
        colors = listOf(CoralFlame, BattleAmber),
    )

    val CalendarHeaderBrush: Brush = Brush.linearGradient(
        colors = listOf(
            ElectricIndigoDark.copy(alpha = 0.88f),
            ObsidianEmber.copy(alpha = 0.72f),
            ArenaSurface,
        ),
        start = Offset(0f, 0f),
        end = Offset(800f, 300f),
    )

    val SpectatorHeaderBrush: Brush = Brush.linearGradient(
        colors = listOf(
            CoralFlameDark.copy(alpha = 0.88f),
            ArenaSurface,
            ObsidianPulse.copy(alpha = 0.75f),
        ),
        start = Offset(0f, 0f),
        end = Offset(850f, 280f),
    )

    @Composable
    fun rememberAnimatedNeonBorderBrush(
        colors: List<Color> = listOf(NeonMint, ElectricIndigo, CoralFlame, CyberGold, NeonMint),
        durationMs: Int = 3600,
    ): Brush {
        val transition = rememberInfiniteTransition(label = "neon_border")
        val shift by transition.animateFloat(
            initialValue = 0f,
            targetValue = 900f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = durationMs, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "neon_border_shift",
        )
        return Brush.linearGradient(
            colors = colors,
            start = Offset(shift, 0f),
            end = Offset(shift + 520f, 220f),
        )
    }

    @Composable
    fun rememberLivePulseAlpha(): Float {
        val transition = rememberInfiniteTransition(label = "live_pulse")
        val alpha by transition.animateFloat(
            initialValue = 0.35f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 850, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "live_pulse_alpha",
        )
        return alpha
    }
}
