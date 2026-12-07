package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.withRotation
import androidx.core.graphics.withTranslation
import com.example.R
import com.example.model.BackgroundStyle
import com.example.model.CanvasBackground
import com.example.model.DesignDocument
import com.example.model.DesignFont
import com.example.model.ImageLayer
import com.example.model.ShapeKind
import com.example.model.ShapeLayer
import com.example.model.TextAlignMode
import com.example.model.TextLayer
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

object CanvasBitmapRenderer {

    fun renderDocument(
        context: Context,
        document: DesignDocument,
        targetWidthPx: Int = document.canvasWidthPx,
        targetHeightPx: Int = document.canvasHeightPx
    ): Bitmap {
        val safeW = targetWidthPx.coerceIn(120, 4096)
        val safeH = targetHeightPx.coerceIn(120, 4096)
        val bitmap = Bitmap.createBitmap(safeW, safeH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val scaleFromRef = safeW / 400f

        drawBackground(canvas, document.background, safeW.toFloat(), safeH.toFloat(), scaleFromRef)

        val typefaceCache = mutableMapOf<DesignFont, Typeface>()
        fun getTypeface(font: DesignFont, bold: Boolean): Typeface {
            val base = typefaceCache.getOrPut(font) {
                ResourcesCompat.getFont(context, font.toFontRes()) ?: Typeface.SANS_SERIF
            }
            return if (bold) Typeface.create(base, Typeface.BOLD) else base
        }

        for (layer in document.layers) {
            when (layer) {
                is ShapeLayer -> drawShapeLayer(canvas, layer, safeW.toFloat(), safeH.toFloat(), scaleFromRef)
                is ImageLayer -> drawImageLayer(context, canvas, layer, safeW.toFloat(), safeH.toFloat(), scaleFromRef)
                is TextLayer -> drawTextLayer(canvas, layer, safeW.toFloat(), safeH.toFloat(), scaleFromRef, ::getTypeface)
            }
        }

        return bitmap
    }

    private fun drawBackground(
        canvas: Canvas,
        bg: CanvasBackground,
        w: Float,
        h: Float,
        scale: Float
    ) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val c1 = bg.primaryColorHex.toInt()
        val c2 = bg.secondaryColorHex.toInt()

        when (bg.style) {
            BackgroundStyle.SOLID -> {
                paint.color = c1
                canvas.drawRect(0f, 0f, w, h, paint)
            }
            BackgroundStyle.LINEAR_GRADIENT -> {
                val rad = Math.toRadians(bg.angleDegrees.toDouble())
                val dx = (cos(rad) * w * 0.5f).toFloat()
                val dy = (sin(rad) * h * 0.5f).toFloat()
                val cx = w * 0.5f
                val cy = h * 0.5f
                paint.shader = LinearGradient(
                    cx - dx, cy - dy, cx + dx, cy + dy,
                    c1, c2, Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, w, h, paint)
            }
            BackgroundStyle.RADIAL_GLOW -> {
                paint.color = c1
                canvas.drawRect(0f, 0f, w, h, paint)
                val radius = hypot(w, h) * 0.55f
                paint.shader = RadialGradient(
                    w * 0.35f, h * 0.3f, radius,
                    c2, c1, Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, w, h, paint)
            }
        }

        if (bg.showSubtleGrid) {
            val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(24, 255, 255, 255)
                strokeWidth = (1f * scale).coerceAtLeast(1f)
            }
            val step = 24f * scale
            var x = step
            while (x < w) {
                canvas.drawLine(x, 0f, x, h, gridPaint)
                x += step
            }
            var y = step
            while (y < h) {
                canvas.drawLine(0f, y, w, y, gridPaint)
                y += step
            }
        }
    }

    private fun drawShapeLayer(
        canvas: Canvas,
        layer: ShapeLayer,
        w: Float,
        h: Float,
        scale: Float
    ) {
        val cx = layer.xFraction * w
        val cy = layer.yFraction * h
        val lw = (layer.widthFraction * w).coerceAtLeast(4f)
        val lh = (layer.heightFraction * h).coerceAtLeast(2f)
        val rect = RectF(-lw / 2f, -lh / 2f, lw / 2f, lh / 2f)
        val alpha = (layer.opacity.coerceIn(0f, 1f) * 255).toInt()

        canvas.withTranslation(cx, cy) {
            withRotation(layer.rotation) {
                val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.FILL
                    color = layer.fillColorHex.toInt()
                    this.alpha = ((Color.alpha(color) / 255f) * alpha).toInt()
                }
                val strokePaint = if (layer.strokeWidthDp > 0f) {
                    Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        style = Paint.Style.STROKE
                        color = layer.strokeColorHex.toInt()
                        strokeWidth = layer.strokeWidthDp * scale
                        this.alpha = alpha
                    }
                } else null

                when (layer.kind) {
                    ShapeKind.RECTANGLE -> {
                        val r = layer.cornerRadiusDp * scale
                        drawRoundRect(rect, r, r, fillPaint)
                        strokePaint?.let { drawRoundRect(rect, r, r, it) }
                    }
                    ShapeKind.PILL -> {
                        val r = min(lw, lh) / 2f
                        drawRoundRect(rect, r, r, fillPaint)
                        strokePaint?.let { drawRoundRect(rect, r, r, it) }
                    }
                    ShapeKind.CIRCLE -> {
                        drawOval(rect, fillPaint)
                        strokePaint?.let { drawOval(rect, it) }
                    }
                    ShapeKind.LINE -> {
                        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            style = Paint.Style.FILL
                            color = layer.fillColorHex.toInt()
                            this.alpha = alpha
                        }
                        val thickness = (lh).coerceAtLeast(2f * scale)
                        val lineRect = RectF(-lw / 2f, -thickness / 2f, lw / 2f, thickness / 2f)
                        drawRoundRect(lineRect, thickness / 2f, thickness / 2f, linePaint)
                    }
                    ShapeKind.OUTLINE_BOX -> {
                        val r = layer.cornerRadiusDp * scale
                        val boxStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            style = Paint.Style.STROKE
                            color = layer.fillColorHex.toInt()
                            strokeWidth = (layer.strokeWidthDp.takeIf { it > 0f } ?: 2.5f) * scale
                            this.alpha = alpha
                        }
                        drawRoundRect(rect, r, r, boxStroke)
                    }
                }
            }
        }
    }

    private fun drawImageLayer(
        context: Context,
        canvas: Canvas,
        layer: ImageLayer,
        w: Float,
        h: Float,
        scale: Float
    ) {
        val srcBitmap = loadLayerBitmap(context, layer, w.toInt(), h.toInt()) ?: return
        val cx = layer.xFraction * w
        val cy = layer.yFraction * h
        val lw = (layer.widthFraction * w).coerceAtLeast(16f)
        val lh = (layer.heightFraction * h).coerceAtLeast(16f)
        val rect = RectF(-lw / 2f, -lh / 2f, lw / 2f, lh / 2f)
        val alpha = (layer.opacity.coerceIn(0f, 1f) * 255).toInt()

        canvas.withTranslation(cx, cy) {
            withRotation(layer.rotation) {
                val clipPath = Path().apply {
                    if (layer.circleCrop) {
                        addOval(rect, Path.Direction.CW)
                    } else {
                        val r = layer.cornerRadiusDp * scale
                        addRoundRect(rect, r, r, Path.Direction.CW)
                    }
                }
                save()
                clipPath(clipPath)

                // Center-crop or Fit depending on whether it's a cutout
                val bmpRatio = srcBitmap.width.toFloat() / srcBitmap.height.coerceAtLeast(1)
                val dstRatio = lw / lh
                val dstRect = if (layer.isCutout) {
                    // Fit inside layer bounds so transparent cutout isn't cropped awkwardly
                    if (bmpRatio > dstRatio) {
                        val fitH = lw / bmpRatio
                        RectF(-lw / 2f, -fitH / 2f, lw / 2f, fitH / 2f)
                    } else {
                        val fitW = lh * bmpRatio
                        RectF(-fitW / 2f, -lh / 2f, fitW / 2f, lh / 2f)
                    }
                } else {
                    // Center-crop fill
                    if (bmpRatio > dstRatio) {
                        val cropW = lh * bmpRatio
                        RectF(-cropW / 2f, -lh / 2f, cropW / 2f, lh / 2f)
                    } else {
                        val cropH = lw / bmpRatio
                        RectF(-lw / 2f, -cropH / 2f, lw / 2f, cropH / 2f)
                    }
                }

                val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                    this.alpha = alpha
                }
                drawBitmap(srcBitmap, null, dstRect, paint)
                restore()
            }
        }
    }

    private fun drawTextLayer(
        canvas: Canvas,
        layer: TextLayer,
        w: Float,
        h: Float,
        scale: Float,
        typefaceProvider: (DesignFont, Boolean) -> Typeface
    ) {
        if (layer.text.isBlank()) return
        val cx = layer.xFraction * w
        val cy = layer.yFraction * h
        val lw = (layer.widthFraction * w).coerceAtLeast(40f)
        val alpha = (layer.opacity.coerceIn(0f, 1f) * 255).toInt()

        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = layer.colorHex.toInt()
            this.alpha = ((Color.alpha(color) / 255f) * alpha).toInt()
            textSize = layer.fontSizeSp * scale
            typeface = typefaceProvider(layer.font, layer.bold)
            letterSpacing = layer.letterSpacingEm
        }

        val alignment = when (layer.align) {
            TextAlignMode.LEFT -> Layout.Alignment.ALIGN_NORMAL
            TextAlignMode.CENTER -> Layout.Alignment.ALIGN_CENTER
            TextAlignMode.RIGHT -> Layout.Alignment.ALIGN_OPPOSITE
        }

        val layout = StaticLayout.Builder
            .obtain(layer.text, 0, layer.text.length, textPaint, lw.toInt().coerceAtLeast(1))
            .setAlignment(alignment)
            .setLineSpacing(0f, 1.16f)
            .setIncludePad(false)
            .build()

        canvas.withTranslation(cx, cy) {
            withRotation(layer.rotation) {
                val totalH = layout.height.toFloat()
                if (layer.badgeColorHex != null) {
                    val padH = 10f * scale
                    val padV = 6f * scale
                    val pillRect = RectF(
                        -lw / 2f - padH,
                        -totalH / 2f - padV,
                        lw / 2f + padH,
                        totalH / 2f + padV
                    )
                    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = layer.badgeColorHex.toInt()
                        this.alpha = alpha
                    }
                    drawRoundRect(pillRect, 8f * scale, 8f * scale, bgPaint)
                }
                translate(-lw / 2f, -totalH / 2f)
                layout.draw(this)
            }
        }
    }

    fun loadLayerBitmap(
        context: Context,
        layer: ImageLayer,
        maxW: Int = 1440,
        maxH: Int = 1440
    ): Bitmap? {
        layer.localFilePath?.let { path ->
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, bounds)
            val sample = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxW, maxH)
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            return BitmapFactory.decodeFile(path, opts)
        }
        val resId = resolveDrawableRes(layer.drawableName) ?: return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeResource(context.resources, resId, bounds)
        val sample = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxW, maxH)
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return BitmapFactory.decodeResource(context.resources, resId, opts)
    }

    fun resolveDrawableRes(drawableName: String?): Int? = when (drawableName) {
        "img_sample_portrait" -> R.drawable.img_sample_portrait
        "img_sample_product" -> R.drawable.img_sample_product
        "img_studio_hero" -> R.drawable.img_studio_hero
        else -> null
    }

    fun calculateInSampleSize(rawW: Int, rawH: Int, reqW: Int, reqH: Int): Int {
        var inSampleSize = 1
        if (rawH > reqH || rawW > reqW) {
            val halfH = rawH / 2
            val halfW = rawW / 2
            while (halfH / inSampleSize >= reqH && halfW / inSampleSize >= reqW) {
                inSampleSize *= 2
            }
        }
        return inSampleSize.coerceAtLeast(1)
    }
}
