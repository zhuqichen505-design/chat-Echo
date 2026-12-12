package com.aiassistant.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.graphics.luminance
import com.aiassistant.ui.theme.EchoTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

enum class CropShapeMode {
    CIRCLE,
    RECTANGLE
}

@Composable
fun ImageCropEditDialog(
    imageUri: Uri,
    shapeMode: CropShapeMode = CropShapeMode.CIRCLE,
    title: String = if (shapeMode == CropShapeMode.CIRCLE) "裁剪与编辑头像" else "裁剪与编辑壁纸",
    onDismiss: () -> Unit,
    onConfirm: (Bitmap) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var sourceBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var isApplying by remember { mutableStateOf(false) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }

    var scale by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }
    var rotationDegrees by remember { mutableFloatStateOf(0f) }
    var isFlippedH by remember { mutableStateOf(false) }
    var isFlippedV by remember { mutableStateOf(false) }

    LaunchedEffect(imageUri) {
        isLoading = true
        loadError = null
        val decoded = withContext(Dispatchers.IO) {
            try {
                context.contentResolver.openInputStream(imageUri)?.use { stream ->
                    val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeStream(stream, null, options)
                    val maxDim = max(options.outWidth, options.outHeight)
                    if (maxDim <= 0) return@withContext null
                    var sampleSize = 1
                    while (maxDim / sampleSize > 2048) {
                        sampleSize *= 2
                    }
                    context.contentResolver.openInputStream(imageUri)?.use { s2 ->
                        val loadOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                        BitmapFactory.decodeStream(s2, null, loadOptions)
                    }
                }
            } catch (_: Exception) {
                null
            }
        }
        sourceBitmap = decoded
        if (decoded == null) {
            loadError = "无法读取该图片，请更换其他图片重试"
        }
        isLoading = false
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            shape = EchoTokens.Radius.shapeXl,
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
            tonalElevation = 0.dp,
            shadowElevation = EchoTokens.Elevation.overlay(isDark).elevation
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // 顶部标题与关闭
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = onDismiss, enabled = !isApplying) {
                        Icon(Icons.Default.Close, contentDescription = "取消")
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // 中间手势画布与裁剪框
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        isLoading -> {
                            CircularProgressIndicator(modifier = Modifier.size(36.dp))
                        }
                        sourceBitmap == null -> {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Default.BrokenImage,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(40.dp)
                                )
                                Text(
                                    text = loadError ?: "图片加载失败",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        else -> {
                            val bmp = sourceBitmap!!
                            val imageBitmap = remember(bmp) { bmp.asImageBitmap() }

                            Canvas(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .onSizeChanged { canvasSize = it }
                                    .pointerInput(Unit) {
                                        detectTransformGestures { _, pan, zoom, _ ->
                                            scale = (scale * zoom).coerceIn(0.5f, 5.0f)
                                            offsetX += pan.x
                                            offsetY += pan.y
                                        }
                                    }
                            ) {
                                val canvasWidth = size.width
                                val canvasHeight = size.height
                                val cropRadius = min(canvasWidth, canvasHeight) * 0.38f
                                val cropHalfW = cropRadius
                                val cropHalfH = if (shapeMode == CropShapeMode.CIRCLE) cropRadius else cropRadius * 0.75f
                                val cropCenter = Offset(canvasWidth / 2f, canvasHeight / 2f)

                                val fitScale = max(
                                    (cropHalfW * 2f) / bmp.width.coerceAtLeast(1),
                                    (cropHalfH * 2f) / bmp.height.coerceAtLeast(1)
                                )
                                val effectiveScale = fitScale * scale
                                val drawW = (bmp.width * effectiveScale).roundToInt().coerceAtLeast(1)
                                val drawH = (bmp.height * effectiveScale).roundToInt().coerceAtLeast(1)

                                // 实时应用平移、缩放、旋转与镜像翻转，所见即所得
                                withTransform({
                                    translate(left = offsetX, top = offsetY)
                                    rotate(degrees = rotationDegrees, pivot = cropCenter)
                                    scale(
                                        scaleX = if (isFlippedH) -1f else 1f,
                                        scaleY = if (isFlippedV) -1f else 1f,
                                        pivot = cropCenter
                                    )
                                }) {
                                    drawImage(
                                        image = imageBitmap,
                                        dstOffset = androidx.compose.ui.unit.IntOffset(
                                            x = ((canvasWidth - drawW) / 2f).roundToInt(),
                                            y = ((canvasHeight - drawH) / 2f).roundToInt()
                                        ),
                                        dstSize = IntSize(width = drawW, height = drawH)
                                    )
                                }

                                // 蒙版阴影层与取景框
                                val cropRect = Rect(
                                    left = cropCenter.x - cropHalfW,
                                    top = cropCenter.y - cropHalfH,
                                    right = cropCenter.x + cropHalfW,
                                    bottom = cropCenter.y + cropHalfH
                                )

                                val path = Path().apply {
                                    addRect(Rect(0f, 0f, canvasWidth, canvasHeight))
                                    if (shapeMode == CropShapeMode.CIRCLE) {
                                        addOval(cropRect)
                                    } else {
                                        addRoundRect(androidx.compose.ui.geometry.RoundRect(cropRect, androidx.compose.ui.geometry.CornerRadius(24f, 24f)))
                                    }
                                    fillType = PathFillType.EvenOdd
                                }
                                drawPath(path, color = Color.Black.copy(alpha = 0.65f))

                                // 取景框边框
                                if (shapeMode == CropShapeMode.CIRCLE) {
                                    drawCircle(
                                        color = Color.White,
                                        radius = cropRadius,
                                        center = cropCenter,
                                        style = Stroke(width = 2.dp.toPx())
                                    )
                                } else {
                                    drawRoundRect(
                                        color = Color.White,
                                        topLeft = cropRect.topLeft,
                                        size = cropRect.size,
                                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(24f, 24f),
                                        style = Stroke(width = 2.dp.toPx())
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // 缩放滑块
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.ZoomOut, contentDescription = null, modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Slider(
                        value = scale,
                        onValueChange = { scale = it },
                        valueRange = 0.5f..5.0f,
                        enabled = sourceBitmap != null && !isApplying,
                        modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
                    )
                    Icon(Icons.Default.ZoomIn, contentDescription = null, modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }

                // 变换工具栏：旋转、水平翻转、垂直翻转、重置
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { rotationDegrees = (rotationDegrees + 90f) % 360f },
                        enabled = sourceBitmap != null && !isApplying
                    ) {
                        Icon(Icons.Default.RotateRight, contentDescription = "顺时针旋转90°")
                    }
                    IconButton(
                        onClick = { isFlippedH = !isFlippedH },
                        enabled = sourceBitmap != null && !isApplying
                    ) {
                        Icon(Icons.Default.Flip, contentDescription = "水平翻转")
                    }
                    IconButton(
                        onClick = { isFlippedV = !isFlippedV },
                        enabled = sourceBitmap != null && !isApplying
                    ) {
                        Icon(Icons.Default.SwapVert, contentDescription = "垂直翻转")
                    }
                    IconButton(
                        onClick = {
                            scale = 1f
                            offsetX = 0f
                            offsetY = 0f
                            rotationDegrees = 0f
                            isFlippedH = false
                            isFlippedV = false
                        },
                        enabled = sourceBitmap != null && !isApplying
                    ) {
                        Icon(Icons.Default.RestartAlt, contentDescription = "重置")
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // 操作按钮
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss, enabled = !isApplying) {
                        Text("取消")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val bmp = sourceBitmap ?: return@Button
                            if (isApplying) return@Button
                            isApplying = true
                            val capturedScale = scale
                            val capturedOffsetX = offsetX
                            val capturedOffsetY = offsetY
                            val capturedRot = rotationDegrees
                            val capturedFlipH = isFlippedH
                            val capturedFlipV = isFlippedV
                            val capturedCanvas = canvasSize
                            scope.launch {
                                val cropped = withContext(Dispatchers.IO) {
                                    renderCroppedBitmap(
                                        source = bmp,
                                        shapeMode = shapeMode,
                                        canvasSize = capturedCanvas,
                                        scale = capturedScale,
                                        offsetX = capturedOffsetX,
                                        offsetY = capturedOffsetY,
                                        rotationDegrees = capturedRot,
                                        isFlippedH = capturedFlipH,
                                        isFlippedV = capturedFlipV
                                    )
                                }
                                isApplying = false
                                onConfirm(cropped)
                            }
                        },
                        shape = RoundedCornerShape(999.dp),
                        enabled = sourceBitmap != null && !isApplying
                    ) {
                        Text(if (isApplying) "处理中..." else "确定并应用")
                    }
                }
            }
        }
    }
}

