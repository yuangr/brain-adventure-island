package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.SubjectStats
import com.example.ui.theme.CorrectGreen
import com.example.ui.theme.JoyYellow
import com.example.ui.theme.PrimarySun
import com.example.ui.theme.SecondarySky

/**
 * Recharts-inspired Donut Progress Gauge for Pass Rate
 */
@Composable
fun RechartsDonutGauge(
    percentage: Float,
    label: String,
    modifier: Modifier = Modifier
) {
    val animatedProgress = remember { Animatable(0f) }

    LaunchedEffect(percentage) {
        animatedProgress.snapTo(0f)
        animatedProgress.animateTo(
            targetValue = (percentage / 100f).coerceIn(0f, 1f),
            animationSpec = tween(durationMillis = 1000, easing = FastOutSlowInEasing)
        )
    }

    Box(
        modifier = modifier
            .size(170.dp)
            .testTag("donut_gauge_chart"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(150.dp)) {
            val strokeWidth = 18.dp.toPx()
            val diameter = size.minDimension - strokeWidth
            val topLeft = Offset(
                (size.width - diameter) / 2f,
                (size.height - diameter) / 2f
            )

            // Background track
            drawArc(
                color = Color(0xFFF1F1F1),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = Size(diameter, diameter),
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )

            // Animated Foreground progress arc
            drawArc(
                brush = Brush.sweepGradient(
                    colors = listOf(JoyYellow, PrimarySun, SecondarySky, JoyYellow)
                ),
                startAngle = -90f,
                sweepAngle = 360f * animatedProgress.value,
                useCenter = false,
                topLeft = topLeft,
                size = Size(diameter, diameter),
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
        }

        // Inner text display
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "${(percentage).toInt()}%",
                fontSize = 28.sp,
                fontWeight = FontWeight.ExtraBold,
                color = PrimarySun
            )
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Recharts-inspired Multi-bar chart comparing Cleared Stages and Total Stars
 */
@Composable
fun RechartsBarChart(
    subjectStatsList: List<SubjectStats>,
    modifier: Modifier = Modifier
) {
    val barAnimation = remember { Animatable(0f) }

    LaunchedEffect(subjectStatsList) {
        barAnimation.snapTo(0f)
        barAnimation.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing)
        )
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFEEEEEE)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("recharts_bar_chart")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Chart Title & Legend
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "📊 各科通关与星数分布",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                // Legend
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(SecondarySky))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = "通关数", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)

                    Spacer(modifier = Modifier.width(10.dp))

                    Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(JoyYellow))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = "星数", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Bars display container
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.Bottom
            ) {
                subjectStatsList.forEach { stat ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(1f)
                    ) {
                        // Value labels above bars
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.Bottom,
                            modifier = Modifier.height(20.dp)
                        ) {
                            Text(
                                text = "${stat.clearedStages}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = SecondarySky
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "${stat.totalStars}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFF57F17)
                            )
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        // Dual Bar Columns
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.Bottom,
                            modifier = Modifier
                                .height(110.dp)
                                .fillMaxWidth()
                        ) {
                            // Bar 1: Cleared stages (out of 5 max)
                            val clearedFraction = (stat.clearedStages.toFloat() / 5f).coerceIn(0f, 1f) * barAnimation.value
                            Box(
                                modifier = Modifier
                                    .width(16.dp)
                                    .fillMaxHeight(clearedFraction.coerceAtLeast(0.04f))
                                    .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(SecondarySky, Color(0xFF81D4FA))
                                        )
                                    )
                            )

                            Spacer(modifier = Modifier.width(6.dp))

                            // Bar 2: Total stars earned (out of 15 max)
                            val starsFraction = (stat.totalStars.toFloat() / 15f).coerceIn(0f, 1f) * barAnimation.value
                            Box(
                                modifier = Modifier
                                    .width(16.dp)
                                    .fillMaxHeight(starsFraction.coerceAtLeast(0.04f))
                                    .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(JoyYellow, PrimarySun)
                                        )
                                    )
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // X-axis label
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(text = stat.subject.iconEmoji, fontSize = 14.sp)
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(
                                text = stat.subject.displayName,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Subtitle note
            Text(
                text = "* 通关数上限为5关，每科满星为15颗星",
                fontSize = 10.sp,
                color = Color.Gray,
                modifier = Modifier.align(Alignment.End)
            )
        }
    }
}

/**
 * Recharts-inspired Star Rating Distribution Breakdown
 */
@Composable
fun RechartsStarDistributionCard(
    threeStars: Int,
    twoStars: Int,
    oneStar: Int,
    totalStages: Int,
    modifier: Modifier = Modifier
) {
    val unCleared = (totalStages - (threeStars + twoStars + oneStar)).coerceAtLeast(0)

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFEEEEEE)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("star_distribution_card")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "⭐ 关卡评级分布",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Stacked Bar Indicator
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(16.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFFEEEEEE))
            ) {
                if (totalStages > 0) {
                    if (threeStars > 0) {
                        Box(
                            modifier = Modifier
                                .weight(threeStars.toFloat())
                                .fillMaxHeight()
                                .background(JoyYellow)
                        )
                    }
                    if (twoStars > 0) {
                        Box(
                            modifier = Modifier
                                .weight(twoStars.toFloat())
                                .fillMaxHeight()
                                .background(PrimarySun)
                        )
                    }
                    if (oneStar > 0) {
                        Box(
                            modifier = Modifier
                                .weight(oneStar.toFloat())
                                .fillMaxHeight()
                                .background(SecondarySky)
                        )
                    }
                    if (unCleared > 0) {
                        Box(
                            modifier = Modifier
                                .weight(unCleared.toFloat())
                                .fillMaxHeight()
                                .background(Color(0xFFE0E0E0))
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Badges row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                StarCountItem("⭐⭐⭐ 满星", threeStars, JoyYellow)
                StarCountItem("⭐⭐ 二星", twoStars, PrimarySun)
                StarCountItem("⭐ 一星", oneStar, SecondarySky)
                StarCountItem("🔒 待通关", unCleared, Color.Gray)
            }
        }
    }
}

@Composable
private fun StarCountItem(label: String, count: Int, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
            Spacer(modifier = Modifier.width(4.dp))
            Text(text = label, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(
            text = "$count 关",
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
