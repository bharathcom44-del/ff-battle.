package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CoralFlame
import com.example.ui.theme.CyberGold
import com.example.ui.theme.ElectricIndigo
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NeonMint
import com.example.ui.theme.SkyCyan
import com.example.ui.theme.TextPrimary
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private enum class ConfettiShape { RIBBON, CIRCLE, DIAMOND }

private class ConfettiParticle(
    var x: Float,       // normalized 0..1 initially, then scaled
    var y: Float,
    var vx: Float,
    var vy: Float,
    val widthDp: Float,
    val heightDp: Float,
    var rotation: Float,
    val rotationSpeed: Float,
    val phase: Float,
    val flutterSpeed: Float,
    val color: Color,
    val shape: ConfettiShape,
)

@Composable
fun ConfettiCelebrationOverlay(
    triggerId: Int,
    rewardTitle: String,
    coinsAmount: Long,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var active by remember { mutableStateOf(false) }
    var bannerVisible by remember { mutableStateOf(false) }
    var frameTick by remember { mutableFloatStateOf(0f) }
    val particles = remember { mutableListOf<ConfettiParticle>() }
    var elapsedSec by remember { mutableFloatStateOf(0f) }

    val palette = remember {
        listOf(CyberGold, NeonMint, CoralFlame, ElectricIndigo, SkyCyan, Color.White)
    }

    LaunchedEffect(triggerId) {
        if (triggerId <= 0) return@LaunchedEffect
        val rng = Random(System.nanoTime())
        particles.clear()

        // Left & right cannon bursts + top shower
        repeat(100) { i ->
            val group = i % 3
            val (startX, startY, vx, vy) = when (group) {
                0 -> {
                    val angle = -rng.nextFloat() * 0.95f - 0.35f
                    val speed = 0.55f + rng.nextFloat() * 0.65f
                    listOf(0.08f, 0.72f, cos(angle) * speed * 0.8f, sin(angle) * speed * 1.45f)
                }
                1 -> {
                    val angle = -PI.toFloat() + rng.nextFloat() * 0.95f + 0.35f
                    val speed = 0.55f + rng.nextFloat() * 0.65f
                    listOf(0.92f, 0.72f, cos(angle) * speed * 0.8f, sin(angle) * speed * 1.45f)
                }
                else -> {
                    listOf(
                        rng.nextFloat(),
                        -0.06f - rng.nextFloat() * 0.25f,
                        (rng.nextFloat() - 0.5f) * 0.22f,
                        0.12f + rng.nextFloat() * 0.28f,
                    )
                }
            }
            particles.add(
                ConfettiParticle(
                    x = startX,
                    y = startY,
                    vx = vx,
                    vy = vy,
                    widthDp = 6f + rng.nextFloat() * 7f,
                    heightDp = 10f + rng.nextFloat() * 10f,
                    rotation = rng.nextFloat() * 360f,
                    rotationSpeed = (rng.nextFloat() - 0.5f) * 420f,
                    phase = rng.nextFloat() * 6.28f,
                    flutterSpeed = 4f + rng.nextFloat() * 6f,
                    color = palette[rng.nextInt(palette.size)],
                    shape = ConfettiShape.entries[rng.nextInt(ConfettiShape.entries.size)],
                )
            )
        }

        active = true
        bannerVisible = true
        elapsedSec = 0f

        var lastNanos = 0L
        val totalDuration = 3.2f
        while (elapsedSec < totalDuration) {
            withFrameNanos { nanos ->
                val dt = if (lastNanos == 0L) 0.016f else ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastNanos = nanos
                elapsedSec += dt
                if (elapsedSec > 2.0f && bannerVisible) {
                    bannerVisible = false
                }
                for (p in particles) {
                    p.vy += 1.05f * dt // gravity
                    p.vx *= (1f - 0.7f * dt) // air drag
                    p.x += (p.vx + sin(elapsedSec * p.flutterSpeed + p.phase) * 0.08f) * dt
                    p.y += p.vy * dt
                    p.rotation += p.rotationSpeed * dt
                }
                frameTick = elapsedSec
            }
        }

        bannerVisible = false
        active = false
        particles.clear()
        onFinished()
    }

    if (!active && !bannerVisible) return

    Box(modifier = modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Read frameTick so Canvas invalidates each animation frame
            val fadeProgress = ((frameTick - 2.1f) / 1.1f).coerceIn(0f, 1f)
            val globalAlpha = (1f - fadeProgress).coerceIn(0f, 1f)
            val w = size.width
            val h = size.height
            val densityScale = density

            for (p in particles) {
                val px = p.x * w
                val py = p.y * h
                if (py > h + 40f) continue
                val tumble = (0.35f + 0.65f * kotlin.math.abs(cos(frameTick * p.flutterSpeed + p.phase)))
                val pw = p.widthDp * densityScale
                val ph = p.heightDp * densityScale * tumble
                val color = p.color.copy(alpha = globalAlpha)

                rotate(degrees = p.rotation, pivot = Offset(px, py)) {
                    when (p.shape) {
                        ConfettiShape.RIBBON -> {
                            drawRoundRect(
                                color = color,
                                topLeft = Offset(px - pw / 2f, py - ph / 2f),
                                size = Size(pw, ph),
                                cornerRadius = CornerRadius(2f * densityScale, 2f * densityScale),
                            )
                        }
                        ConfettiShape.CIRCLE -> {
                            drawCircle(
                                color = color,
                                radius = (pw * 0.45f).coerceAtLeast(3f),
                                center = Offset(px, py),
                            )
                        }
                        ConfettiShape.DIAMOND -> {
                            val halfW = pw * 0.55f
                            val halfH = ph * 0.65f
                            val path = Path().apply {
                                moveTo(px, py - halfH)
                                lineTo(px + halfW, py)
                                lineTo(px, py + halfH)
                                lineTo(px - halfW, py)
                                close()
                            }
                            drawPath(path, color = color)
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = bannerVisible,
            enter = scaleIn(
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow)
            ) + fadeIn(),
            exit = scaleOut(targetScale = 0.85f) + fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 84.dp, start = 24.dp, end = 24.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(
                    1.5.dp,
                    Brush.linearGradient(listOf(CyberGold, NeonMint, ElectricIndigo)),
                ),
                shadowElevation = 12.dp,
            ) {
                Row(
                    modifier = Modifier
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF1F1A3A), Color(0xFF102A28), Color(0xFF281A22))
                            )
                        )
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = null,
                        tint = CyberGold,
                        modifier = Modifier.size(30.dp),
                    )
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = NeonMint,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = rewardTitle.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = NeonMint,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Text(
                            text = "+$coinsAmount COINS!",
                            fontFamily = MonoFontFamily,
                            style = MaterialTheme.typography.headlineMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}
