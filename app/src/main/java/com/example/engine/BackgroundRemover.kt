package com.example.engine

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.Shader
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.segmentation.Segmentation
import com.google.mlkit.vision.segmentation.selfie.SelfieSegmenterOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

enum class RemovalMode(val label: String, val subtitle: String) {
    AUTO_SMART("Auto Cutout", "Portrait ML + smart edge backdrop"),
    MAGIC_WAND("Magic Tap", "Tap background region to erase"),
    BRUSH_ERASE("Erase Brush", "Paint to erase areas"),
    BRUSH_RESTORE("Restore Brush", "Paint to bring back original")
}

object BackgroundRemover {

    private val segmenter by lazy {
        val options = SelfieSegmenterOptions.Builder()
            .setDetectorMode(SelfieSegmenterOptions.SINGLE_IMAGE_MODE)
            .build()
        Segmentation.getClient(options)
    }

    /**
     * Runs on-device ML Kit Selfie Segmentation first; if a portrait subject is detected,
     * produces a feathered transparent cutout. Otherwise falls back to Edge-Aware Border
     * Saliency Flood-Fill so products, graphics, and logos also cut out cleanly offline.
     */
    suspend fun autoRemoveBackground(
        original: Bitmap,
        tolerance: Float = 34f,
        featherRadius: Int = 2
    ): Pair<Bitmap, String> = withContext(Dispatchers.Default) {
        val working = ensureMutableArgb(original)
        val mlResult = trySelfieSegmentation(working, featherRadius)
        if (mlResult != null) {
            return@withContext mlResult to "ML Portrait Cutout applied"
        }
        val smart = removeBackdropFromBorders(working, tolerance, featherRadius)
        smart to "Smart Edge Cutout applied"
    }

    private suspend fun trySelfieSegmentation(
        source: Bitmap,
        featherRadius: Int
    ): Bitmap? {
        return try {
            val maskResult = suspendCancellableCoroutine<com.google.mlkit.vision.segmentation.SegmentationMask?> { cont ->
                val image = InputImage.fromBitmap(source, 0)
                segmenter.process(image)
                    .addOnSuccessListener { mask ->
                        if (cont.isActive) cont.resume(mask)
                    }
                    .addOnFailureListener {
                        if (cont.isActive) cont.resume(null)
                    }
            } ?: return null

            val mw = maskResult.width
            val mh = maskResult.height
            val buffer = maskResult.buffer
            buffer.rewind()

            val total = mw * mh
            val conf = FloatArray(total)
            var fgCount = 0
            for (i in 0 until total) {
                val c = buffer.float
                conf[i] = c
                if (c >= 0.5f) fgCount++
            }
            val ratio = fgCount.toFloat() / total.coerceAtLeast(1)
            // If almost no person or entire image is flagged, use general object backdrop remover
            if (ratio < 0.03f || ratio > 0.94f) {
                return null
            }

            val w = source.width
            val h = source.height
            val pixels = IntArray(w * h)
            source.getPixels(pixels, 0, w, 0, 0, w, h)

            val alphaMask = FloatArray(w * h)
            for (y in 0 until h) {
                val my = (y * mh / h).coerceIn(0, mh - 1)
                for (x in 0 until w) {
                    val mx = (x * mw / w).coerceIn(0, mw - 1)
                    val c = conf[my * mw + mx]
                    // Smoothstep alpha matte to prevent harsh stair-stepped edges
                    val t = ((c - 0.30f) / 0.44f).coerceIn(0f, 1f)
                    alphaMask[y * w + x] = t * t * (3f - 2f * t)
                }
            }

            val feathered = if (featherRadius > 0) boxBlurFloat(alphaMask, w, h, featherRadius) else alphaMask
            for (i in pixels.indices) {
                val p = pixels[i]
                val origA = Color.alpha(p)
                val newA = (origA * feathered[i]).toInt().coerceIn(0, 255)
                pixels[i] = (newA shl 24) or (p and 0x00FFFFFF)
            }

            Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply {
                setPixels(pixels, 0, w, 0, 0, w, h)
            }
        } catch (_: Throwable) {
            null
        }
    }

