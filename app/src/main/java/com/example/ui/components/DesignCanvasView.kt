package com.example.ui.components

import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.example.engine.CanvasBitmapRenderer
import com.example.model.BackgroundStyle
import com.example.model.DesignDocument
import com.example.model.DesignFont
import com.example.model.DesignLayer
import com.example.model.ImageLayer
import com.example.model.ShapeKind
import com.example.model.ShapeLayer
import com.example.model.TextAlignMode
import com.example.model.TextLayer
import com.example.ui.theme.BebasNeueFamily
import com.example.ui.theme.CoralVermilion
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LoraFamily
import com.example.ui.theme.PlayfairDisplayFamily
import com.example.ui.theme.PlusJakartaSansFamily
import com.example.ui.theme.SpaceGroteskFamily
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

fun DesignFont.toComposeFontFamily(): FontFamily = when (this) {
    DesignFont.PLUS_JAKARTA -> PlusJakartaSansFamily
    DesignFont.PLAYFAIR -> PlayfairDisplayFamily
    DesignFont.BEBAS_NEUE -> BebasNeueFamily
    DesignFont.SPACE_GROTESK -> SpaceGroteskFamily
    DesignFont.LORA -> LoraFamily
    DesignFont.JETBRAINS_MONO -> JetBrainsMonoFamily
}

