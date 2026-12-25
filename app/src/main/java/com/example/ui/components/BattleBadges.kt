package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.BattleAmber
import com.example.ui.theme.CoralFlame
import com.example.ui.theme.CyberGold
import com.example.ui.theme.ElectricIndigo
import com.example.ui.theme.NeonMint
import com.example.ui.theme.SkyCyan
import com.example.ui.theme.TextSecondary

/**
 * Custom esports flame crown emblem (Booyah / champion badge).
 */
@Composable
fun BooyahCrownBadge(
    modifier: Modifier = Modifier,
    size: Dp = 28.dp,
    primaryColor: Color = CyberGold,
    accentColor: Color = BattleAmber,
) {
    Canvas(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = "Champion crown badge" }
    ) {
        val w = this.size.width
        val h = this.size.height
        val crownPath = Path().apply {
            moveTo(w * 0.12f, h * 0.78f)
            lineTo(w * 0.08f, h * 0.34f)
            lineTo(w * 0.32f, h * 0.54f)
            lineTo(w * 0.50f, h * 0.16f)
            lineTo(w * 0.68f, h * 0.54f)
            lineTo(w * 0.92f, h * 0.34f)
            lineTo(w * 0.88f, h * 0.78f)
            close()
        }
        drawPath(
            path = crownPath,
            brush = Brush.verticalGradient(listOf(primaryColor, accentColor)),
        )
        drawPath(
            path = crownPath,
            color = Color.White.copy(alpha = 0.55f),
            style = Stroke(width = w * 0.045f, join = StrokeJoin.Round),
        )
        // Base band
        drawRoundRect(
            color = primaryColor,
            topLeft = Offset(w * 0.14f, h * 0.80f),
            size = Size(w * 0.72f, h * 0.11f),
            cornerRadius = CornerRadius(w * 0.04f, w * 0.04f),
        )
        // Gem accents
        drawCircle(color = Color.White, radius = w * 0.055f, center = Offset(w * 0.50f, h * 0.17f))
        drawCircle(color = CoralFlame, radius = w * 0.045f, center = Offset(w * 0.50f, h * 0.61f))
    }
}

/**
 * Custom tactical kill reticle badge for eliminations counters.
 */
@Composable
fun KillReticleBadge(
    modifier: Modifier = Modifier,
    size: Dp = 20.dp,
    tint: Color = CoralFlame,
) {
    Canvas(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = "Eliminations reticle icon" }
    ) {
        val w = this.size.width
        val c = Offset(w / 2f, w / 2f)
        val r = w * 0.33f
        val stroke = w * 0.095f
        drawCircle(color = tint, radius = r, center = c, style = Stroke(width = stroke))
        drawCircle(color = tint, radius = w * 0.09f, center = c)
        // Crosshair ticks
        drawLine(tint, Offset(w / 2f, w * 0.05f), Offset(w / 2f, w * 0.24f), stroke, StrokeCap.Round)
        drawLine(tint, Offset(w / 2f, w * 0.76f), Offset(w / 2f, w * 0.95f), stroke, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.05f, w / 2f), Offset(w * 0.24f, w / 2f), stroke, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.76f, w / 2f), Offset(w * 0.95f, w / 2f), stroke, StrokeCap.Round)
    }
}

/**
 * Custom animated live radar pulse dot for ongoing custom rooms.
 */
@Composable
fun LiveRadarPulseBadge(
    modifier: Modifier = Modifier,
    size: Dp = 18.dp,
    color: Color = CoralFlame,
) {
    val transition = rememberInfiniteTransition(label = "radar_pulse")
    val ringScale by transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1050, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "radar_ring_scale",
    )
    val ringAlpha by transition.animateFloat(
        initialValue = 0.85f,
        targetValue = 0.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1050, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "radar_ring_alpha",
    )
    Canvas(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = "Live match indicator" }
    ) {
        val c = Offset(this.size.width / 2f, this.size.height / 2f)
        val maxR = this.size.minDimension / 2f
        drawCircle(
            color = color.copy(alpha = ringAlpha),
            radius = maxR * ringScale,
            center = c,
        )
        drawCircle(
            color = color,
            radius = maxR * 0.42f,
            center = c,
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.75f),
            radius = maxR * 0.16f,
            center = Offset(c.x - maxR * 0.08f, c.y - maxR * 0.08f),
        )
    }
}

/**
 * Custom polygonal rank tier shield badge (#1 Gold, #2 Silver/Cyan, #3 Bronze/Amber, others Indigo).
 */
