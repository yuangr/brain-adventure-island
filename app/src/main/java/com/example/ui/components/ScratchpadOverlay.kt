package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.PrimarySun

private data class InkStroke(
    val points: List<Offset>,
    val color: Color,
    val widthPx: Float
)

/**
 * Translucent full-screen scratchpad overlay for vertical math calculation and rough work.
 */
@Composable
fun ScratchpadOverlay(
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    isSidePane: Boolean = false
) {
    val strokes = remember { mutableStateListOf<InkStroke>() }
    var activePoints by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var drawTick by remember { mutableIntStateOf(0) }

    val inkColors = listOf(Color(0xFF1E293B), Color(0xFF1565C0), Color(0xFFD32F2F))
    var selectedColorIdx by remember { mutableIntStateOf(0) }
    var strokeWidthPx by remember { mutableFloatStateOf(7f) }

    val containerModifier = if (isSidePane) {
        modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(18.dp))
            .border(1.5.dp, PrimarySun.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
            .background(Color(0xF6FFFDF6))
            .testTag("scratchpad_side_pane")
    } else {
        modifier
            .fillMaxSize()
            .background(Color(0xE8FFFDF6))
            .testTag("scratchpad_overlay")
    }

    Box(modifier = containerModifier) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(selectedColorIdx, strokeWidthPx) {
                    detectDragGestures(
                        onDragStart = { start ->
                            activePoints = listOf(start)
                            drawTick++
                        },
                        onDrag = { change, _ ->
                            change.consume()
                            activePoints = activePoints + change.position
                            drawTick++
                        },
                        onDragEnd = {
                            if (activePoints.isNotEmpty()) {
                                strokes.add(
                                    InkStroke(
                                        points = activePoints,
                                        color = inkColors[selectedColorIdx],
                                        widthPx = strokeWidthPx
                                    )
                                )
                            }
                            activePoints = emptyList()
                            drawTick++
                        },
                        onDragCancel = {
                            activePoints = emptyList()
                            drawTick++
                        }
                    )
                }
        ) {
            val gridStep = 48.dp.toPx()
            var x = gridStep
            while (x < size.width) {
                drawLine(Color(0x1890A4AE), Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                x += gridStep
            }
            var y = gridStep
            while (y < size.height) {
                drawLine(Color(0x1890A4AE), Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                y += gridStep
            }

            if (drawTick >= 0) {
                strokes.forEach { st ->
                    drawInkStroke(st.points, st.color, st.widthPx)
                }
                if (activePoints.isNotEmpty()) {
                    drawInkStroke(activePoints, inkColors[selectedColorIdx], strokeWidthPx)
                }
            }
        }

        Surface(
            color = Color.White.copy(alpha = 0.96f),
            shadowElevation = 4.dp,
            border = BorderStroke(1.dp, Color(0xFFE0E0E0)),
            shape = RoundedCornerShape(bottomStart = 18.dp, bottomEnd = 18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (isSidePane) "✏️ 侧边演算草稿纸" else "✏️ 演算草稿纸",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = PrimarySun
                    )
                    Text(
                        text = if (isSidePane) "左侧看题，右侧直接手写竖式" else "可直接在屏幕列竖式计算",
                        fontSize = 10.sp,
                        color = Color.Gray
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    inkColors.forEachIndexed { idx, color ->
                        val isSelected = selectedColorIdx == idx
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(color)
                                .border(
                                    width = if (isSelected) 3.dp else 1.dp,
                                    color = if (isSelected) PrimarySun else Color.LightGray,
                                    shape = CircleShape
                                )
                                .clickable { selectedColorIdx = idx }
                        )
                    }

                    OutlinedButton(
                        onClick = { strokeWidthPx = if (strokeWidthPx < 10f) 12f else 6f },
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(if (strokeWidthPx < 10f) "细笔" else "粗笔", fontSize = 11.sp)
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(horizontal = 16.dp, vertical = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = {
                    if (strokes.isNotEmpty()) strokes.removeAt(strokes.lastIndex)
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text("↩️ 撤销", fontSize = 12.sp)
            }
            OutlinedButton(
                onClick = {
                    strokes.clear()
                    activePoints = emptyList()
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text("🗑️ 清空", fontSize = 12.sp)
            }
            Button(
                onClick = onClose,
                colors = ButtonDefaults.buttonColors(containerColor = PrimarySun),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1.3f)
                    .testTag("btn_close_scratchpad")
            ) {
                Text(if (isSidePane) "收起草稿" else "收起回答题 ✨", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawInkStroke(
    points: List<Offset>,
    color: Color,
    widthPx: Float
) {
    if (points.size == 1) {
        drawCircle(color = color, radius = widthPx / 2f, center = points.first())
        return
    }
    val path = Path().apply {
        moveTo(points.first().x, points.first().y)
        for (i in 1 until points.size) {
            val prev = points[i - 1]
            val curr = points[i]
            quadraticTo(prev.x, prev.y, (prev.x + curr.x) / 2f, (prev.y + curr.y) / 2f)
        }
        lineTo(points.last().x, points.last().y)
    }
    drawPath(
        path = path,
        color = color,
        style = Stroke(width = widthPx, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}
