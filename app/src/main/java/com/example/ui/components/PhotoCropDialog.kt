package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.Matrix
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.PrimarySun
import kotlin.math.hypot

data class NormalizedCropRect(
    val left: Float = 0.06f,
    val top: Float = 0.14f,
    val right: Float = 0.94f,
    val bottom: Float = 0.86f
)

object BitmapCropMath {
    fun clampRect(rect: NormalizedCropRect, minSize: Float = 0.12f): NormalizedCropRect {
        val safeMin = minSize.coerceIn(0.05f, 0.9f)
        val l = rect.left.coerceIn(0f, 1f - safeMin)
        val t = rect.top.coerceIn(0f, 1f - safeMin)
        val r = rect.right.coerceIn(l + safeMin, 1f)
        val b = rect.bottom.coerceIn(t + safeMin, 1f)
        return NormalizedCropRect(left = l, top = t, right = r, bottom = b)
    }

    fun cropBitmap(source: Bitmap, rect: NormalizedCropRect): Bitmap {
        val clamped = clampRect(rect)
        val x = (clamped.left * source.width).toInt().coerceIn(0, (source.width - 1).coerceAtLeast(0))
        val y = (clamped.top * source.height).toInt().coerceIn(0, (source.height - 1).coerceAtLeast(0))
        val w = ((clamped.right - clamped.left) * source.width).toInt()
            .coerceIn(1, (source.width - x).coerceAtLeast(1))
        val h = ((clamped.bottom - clamped.top) * source.height).toInt()
            .coerceIn(1, (source.height - y).coerceAtLeast(1))
        return Bitmap.createBitmap(source, x, y, w, h)
    }

    fun rotateBitmap90(source: Bitmap): Bitmap {
        val matrix = Matrix().apply { postRotate(90f) }
        return Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
    }
}

private enum class CropDragHandle {
    NONE, TOP_LEFT, TOP_RIGHT, BOTTOM_LEFT, BOTTOM_RIGHT, LEFT, RIGHT, TOP, BOTTOM, MOVE
}

private data class FittedImageBounds(
    val left: Float,
    val top: Float,
    val width: Float,
    val height: Float
)

private fun computeFittedImageBounds(boxSize: IntSize, imgW: Int, imgH: Int): FittedImageBounds {
    if (boxSize.width <= 0 || boxSize.height <= 0 || imgW <= 0 || imgH <= 0) {
        return FittedImageBounds(0f, 0f, 1f, 1f)
    }
    val boxW = boxSize.width.toFloat()
    val boxH = boxSize.height.toFloat()
    val scale = minOf(boxW / imgW.toFloat(), boxH / imgH.toFloat())
    val fitW = (imgW * scale).coerceAtLeast(1f)
    val fitH = (imgH * scale).coerceAtLeast(1f)
    val fitLeft = (boxW - fitW) / 2f
    val fitTop = (boxH - fitH) / 2f
    return FittedImageBounds(fitLeft, fitTop, fitW, fitH)
}

@Composable
fun PhotoCropDialog(
    sourceBitmap: Bitmap,
    onConfirmCrop: (Bitmap) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        PhotoCropPanel(
            sourceBitmap = sourceBitmap,
            onConfirmCrop = onConfirmCrop,
            onDismiss = onDismiss
        )
    }
}