    /**
     * Edge-aware multi-seed border flood fill that peels uniform or softly lit backdrops
     * (like studio gray/mint/white/gradient walls) cleanly off products & portraits.
     */
    suspend fun removeBackdropFromBorders(
        source: Bitmap,
        tolerance: Float = 34f,
        featherRadius: Int = 2
    ): Bitmap = withContext(Dispatchers.Default) {
        val w = source.width
        val h = source.height
        val pixels = IntArray(w * h)
        source.getPixels(pixels, 0, w, 0, 0, w, h)

        val luma = FloatArray(w * h)
        for (i in pixels.indices) {
            val p = pixels[i]
            luma[i] = 0.299f * Color.red(p) + 0.587f * Color.green(p) + 0.114f * Color.blue(p)
        }

        // Compute Sobel gradient magnitude to block flood-fill from crossing crisp foreground edges
        val edgeMag = FloatArray(w * h)
        for (y in 1 until h - 1) {
            val row = y * w
            for (x in 1 until w - 1) {
                val gx = -luma[row - w + x - 1] + luma[row - w + x + 1] -
                    2f * luma[row + x - 1] + 2f * luma[row + x + 1] -
                    luma[row + w + x - 1] + luma[row + w + x + 1]
                val gy = -luma[row - w + x - 1] - 2f * luma[row - w + x] - luma[row - w + x + 1] +
                    luma[row + w + x - 1] + 2f * luma[row + w + x] + luma[row + w + x + 1]
                edgeMag[row + x] = sqrt(gx * gx + gy * gy) * 0.25f
            }
        }

        // Sample average border color from 4 corners + edge midpoints
        val borderSamples = mutableListOf<Int>()
        for (x in 0 until w step max(1, w / 24)) {
            borderSamples.add(pixels[x])
            borderSamples.add(pixels[(h - 1) * w + x])
        }
        for (y in 0 until h step max(1, h / 24)) {
            borderSamples.add(pixels[y * w])
            borderSamples.add(pixels[y * w + (w - 1)])
        }

        // BFS from border pixels comparing against local neighbor + border palette
        val bgMask = BooleanArray(w * h)
        val visited = BooleanArray(w * h)
        val queue = IntArray(w * h)
        var head = 0
        var tail = 0

        fun enqueue(idx: Int) {
            if (!visited[idx]) {
                visited[idx] = true
                queue[tail++] = idx
            }
        }

        for (x in 0 until w) {
            enqueue(x)
            enqueue((h - 1) * w + x)
        }
        for (y in 0 until h) {
            enqueue(y * w)
            enqueue(y * w + (w - 1))
        }

        val maxBorderDist = tolerance * 2.35f
        val maxStepDist = tolerance * 0.85f
        val edgeBarrier = tolerance * 1.4f

        while (head < tail) {
            val idx = queue[head++]
            val px = pixels[idx]
            // Check closeness to at least one border sample
            var closeToBorder = false
            for (sIdx in borderSamples.indices step max(1, borderSamples.size / 12)) {
                if (colorDist(px, borderSamples[sIdx]) <= maxBorderDist) {
                    closeToBorder = true
                    break
                }
            }
            if (!closeToBorder) continue
            bgMask[idx] = true

            val x = idx % w
            val y = idx / w
            val neighbors = intArrayOf(
                if (x > 0) idx - 1 else -1,
                if (x < w - 1) idx + 1 else -1,
                if (y > 0) idx - w else -1,
                if (y < h - 1) idx + w else -1
            )
            for (n in neighbors) {
                if (n >= 0 && !visited[n]) {
                    val stepD = colorDist(px, pixels[n])
                    if (stepD <= maxStepDist && edgeMag[n] <= edgeBarrier + tolerance * 0.6f) {
                        visited[n] = true
                        queue[tail++] = n
                    }
                }
            }
        }

        val alphaMask = FloatArray(w * h) { i -> if (bgMask[i]) 0f else 1f }
        val smoothAlpha = if (featherRadius > 0) boxBlurFloat(alphaMask, w, h, featherRadius) else alphaMask

        for (i in pixels.indices) {
            val p = pixels[i]
            val origA = Color.alpha(p)
            val newA = (origA * smoothAlpha[i]).toInt().coerceIn(0, 255)
            pixels[i] = (newA shl 24) or (p and 0x00FFFFFF)
        }

        Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply {
            setPixels(pixels, 0, w, 0, 0, w, h)
        }
    }