@Composable
fun DesignCanvasView(
    document: DesignDocument,
    selectedLayerId: String?,
    interactive: Boolean,
    showGridGuides: Boolean = false,
    onSelectLayer: (String?) -> Unit = {},
    onDragLayer: (layerId: String, dxFraction: Float, dyFraction: Float) -> Unit = { _, _, _ -> },
    onDragStart: () -> Unit = {},
    onDragEnd: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val currentDoc by rememberUpdatedState(document)
    val density = LocalDensity.current

    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        val maxW = maxWidth
        val maxH = maxHeight
        val ratio = document.aspectRatio
        val (artW, artH) = remember(maxW, maxH, ratio) {
            val containerRatio = maxW.value / maxH.value.coerceAtLeast(1f)
            if (containerRatio > ratio) {
                (maxH * ratio) to maxH
            } else {
                maxW to (maxW / ratio)
            }
        }

        val artWPx = with(density) { artW.toPx() }
        val artHPx = with(density) { artH.toPx() }
        val scaleFromRef = artW.value / 400f

        Box(
            modifier = Modifier
                .width(artW)
                .height(artH)
                .shadow(if (interactive) 16.dp else 4.dp, RoundedCornerShape(if (interactive) 6.dp else 10.dp))
                .clip(RoundedCornerShape(if (interactive) 6.dp else 10.dp))
                .then(
                    if (interactive) {
                        Modifier.pointerInput(Unit) {
                            detectTapGestures { onSelectLayer(null) }
                        }
                    } else Modifier
                )
        ) {
            // Background Layer
            Canvas(modifier = Modifier.fillMaxSize()) {
                val bg = currentDoc.background
                val c1 = Color(bg.primaryColorHex)
                val c2 = Color(bg.secondaryColorHex)
                when (bg.style) {
                    BackgroundStyle.SOLID -> drawRect(color = c1)
                    BackgroundStyle.LINEAR_GRADIENT -> {
                        val rad = Math.toRadians(bg.angleDegrees.toDouble())
                        val dx = (cos(rad) * size.width * 0.5f).toFloat()
                        val dy = (sin(rad) * size.height * 0.5f).toFloat()
                        val center = Offset(size.width * 0.5f, size.height * 0.5f)
                        drawRect(
                            brush = Brush.linearGradient(
                                colors = listOf(c1, c2),
                                start = center - Offset(dx, dy),
                                end = center + Offset(dx, dy)
                            )
                        )
                    }
                    BackgroundStyle.RADIAL_GLOW -> {
                        drawRect(color = c1)
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(c2, c1),
                                center = Offset(size.width * 0.35f, size.height * 0.30f),
                                radius = size.maxDimension * 0.72f
                            )
                        )
                    }
                }

                if (bg.showSubtleGrid) {
                    val step = 24f * scaleFromRef * density.density
                    var x = step
                    while (x < size.width) {
                        drawLine(
                            color = Color.White.copy(alpha = 0.09f),
                            start = Offset(x, 0f),
                            end = Offset(x, size.height),
                            strokeWidth = 1f
                        )
                        x += step
                    }
                    var y = step
                    while (y < size.height) {
                        drawLine(
                            color = Color.White.copy(alpha = 0.09f),
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 1f
                        )
                        y += step
                    }
                }

                if (interactive && showGridGuides) {
                    // Subtle center alignment crosshairs in editor mode
                    drawLine(
                        color = Color.White.copy(alpha = 0.08f),
                        start = Offset(size.width / 2f, 0f),
                        end = Offset(size.width / 2f, size.height),
                        strokeWidth = 1f
                    )
                    drawLine(
                        color = Color.White.copy(alpha = 0.08f),
                        start = Offset(0f, size.height / 2f),
                        end = Offset(size.width, size.height / 2f),
                        strokeWidth = 1f
                    )
                }
            }

            // Content Layers
            for (layer in document.layers) {
                val isSelected = interactive && layer.id == selectedLayerId
                val lwDp = artW * layer.widthFraction
                val lhDp = artH * layer.heightFraction
                val lwPx = artWPx * layer.widthFraction
                val lhPx = artHPx * layer.heightFraction
                val offsetX = (layer.xFraction * artWPx - lwPx / 2f).roundToInt()
                val offsetY = (layer.yFraction * artHPx - lhPx / 2f).roundToInt()

                val gestureMod = if (interactive) {
                    Modifier
                        .pointerInput(layer.id) {
                            detectTapGestures { onSelectLayer(layer.id) }
                        }
                        .pointerInput(layer.id, layer.locked) {
                            if (!layer.locked) {
                                detectDragGestures(
                                    onDragStart = {
                                        onSelectLayer(layer.id)
                                        onDragStart()
                                    },
                                    onDragEnd = { onDragEnd() },
                                    onDragCancel = { onDragEnd() },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        onDragLayer(
                                            layer.id,
                                            dragAmount.x / artWPx.coerceAtLeast(1f),
                                            dragAmount.y / artHPx.coerceAtLeast(1f)
                                        )
                                    }
                                )
                            }
                        }
                } else Modifier

                Box(
                    modifier = Modifier
                        .offset { IntOffset(offsetX, offsetY) }
                        .width(lwDp.coerceAtLeast(8.dp))
                        .height(lhDp.coerceAtLeast(4.dp))
                        .graphicsLayer {
                            rotationZ = layer.rotation
                            alpha = layer.opacity.coerceIn(0f, 1f)
                        }
                        .then(gestureMod),
                    contentAlignment = Alignment.Center
                ) {
                    when (layer) {
                        is ShapeLayer -> ShapeLayerNode(layer = layer, scaleFromRef = scaleFromRef)
                        is ImageLayer -> ImageLayerNode(layer = layer, scaleFromRef = scaleFromRef)
                        is TextLayer -> TextLayerNode(layer = layer, scaleFromRef = scaleFromRef)
                    }

                    if (isSelected) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .border(1.5.dp, CoralVermilion, RoundedCornerShape(3.dp))
                        ) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .offset((-4).dp, (-4).dp)
                                    .size(8.dp)
                                    .background(Color.White, CircleShape)
                                    .border(1.5.dp, CoralVermilion, CircleShape)
                            )
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(4.dp, (-4).dp)
                                    .size(8.dp)
                                    .background(Color.White, CircleShape)
                                    .border(1.5.dp, CoralVermilion, CircleShape)
                            )
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .offset((-4).dp, 4.dp)
                                    .size(8.dp)
                                    .background(Color.White, CircleShape)
                                    .border(1.5.dp, CoralVermilion, CircleShape)
                            )
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .offset(4.dp, 4.dp)
                                    .size(8.dp)
                                    .background(Color.White, CircleShape)
                                    .border(1.5.dp, CoralVermilion, CircleShape)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShapeLayerNode(layer: ShapeLayer, scaleFromRef: Float) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val fill = Color(layer.fillColorHex)
        val stroke = Color(layer.strokeColorHex)
        val cornerPx = (layer.cornerRadiusDp * scaleFromRef).dp.toPx()
        val strokePx = (layer.strokeWidthDp * scaleFromRef).dp.toPx()

        when (layer.kind) {
            ShapeKind.RECTANGLE -> {
                drawRoundRect(
                    color = fill,
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(cornerPx, cornerPx)
                )
                if (strokePx > 0f) {
                    drawRoundRect(
                        color = stroke,
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(cornerPx, cornerPx),
                        style = Stroke(width = strokePx)
                    )
                }
            }
            ShapeKind.PILL -> {
                val r = min(size.width, size.height) / 2f
                drawRoundRect(
                    color = fill,
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(r, r)
                )
                if (strokePx > 0f) {
                    drawRoundRect(
                        color = stroke,
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(r, r),
                        style = Stroke(width = strokePx)
                    )
                }
            }
            ShapeKind.CIRCLE -> {
                drawOval(color = fill)
                if (strokePx > 0f) {
                    drawOval(color = stroke, style = Stroke(width = strokePx))
                }
            }
            ShapeKind.LINE -> {
                val r = size.height / 2f
                drawRoundRect(
                    color = fill,
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(r, r)
                )
            }
            ShapeKind.OUTLINE_BOX -> {
                val wPx = (layer.strokeWidthDp.takeIf { it > 0f } ?: 2.5f) * scaleFromRef * density
                drawRoundRect(
                    color = fill,
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(cornerPx, cornerPx),
                    style = Stroke(width = wPx)
                )
            }
        }
    }
}