@Composable
internal fun PhotoCropPanel(
    sourceBitmap: Bitmap,
    onConfirmCrop: (Bitmap) -> Unit,
    onDismiss: () -> Unit
) {
    var workingBitmap by remember(sourceBitmap) { mutableStateOf(sourceBitmap) }
    var cropRect by remember(sourceBitmap) { mutableStateOf(NormalizedCropRect()) }
    var boxSize by remember { mutableStateOf(IntSize.Zero) }
    var activeHandle by remember { mutableStateOf(CropDragHandle.NONE) }

    val latestBitmap by rememberUpdatedState(workingBitmap)
    val latestBoxSize by rememberUpdatedState(boxSize)
    val handleRadiusPx = with(LocalDensity.current) { 36.dp.toPx() }
    val edgeHitPx = with(LocalDensity.current) { 22.dp.toPx() }

    val clamped = BitmapCropMath.clampRect(cropRect)
    val cropPxW = ((clamped.right - clamped.left) * workingBitmap.width).toInt().coerceAtLeast(1)
    val cropPxH = ((clamped.bottom - clamped.top) * workingBitmap.height).toInt().coerceAtLeast(1)

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color.White,
        shadowElevation = 12.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 18.dp)
            .testTag("photo_crop_dialog")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "✂️ 剪裁错题区域",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = PrimarySun
                    )
                    Text(
                        text = "框选单道题目可大幅提升 AI 识题准确率，去除多余干扰",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = "关闭", tint = Color.Gray)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(380.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF14171F))
                    .onSizeChanged { boxSize = it }
                    .pointerInput(handleRadiusPx, edgeHitPx) {
                        detectDragGestures(
                            onDragStart = { offset ->
                                val b = computeFittedImageBounds(
                                    latestBoxSize,
                                    latestBitmap.width,
                                    latestBitmap.height
                                )
                                val r = BitmapCropMath.clampRect(cropRect)
                                val lPx = b.left + r.left * b.width
                                val tPx = b.top + r.top * b.height
                                val rPx = b.left + r.right * b.width
                                val bPx = b.top + r.bottom * b.height

                                activeHandle = when {
                                    hypot(offset.x - lPx, offset.y - tPx) <= handleRadiusPx -> CropDragHandle.TOP_LEFT
                                    hypot(offset.x - rPx, offset.y - tPx) <= handleRadiusPx -> CropDragHandle.TOP_RIGHT
                                    hypot(offset.x - lPx, offset.y - bPx) <= handleRadiusPx -> CropDragHandle.BOTTOM_LEFT
                                    hypot(offset.x - rPx, offset.y - bPx) <= handleRadiusPx -> CropDragHandle.BOTTOM_RIGHT
                                    kotlin.math.abs(offset.x - lPx) <= edgeHitPx && offset.y in tPx..bPx -> CropDragHandle.LEFT
                                    kotlin.math.abs(offset.x - rPx) <= edgeHitPx && offset.y in tPx..bPx -> CropDragHandle.RIGHT
                                    kotlin.math.abs(offset.y - tPx) <= edgeHitPx && offset.x in lPx..rPx -> CropDragHandle.TOP
                                    kotlin.math.abs(offset.y - bPx) <= edgeHitPx && offset.x in lPx..rPx -> CropDragHandle.BOTTOM
                                    offset.x in lPx..rPx && offset.y in tPx..bPx -> CropDragHandle.MOVE
                                    else -> CropDragHandle.NONE
                                }
                            },
                            onDragEnd = { activeHandle = CropDragHandle.NONE },
                            onDragCancel = { activeHandle = CropDragHandle.NONE },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                val b = computeFittedImageBounds(
                                    latestBoxSize,
                                    latestBitmap.width,
                                    latestBitmap.height
                                )
                                if (b.width <= 1f || b.height <= 1f) return@detectDragGestures
                                val dx = dragAmount.x / b.width
                                val dy = dragAmount.y / b.height
                                val cur = BitmapCropMath.clampRect(cropRect)
                                val minS = 0.12f

                                cropRect = when (activeHandle) {
                                    CropDragHandle.TOP_LEFT -> BitmapCropMath.clampRect(
                                        cur.copy(
                                            left = (cur.left + dx).coerceIn(0f, cur.right - minS),
                                            top = (cur.top + dy).coerceIn(0f, cur.bottom - minS)
                                        ),
                                        minS
                                    )
                                    CropDragHandle.TOP_RIGHT -> BitmapCropMath.clampRect(
                                        cur.copy(
                                            right = (cur.right + dx).coerceIn(cur.left + minS, 1f),
                                            top = (cur.top + dy).coerceIn(0f, cur.bottom - minS)
                                        ),
                                        minS
                                    )
                                    CropDragHandle.BOTTOM_LEFT -> BitmapCropMath.clampRect(
                                        cur.copy(
                                            left = (cur.left + dx).coerceIn(0f, cur.right - minS),
                                            bottom = (cur.bottom + dy).coerceIn(cur.top + minS, 1f)
                                        ),
                                        minS
                                    )
                                    CropDragHandle.BOTTOM_RIGHT -> BitmapCropMath.clampRect(
                                        cur.copy(
                                            right = (cur.right + dx).coerceIn(cur.left + minS, 1f),
                                            bottom = (cur.bottom + dy).coerceIn(cur.top + minS, 1f)
                                        ),
                                        minS
                                    )
                                    CropDragHandle.LEFT -> BitmapCropMath.clampRect(
                                        cur.copy(left = (cur.left + dx).coerceIn(0f, cur.right - minS)),
                                        minS
                                    )
                                    CropDragHandle.RIGHT -> BitmapCropMath.clampRect(
                                        cur.copy(right = (cur.right + dx).coerceIn(cur.left + minS, 1f)),
                                        minS
                                    )
                                    CropDragHandle.TOP -> BitmapCropMath.clampRect(
                                        cur.copy(top = (cur.top + dy).coerceIn(0f, cur.bottom - minS)),
                                        minS
                                    )
                                    CropDragHandle.BOTTOM -> BitmapCropMath.clampRect(
                                        cur.copy(bottom = (cur.bottom + dy).coerceIn(cur.top + minS, 1f)),
                                        minS
                                    )
                                    CropDragHandle.MOVE -> {
                                        val w = cur.right - cur.left
                                        val h = cur.bottom - cur.top
                                        val newL = (cur.left + dx).coerceIn(0f, 1f - w)
                                        val newT = (cur.top + dy).coerceIn(0f, 1f - h)
                                        NormalizedCropRect(newL, newT, newL + w, newT + h)
                                    }
                                    CropDragHandle.NONE -> cur
                                }
                            }
                        )
                    }
            ) {
                Image(
                    bitmap = workingBitmap.asImageBitmap(),
                    contentDescription = "待剪裁错题图片",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )

                Canvas(modifier = Modifier.fillMaxSize()) {
                    val b = computeFittedImageBounds(
                        IntSize(size.width.toInt(), size.height.toInt()),
                        workingBitmap.width,
                        workingBitmap.height
                    )
                    val l = b.left + clamped.left * b.width
                    val t = b.top + clamped.top * b.height
                    val r = b.left + clamped.right * b.width
                    val bt = b.top + clamped.bottom * b.height
                    val w = (r - l).coerceAtLeast(1f)
                    val h = (bt - t).coerceAtLeast(1f)

                    val dimColor = Color.Black.copy(alpha = 0.56f)
                    // Top mask
                    drawRect(dimColor, Offset.Zero, Size(size.width, t.coerceAtLeast(0f)))
                    // Bottom mask
                    drawRect(dimColor, Offset(0f, bt), Size(size.width, (size.height - bt).coerceAtLeast(0f)))
                    // Left mask
                    drawRect(dimColor, Offset(0f, t), Size(l.coerceAtLeast(0f), h))
                    // Right mask
                    drawRect(dimColor, Offset(r, t), Size((size.width - r).coerceAtLeast(0f), h))

                    // Crop frame border
                    drawRect(
                        color = PrimarySun,
                        topLeft = Offset(l, t),
                        size = Size(w, h),
                        style = Stroke(width = 3.dp.toPx())
                    )

                    // 3x3 rule-of-thirds grid lines
                    val gridColor = Color.White.copy(alpha = 0.42f)
                    val gridStroke = 1.dp.toPx()
                    drawLine(gridColor, Offset(l + w / 3f, t), Offset(l + w / 3f, bt), strokeWidth = gridStroke)
                    drawLine(gridColor, Offset(l + 2f * w / 3f, t), Offset(l + 2f * w / 3f, bt), strokeWidth = gridStroke)
                    drawLine(gridColor, Offset(l, t + h / 3f), Offset(r, t + h / 3f), strokeWidth = gridStroke)
                    drawLine(gridColor, Offset(l, t + 2f * h / 3f), Offset(r, t + 2f * h / 3f), strokeWidth = gridStroke)

                    // 4 prominent corner handles
                    val handleRadius = 8.dp.toPx()
                    val corners = listOf(Offset(l, t), Offset(r, t), Offset(l, bt), Offset(r, bt))
                    corners.forEach { center ->
                        drawCircle(color = PrimarySun, radius = handleRadius, center = center)
                        drawCircle(color = Color.White, radius = handleRadius * 0.52f, center = center)
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "剪裁尺寸：$cropPxW × $cropPxH px · 拖动四角或边框可缩放，拖动框内可移动",
                fontSize = 11.sp,
                color = Color.Gray
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        workingBitmap = BitmapCropMath.rotateBitmap90(workingBitmap)
                        cropRect = NormalizedCropRect()
                    },
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                        .testTag("btn_crop_rotate")
                ) {
                    Text("↻ 旋转90°", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = {
                        cropRect = NormalizedCropRect(0f, 0f, 1f, 1f)
                    },
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(0.85f)
                        .height(42.dp)
                        .testTag("btn_crop_reset")
                ) {
                    Text("↺ 全图", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = {
                        onConfirmCrop(BitmapCropMath.cropBitmap(workingBitmap, cropRect))
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimarySun),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1.25f)
                        .height(42.dp)
                        .testTag("btn_crop_confirm")
                ) {
                    Text("✂️ 确认剪裁", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
