package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.Mascot
import com.example.ui.theme.JoyYellow
import com.example.ui.theme.PrimarySun
import com.example.ui.theme.SecondarySky
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun MascotWidget(
    mascot: Mascot,
    speechText: String,
    modifier: Modifier = Modifier,
    onMascotClick: (() -> Unit)? = null
) {
    val jumpOffset = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()

    // Gentle breathing scale animation
    val breathScale = remember { Animatable(1f) }
    LaunchedEffect(Unit) {
        breathScale.animateTo(
            targetValue = 1.05f,
            animationSpec = infiniteRepeatable(
                animation = tween(1200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            )
        )
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Mascot Avatar with equipped hat and accessories
        Box(
            modifier = Modifier
                .size(76.dp)
                .offset { IntOffset(0, jumpOffset.value.roundToInt()) }
                .scale(breathScale.value)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    scope.launch {
                        jumpOffset.animateTo(-24f, tween(150))
                        jumpOffset.animateTo(0f, tween(180))
                    }
                    onMascotClick?.invoke()
                }
                .testTag("mascot_avatar"),
            contentAlignment = Alignment.Center
        ) {
            // Mascot circular glowing background
            Box(
                modifier = Modifier
                    .size(68.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(JoyYellow, PrimarySun)
                        )
                    )
                    .border(3.dp, Color.White, CircleShape)
                    .shadow(4.dp, CircleShape)
            )

            // Mascot Emoji Character
            Text(
                text = mascot.species.avatarEmoji,
                fontSize = 42.sp,
                modifier = Modifier.offset(y = 2.dp)
            )

            // Equipped Aura overlay
            mascot.equippedAura?.let { aura ->
                val auraEmoji = when {
                    aura.contains("光环") -> "💫"
                    aura.contains("斗篷") || aura.contains("披风") -> "🌌"
                    aura.contains("徽") || aura.contains("勋") -> "✨"
                    else -> "✨"
                }
                Text(
                    text = auraEmoji,
                    fontSize = 22.sp,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .offset(x = (-4).dp, y = (-4).dp)
                )
            }

            // Equipped Hat overlay
            mascot.equippedHat?.let { hat ->
                val hatEmoji = when {
                    hat.contains("桂冠") -> "🌿"
                    hat.contains("状元") -> "🎓"
                    hat.contains("巫师") -> "🧙"
                    hat.contains("平顶") -> "🎩"
                    hat.contains("皇冠") || hat.contains("冠") -> "👑"
                    else -> "🎓"
                }
                Text(
                    text = hatEmoji,
                    fontSize = 24.sp,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .offset(y = (-14).dp)
                )
            }

            // Equipped Prop overlay
            mascot.equippedProp?.let { prop ->
                val propEmoji = when {
                    prop.contains("权杖") -> "🪄"
                    prop.contains("羽毛") -> "🪶"
                    prop.contains("放大镜") -> "🔍"
                    prop.contains("魔杖") -> "🪄"
                    prop.contains("尺") -> "📐"
                    prop.contains("指南针") -> "🧭"
                    else -> "⭐"
                }
                Text(
                    text = propEmoji,
                    fontSize = 20.sp,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = 4.dp, y = 4.dp)
                )
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        // Speech Bubble & Level Status
        Column(modifier = Modifier.weight(1f)) {
            // Speech Bubble Card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.White,
                shadowElevation = 3.dp,
                border = androidx.compose.foundation.BorderStroke(1.5.dp, PrimarySun.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "${mascot.species.mascotName}（${mascot.levelTitle}）",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = PrimarySun
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(SecondarySky.copy(alpha = 0.15f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "Lv.${mascot.level}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = SecondarySky
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = speechText,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        lineHeight = 18.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Exp Progress Bar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 4.dp)
            ) {
                Text(
                    text = "成长值",
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.width(6.dp))
                LinearProgressIndicator(
                    progress = { (mascot.exp.toFloat() / mascot.maxExp.toFloat()).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .weight(1f)
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = PrimarySun,
                    trackColor = PrimarySun.copy(alpha = 0.2f)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "${mascot.exp}/${mascot.maxExp}",
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