private fun renderCroppedBitmap(
    source: Bitmap,
    shapeMode: CropShapeMode,
    canvasSize: IntSize,
    scale: Float,
    offsetX: Float,
    offsetY: Float,
    rotationDegrees: Float,
    isFlippedH: Boolean,
    isFlippedV: Boolean
): Bitmap {
    val outWidth = if (shapeMode == CropShapeMode.CIRCLE) 512 else 1080
    val outHeight = if (shapeMode == CropShapeMode.CIRCLE) 512 else 810 // 与 4:3 取景框一致
    val outBitmap = Bitmap.createBitmap(outWidth, outHeight, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(outBitmap)

    val canvasW = canvasSize.width.takeIf { it > 0 }?.toFloat() ?: outWidth.toFloat()
    val canvasH = canvasSize.height.takeIf { it > 0 }?.toFloat() ?: outHeight.toFloat()
    val cropRadius = min(canvasW, canvasH) * 0.38f
    val cropHalfW = cropRadius
    val cropHalfH = if (shapeMode == CropShapeMode.CIRCLE) cropRadius else cropRadius * 0.75f
    val fitScale = max(
        (cropHalfW * 2f) / source.width.coerceAtLeast(1),
        (cropHalfH * 2f) / source.height.coerceAtLeast(1)
    )
    val effectiveScale = fitScale * scale
    val outputToCropRatio = outWidth.toFloat() / (cropHalfW * 2f).coerceAtLeast(1f)

    // 与预览画布完全一致的变换链路：居中 -> 缩放 -> 镜像 -> 旋转 -> 平移 -> 映射到输出画布中心
    val matrix = Matrix().apply {
        postTranslate(-source.width / 2f, -source.height / 2f)
        postScale(effectiveScale, effectiveScale)
        postScale(if (isFlippedH) -1f else 1f, if (isFlippedV) -1f else 1f)
        postRotate(rotationDegrees)
        postTranslate(offsetX, offsetY)
        postScale(outputToCropRatio, outputToCropRatio)
        postTranslate(outWidth / 2f, outHeight / 2f)
    }
    val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG or android.graphics.Paint.FILTER_BITMAP_FLAG)
    canvas.drawBitmap(source, matrix, paint)
    return outBitmap
}