@Composable
fun RankTierShieldBadge(
    rank: Int,
    modifier: Modifier = Modifier,
    size: Dp = 32.dp,
) {
    val (topColor, bottomColor) = when (rank) {
        1 -> CyberGold to BattleAmber
        2 -> SkyCyan to ElectricIndigo
        3 -> BattleAmber to CoralFlame
        else -> ElectricIndigo to NeonMint.copy(alpha = 0.7f)
    }
    Canvas(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = "Rank $rank tier badge" }
    ) {
        val w = this.size.width
        val h = this.size.height
        val shield = Path().apply {
            moveTo(w * 0.50f, h * 0.06f)
            lineTo(w * 0.90f, h * 0.24f)
            lineTo(w * 0.84f, h * 0.68f)
            lineTo(w * 0.50f, h * 0.94f)
            lineTo(w * 0.16f, h * 0.68f)
            lineTo(w * 0.10f, h * 0.24f)
            close()
        }
        drawPath(
            path = shield,
            brush = Brush.verticalGradient(listOf(topColor, bottomColor)),
        )
        drawPath(
            path = shield,
            color = Color.White.copy(alpha = 0.45f),
            style = Stroke(width = w * 0.045f, join = StrokeJoin.Round),
        )
    }
}

/**
 * Custom Squad/Duo/Solo wing emblem icon.
 */
@Composable
fun SquadModeEmblem(
    format: String,
    modifier: Modifier = Modifier,
    size: Dp = 20.dp,
    tint: Color = NeonMint,
) {
    val pipCount = when {
        format.equals("SOLO", ignoreCase = true) -> 1
        format.equals("DUO", ignoreCase = true) -> 2
        else -> 3
    }
    val secondaryTint = if (pipCount == 1) tint else TextSecondary.copy(alpha = 0.55f)
    Canvas(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = "$format format emblem" }
    ) {
        val w = this.size.width
        val h = this.size.height
        val diamond = Path().apply {
            moveTo(w * 0.5f, h * 0.08f)
            lineTo(w * 0.90f, h * 0.50f)
            lineTo(w * 0.5f, h * 0.92f)
            lineTo(w * 0.10f, h * 0.50f)
            close()
        }
        drawPath(
            path = diamond,
            color = tint.copy(alpha = 0.20f),
        )
        drawPath(
            path = diamond,
            color = tint,
            style = Stroke(width = w * 0.07f, join = StrokeJoin.Round),
        )
        when (pipCount) {
            1 -> drawCircle(tint, w * 0.13f, Offset(w * 0.5f, h * 0.5f))
            2 -> {
                drawCircle(tint, w * 0.10f, Offset(w * 0.36f, h * 0.5f))
                drawCircle(tint, w * 0.10f, Offset(w * 0.64f, h * 0.5f))
            }
            else -> {
                drawCircle(tint, w * 0.09f, Offset(w * 0.5f, h * 0.35f))
                drawCircle(secondaryTint, w * 0.085f, Offset(w * 0.35f, h * 0.60f))
                drawCircle(tint, w * 0.085f, Offset(w * 0.65f, h * 0.60f))
            }
        }
    }
}

/**
 * Custom flame emblem for hot/featured tournaments.
 */
@Composable
fun BattleFlameBadge(
    modifier: Modifier = Modifier,
    size: Dp = 20.dp,
    startColor: Color = CyberGold,
    endColor: Color = CoralFlame,
) {
    Canvas(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = "Battle flame emblem" }
    ) {
        val w = this.size.width
        val h = this.size.height
        val flame = Path().apply {
            moveTo(w * 0.50f, h * 0.08f)
            cubicTo(w * 0.80f, h * 0.36f, w * 0.88f, h * 0.66f, w * 0.50f, h * 0.92f)
            cubicTo(w * 0.12f, h * 0.66f, w * 0.20f, h * 0.36f, w * 0.50f, h * 0.08f)
            close()
        }
        drawPath(
            path = flame,
            brush = Brush.verticalGradient(listOf(startColor, endColor)),
        )
        val inner = Path().apply {
            moveTo(w * 0.50f, h * 0.38f)
            cubicTo(w * 0.64f, h * 0.55f, w * 0.66f, h * 0.72f, w * 0.50f, h * 0.84f)
            cubicTo(w * 0.34f, h * 0.72f, w * 0.36f, h * 0.55f, w * 0.50f, h * 0.38f)
            close()
        }
        drawPath(path = inner, color = Color.White.copy(alpha = 0.75f))
    }
}
