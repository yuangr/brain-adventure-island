package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class ConfettiParticle(
    val startXRatio: Float,
    val velocityX: Float,
    val initialVy: Float,
    val sizeDp: Float,
    val color: Color,
    val spinFreq: Float
)

@Composable
fun ConfettiOverlay(
    modifier: Modifier = Modifier
) {
    val progress = remember { Animatable(0f) }
    val particles = remember {
        val rng = Random(System.currentTimeMillis())
        val palette = listOf(
            Color(0xFFFFB300),
            Color(0xFF4CAF50),
            Color(0xFF29B6F6),
            Color(0xFFEC407A),
            Color(0xFFAB47BC),
            Color(0xFFFF7043)
        )
        List(42) {
            ConfettiParticle(
                startXRatio = 0.25f + rng.nextFloat() * 0.5f,
                velocityX = (rng.nextFloat() - 0.5f) * 340f,
                initialVy = -180f - rng.nextFloat() * 260f,
                sizeDp = 5f + rng.nextFloat() * 5f,
                color = palette[it % palette.size],
                spinFreq = 4f + rng.nextFloat() * 8f
            )
        }
    }

    LaunchedEffect(Unit) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 2200, easing = LinearEasing)
        )
    }

    val t = progress.value
    if (t >= 0.99f) return

    Canvas(modifier = modifier.fillMaxSize()) {
        val alpha = (1f - t).coerceIn(0f, 1f)
        val gravity = 640f
        val startY = size.height * 0.28f
        particles.forEach { p ->
            val x = size.width * p.startXRatio + p.velocityX * t + sin(t * p.spinFreq) * 14f
            val y = startY + p.initialVy * t + 0.5f * gravity * t * t
            val r = p.sizeDp.dp.toPx() * (0.7f + 0.3f * cos(t * p.spinFreq))
            if (y in -20f..size.height + 20f) {
                drawCircle(
                    color = p.color.copy(alpha = alpha),
                    radius = r.coerceAtLeast(2f),
                    center = Offset(x, y)
                )
            }
        }
    }
}
