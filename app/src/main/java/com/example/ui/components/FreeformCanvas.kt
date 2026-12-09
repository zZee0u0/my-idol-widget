package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.data.model.BackgroundSpec
import com.example.data.model.BorderShadowSpec
import com.example.data.model.FreeformElement
import com.example.data.model.FreeformElementKind
import com.example.data.model.ShapeKind
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun FreeformStageCanvas(
    aspectRatio: Float,
    background: BackgroundSpec,
    borderShadow: BorderShadowSpec,
    elements: List<FreeformElement>,
    selectedElementId: String?,
    canvasZoom: Float = 1f,
    showAlignmentGuides: Boolean = true,
    onSelectElement: (String?) -> Unit,
    onMoveElement: (String, Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var snapVertical by remember { mutableStateOf(false) }
    var snapHorizontal by remember { mutableStateOf(false) }
    val density = LocalDensity.current

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(aspectRatio.coerceIn(0.45f, 2.2f))
            .graphicsLayer {
                scaleX = canvasZoom
                scaleY = canvasZoom
            }
            .pointerInput(Unit) {
                detectTapGestures { onSelectElement(null) }
            }
    ) {
        StudioBackgroundBox(
            background = background,
            borderShadow = borderShadow,
            modifier = Modifier.fillMaxSize()
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val widthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
                val heightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)

                val sorted = remember(elements) { elements.sortedBy { it.zIndex } }

                sorted.forEach { element ->
                    val isSelected = element.id == selectedElementId
                    val itemW = maxWidth * element.widthFraction.coerceIn(0.1f, 1.2f)
                    val itemH = maxHeight * element.heightFraction.coerceIn(0.1f, 1.2f)
                    val centerX = widthPx * element.xFraction
                    val centerY = heightPx * element.yFraction
                    val itemWPx = widthPx * element.widthFraction
                    val itemHPx = heightPx * element.heightFraction

                    Box(
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    (centerX - itemWPx / 2f).roundToInt(),
                                    (centerY - itemHPx / 2f).roundToInt()
                                )
                            }
                            .size(itemW, itemH)
                            .graphicsLayer {
                                rotationZ = element.rotationDeg
                                scaleX = element.scale
                                scaleY = element.scale
                            }
                            .alpha(element.alpha.coerceIn(0.05f, 1f))
                            .then(
                                if (isSelected) {
                                    Modifier.border(
                                        2.dp,
                                        MaterialTheme.colorScheme.primary,
                                        RoundedCornerShape(8.dp)
                                    )
                                } else {
                                    Modifier
                                }
                            )
                            .pointerInput(element.id) {
                                detectTapGestures { onSelectElement(element.id) }
                            }
                            .pointerInput(element.id, widthPx, heightPx) {
                                detectDragGestures(
                                    onDragStart = { onSelectElement(element.id) },
                                    onDragEnd = {
                                        snapVertical = false
                                        snapHorizontal = false
                                    },
                                    onDragCancel = {
                                        snapVertical = false
                                        snapHorizontal = false
                                    },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        var nextX = (element.xFraction + dragAmount.x / widthPx).coerceIn(0f, 1f)
                                        var nextY = (element.yFraction + dragAmount.y / heightPx).coerceIn(0f, 1f)
                                        if (showAlignmentGuides) {
                                            if (abs(nextX - 0.5f) < 0.025f) {
                                                nextX = 0.5f
                                                snapVertical = true
                                            } else {
                                                snapVertical = false
                                            }
                                            if (abs(nextY - 0.5f) < 0.025f) {
                                                nextY = 0.5f
                                                snapHorizontal = true
                                            } else {
                                                snapHorizontal = false
                                            }
                                        }
                                        onMoveElement(element.id, nextX, nextY)
                                    }
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        FreeformElementContent(element = element, modifier = Modifier.fillMaxSize())
                    }
                }

                // Alignment snap guide lines
                if (showAlignmentGuides && (snapVertical || snapHorizontal)) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        if (snapVertical) {
                            drawLine(
                                color = Color(0xFFE85D75),
                                start = Offset(size.width / 2f, 0f),
                                end = Offset(size.width / 2f, size.height),
                                strokeWidth = 2.dp.toPx()
                            )
                        }
                        if (snapHorizontal) {
                            drawLine(
                                color = Color(0xFFE85D75),
                                start = Offset(0f, size.height / 2f),
                                end = Offset(size.width, size.height / 2f),
                                strokeWidth = 2.dp.toPx()
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FreeformElementContent(
    element: FreeformElement,
    modifier: Modifier = Modifier
) {
    when (element.kind) {
        FreeformElementKind.PHOTO -> {
            StudioImageView(
                sourcePath = element.imagePath,
                contentDescription = "Photo layer",
                contentScale = ContentScale.Crop,
                modifier = modifier
                    .clip(RoundedCornerShape(element.cornerRadiusDp.dp))
                    .then(
                        if (element.strokeWidthDp > 0f) {
                            Modifier.border(
                                element.strokeWidthDp.dp,
                                parseHexColor(element.strokeHex, Color.White),
                                RoundedCornerShape(element.cornerRadiusDp.dp)
                            )
                        } else Modifier
                    )
            )
        }
        FreeformElementKind.STICKER -> {
            StudioImageView(
                sourcePath = element.imagePath,
                contentDescription = "Sticker layer",
                contentScale = ContentScale.Fit,
                modifier = modifier
            )
        }
        FreeformElementKind.TEXT -> {
            Box(
                modifier = modifier.padding(4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = element.text,
                    style = element.textStyle.toComposeTextStyle()
                )
            }
        }
        FreeformElementKind.SHAPE -> {
            val fill = parseHexColor(element.fillHex)
            val stroke = parseHexColor(element.strokeHex, Color.White)
            when (element.shapeKind) {
                ShapeKind.ROUNDED_RECT -> {
                    Box(
                        modifier = modifier
                            .clip(RoundedCornerShape(element.cornerRadiusDp.dp))
                            .background(fill)
                            .then(
                                if (element.strokeWidthDp > 0f) {
                                    Modifier.border(
                                        element.strokeWidthDp.dp,
                                        stroke,
                                        RoundedCornerShape(element.cornerRadiusDp.dp)
                                    )
                                } else Modifier
                            )
                    )
                }
                ShapeKind.CIRCLE -> {
                    Box(
                        modifier = modifier
                            .clip(CircleShape)
                            .background(fill)
                            .then(
                                if (element.strokeWidthDp > 0f) {
                                    Modifier.border(element.strokeWidthDp.dp, stroke, CircleShape)
                                } else Modifier
                            )
                    )
                }
                ShapeKind.PILL -> {
                    Box(
                        modifier = modifier
                            .clip(RoundedCornerShape(percent = 50))
                            .background(fill)
                            .then(
                                if (element.strokeWidthDp > 0f) {
                                    Modifier.border(
                                        element.strokeWidthDp.dp,
                                        stroke,
                                        RoundedCornerShape(percent = 50)
                                    )
                                } else Modifier
                            )
                    )
                }
                ShapeKind.STAR -> {
                    Canvas(modifier = modifier) {
                        val path = buildStarPath(size.width, size.height)
                        drawPath(path = path, color = fill)
                        if (element.strokeWidthDp > 0f) {
                            drawPath(
                                path = path,
                                color = stroke,
                                style = Stroke(width = element.strokeWidthDp.dp.toPx())
                            )
                        }
                    }
                }
                ShapeKind.HEART -> {
                    Canvas(modifier = modifier) {
                        val path = buildHeartPath(size.width, size.height)
                        drawPath(path = path, color = fill)
                        if (element.strokeWidthDp > 0f) {
                            drawPath(
                                path = path,
                                color = stroke,
                                style = Stroke(width = element.strokeWidthDp.dp.toPx())
                            )
                        }
                    }
                }
            }
        }
    }
}

fun buildStarPath(width: Float, height: Float): Path {
    val cx = width / 2f
    val cy = height / 2f
    val outerR = minOf(width, height) * 0.48f
    val innerR = outerR * 0.4f
    return Path().apply {
        for (i in 0 until 8) {
            val angle = (i * 45.0 - 90.0) * (PI / 180.0)
            val r = if (i % 2 == 0) outerR else innerR
            val x = cx + (r * cos(angle)).toFloat()
            val y = cy + (r * sin(angle)).toFloat()
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }
}

fun buildHeartPath(width: Float, height: Float): Path {
    return Path().apply {
        moveTo(width / 2f, height * 0.85f)
        cubicTo(
            width * 0.08f, height * 0.56f,
            width * 0.05f, height * 0.18f,
            width * 0.34f, height * 0.16f
        )
        cubicTo(
            width * 0.46f, height * 0.15f,
            width * 0.5f, height * 0.28f,
            width * 0.5f, height * 0.32f
        )
        cubicTo(
            width * 0.5f, height * 0.28f,
            width * 0.54f, height * 0.15f,
            width * 0.66f, height * 0.16f
        )
        cubicTo(
            width * 0.95f, height * 0.18f,
            width * 0.92f, height * 0.56f,
            width / 2f, height * 0.85f
        )
        close()
    }
}