@Composable
private fun ImageLayerNode(layer: ImageLayer, scaleFromRef: Float) {
    val shape = if (layer.circleCrop) {
        CircleShape
    } else {
        RoundedCornerShape((layer.cornerRadiusDp * scaleFromRef).dp)
    }
    val scaleMode = if (layer.isCutout) ContentScale.Fit else ContentScale.Crop

    val localBitmap = remember(layer.localFilePath) {
        layer.localFilePath?.let { path ->
            runCatching {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(path, bounds)
                val sample = CanvasBitmapRenderer.calculateInSampleSize(bounds.outWidth, bounds.outHeight, 900, 900)
                BitmapFactory.decodeFile(
                    path,
                    BitmapFactory.Options().apply { inSampleSize = sample }
                )?.asImageBitmap()
            }.getOrNull()
        }
    }

    if (localBitmap != null) {
        Image(
            bitmap = localBitmap,
            contentDescription = layer.name,
            modifier = Modifier
                .fillMaxSize()
                .clip(shape),
            contentScale = scaleMode
        )
    } else {
        val resId = CanvasBitmapRenderer.resolveDrawableRes(layer.drawableName)
        if (resId != null) {
            Image(
                painter = painterResource(id = resId),
                contentDescription = layer.name,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(shape),
                contentScale = scaleMode
            )
        }
    }
}

@Composable
private fun TextLayerNode(layer: TextLayer, scaleFromRef: Float) {
    val textAlign = when (layer.align) {
        TextAlignMode.LEFT -> TextAlign.Start
        TextAlignMode.CENTER -> TextAlign.Center
        TextAlignMode.RIGHT -> TextAlign.End
    }
    val fontSize = (layer.fontSizeSp * scaleFromRef).sp
    val lineHeight = (layer.fontSizeSp * scaleFromRef * 1.16f).sp

    val badgeMod = if (layer.badgeColorHex != null) {
        Modifier
            .background(
                color = Color(layer.badgeColorHex),
                shape = RoundedCornerShape((8f * scaleFromRef).dp)
            )
            .padding(
                horizontal = (8f * scaleFromRef).dp,
                vertical = (4f * scaleFromRef).dp
            )
    } else Modifier

    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(badgeMod),
        contentAlignment = when (layer.align) {
            TextAlignMode.LEFT -> Alignment.CenterStart
            TextAlignMode.CENTER -> Alignment.Center
            TextAlignMode.RIGHT -> Alignment.CenterEnd
        }
    ) {
        Text(
            text = layer.text,
            color = Color(layer.colorHex),
            textAlign = textAlign,
            style = TextStyle(
                fontFamily = layer.font.toComposeFontFamily(),
                fontSize = fontSize,
                lineHeight = lineHeight,
                fontWeight = if (layer.bold) FontWeight.Bold else FontWeight.Normal,
                letterSpacing = layer.letterSpacingEm.em
            )
        )
    }
}