    /**
     * Magic Wand: samples color at normalized (xFraction, yFraction) and removes connected
     * region of similar color with soft edge feathering.
     */
    suspend fun removeRegionAtPoint(
        current: Bitmap,
        xFraction: Float,
        yFraction: Float,
        tolerance: Float = 32f,
        featherRadius: Int = 2
    ): Bitmap = withContext(Dispatchers.Default) {
        val w = current.width
        val h = current.height
        val startX = (xFraction * w).toInt().coerceIn(0, w - 1)
        val startY = (yFraction * h).toInt().coerceIn(0, h - 1)

        val pixels = IntArray(w * h)
        current.getPixels(pixels, 0, w, 0, 0, w, h)

        val targetColor = pixels[startY * w + startX]
        if (Color.alpha(targetColor) == 0) return@withContext current

        val maxDist = tolerance * 2.2f
        val visited = BooleanArray(w * h)
        val eraseMask = BooleanArray(w * h)
        val queue = IntArray(w * h)
        var head = 0
        var tail = 0

        val startIdx = startY * w + startX
        visited[startIdx] = true
        queue[tail++] = startIdx

        while (head < tail) {
            val idx = queue[head++]
            val px = pixels[idx]
            if (Color.alpha(px) == 0) continue
            if (colorDist(px, targetColor) > maxDist) continue
            eraseMask[idx] = true

            val x = idx % w
            val y = idx / w
            if (x > 0 && !visited[idx - 1]) {
                visited[idx - 1] = true
                queue[tail++] = idx - 1
            }
            if (x < w - 1 && !visited[idx + 1]) {
                visited[idx + 1] = true
                queue[tail++] = idx + 1
            }
            if (y > 0 && !visited[idx - w]) {
                visited[idx - w] = true
                queue[tail++] = idx - w
            }
            if (y < h - 1 && !visited[idx + w]) {
                visited[idx + w] = true
                queue[tail++] = idx + w
            }
        }

        val alphaDelta = FloatArray(w * h) { i -> if (eraseMask[i]) 0f else 1f }
        val smooth = if (featherRadius > 0) boxBlurFloat(alphaDelta, w, h, featherRadius) else alphaDelta

        for (i in pixels.indices) {
            val p = pixels[i]
            val origA = Color.alpha(p)
            val newA = (origA * smooth[i]).toInt().coerceIn(0, 255)
            pixels[i] = (newA shl 24) or (p and 0x00FFFFFF)
        }

        Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply {
            setPixels(pixels, 0, w, 0, 0, w, h)
        }
    }

    /**
     * Applies a soft brush stroke to either erase pixels or restore pixels from the original bitmap.
     */
    fun applyBrushStroke(
        current: Bitmap,
        original: Bitmap,
        pointsNormalized: List<Pair<Float, Float>>,
        brushRadiusFraction: Float,
        erase: Boolean
    ): Bitmap {
        if (pointsNormalized.isEmpty()) return current
        val w = current.width
        val h = current.height
        val out = current.copy(Bitmap.Config.ARGB_8888, true)
        val radiusPx = (brushRadiusFraction * min(w, h)).coerceIn(4f, 160f)

        if (erase) {
            val canvas = Canvas(out)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_OUT)
            }
            for ((fx, fy) in pointsNormalized) {
                val cx = fx * w
                val cy = fy * h
                paint.shader = RadialGradient(
                    cx, cy, radiusPx,
                    intArrayOf(Color.argb(255, 0, 0, 0), Color.argb(220, 0, 0, 0), Color.argb(0, 0, 0, 0)),
                    floatArrayOf(0f, 0.7f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawCircle(cx, cy, radiusPx, paint)
            }
        } else {
            val curPixels = IntArray(w * h)
            val origPixels = IntArray(w * h)
            out.getPixels(curPixels, 0, w, 0, 0, w, h)
            val scaledOrig = if (original.width == w && original.height == h) {
                original
            } else {
                Bitmap.createScaledBitmap(original, w, h, true)
            }
            scaledOrig.getPixels(origPixels, 0, w, 0, 0, w, h)
            val rSq = radiusPx * radiusPx
            for ((fx, fy) in pointsNormalized) {
                val cx = (fx * w).toInt()
                val cy = (fy * h).toInt()
                val minX = max(0, (cx - radiusPx).toInt())
                val maxX = min(w - 1, (cx + radiusPx).toInt())
                val minY = max(0, (cy - radiusPx).toInt())
                val maxY = min(h - 1, (cy + radiusPx).toInt())
                for (y in minY..maxY) {
                    val dy = (y - cy).toFloat()
                    for (x in minX..maxX) {
                        val dx = (x - cx).toFloat()
                        val dSq = dx * dx + dy * dy
                        if (dSq <= rSq) {
                            val idx = y * w + x
                            val dist = sqrt(dSq) / radiusPx
                            val strength = (1f - ((dist - 0.65f) / 0.35f).coerceIn(0f, 1f))
                            val curA = Color.alpha(curPixels[idx])
                            val origP = origPixels[idx]
                            val targetA = Color.alpha(origP)
                            val blendedA = (curA + (targetA - curA) * strength).toInt().coerceIn(0, 255)
                            curPixels[idx] = (blendedA shl 24) or (origP and 0x00FFFFFF)
                        }
                    }
                }
            }
            out.setPixels(curPixels, 0, w, 0, 0, w, h)
        }
        return out
    }

    fun downscaleForEditing(bitmap: Bitmap, maxDim: Int = 1080): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        val longest = max(w, h)
        if (longest <= maxDim) return ensureMutableArgb(bitmap)
        val scale = maxDim.toFloat() / longest
        val nw = (w * scale).toInt().coerceAtLeast(1)
        val nh = (h * scale).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, nw, nh, true).copy(Bitmap.Config.ARGB_8888, true)
    }

    private fun ensureMutableArgb(bitmap: Bitmap): Bitmap {
        return if (bitmap.config == Bitmap.Config.ARGB_8888 && bitmap.isMutable) {
            bitmap
        } else {
            bitmap.copy(Bitmap.Config.ARGB_8888, true)
        }
    }

    private fun colorDist(c1: Int, c2: Int): Float {
        val dr = Color.red(c1) - Color.red(c2)
        val dg = Color.green(c1) - Color.green(c2)
        val db = Color.blue(c1) - Color.blue(c2)
        // Weighted perceptual RGB distance
        return sqrt(0.30f * dr * dr + 0.59f * dg * dg + 0.11f * db * db)
    }

    private fun boxBlurFloat(src: FloatArray, w: Int, h: Int, radius: Int): FloatArray {
        val temp = FloatArray(w * h)
        val out = FloatArray(w * h)
        val window = radius * 2 + 1

        for (y in 0 until h) {
            val row = y * w
            var sum = 0f
            for (dx in -radius..radius) {
                sum += src[row + dx.coerceIn(0, w - 1)]
            }
            for (x in 0 until w) {
                temp[row + x] = sum / window
                val removeX = (x - radius).coerceIn(0, w - 1)
                val addX = (x + radius + 1).coerceIn(0, w - 1)
                sum += src[row + addX] - src[row + removeX]
            }
        }

        for (x in 0 until w) {
            var sum = 0f
            for (dy in -radius..radius) {
                sum += temp[dy.coerceIn(0, h - 1) * w + x]
            }
            for (y in 0 until h) {
                out[y * w + x] = sum / window
                val removeY = (y - radius).coerceIn(0, h - 1)
                val addY = (y + radius + 1).coerceIn(0, h - 1)
                sum += temp[addY * w + x] - temp[removeY * w + x]
            }
        }
        return out
    }
}
