package com.example.engine

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.model.ExportImageFormat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

data class ExportedImageResult(
    val uri: Uri,
    val fileName: String,
    val locationDescription: String,
    val widthPx: Int,
    val heightPx: Int,
    val byteSize: Long
)

object LocalStorageExporter {

    suspend fun exportToGallery(
        context: Context,
        bitmap: Bitmap,
        baseFileName: String,
        format: ExportImageFormat,
        jpegQuality: Int = 96
    ): Result<ExportedImageResult> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanBase = baseFileName
                .trim()
                .replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
                .ifBlank { "FolioCraft_Design" }
            val timestamp = System.currentTimeMillis() / 1000
            val fileName = "${cleanBase}_$timestamp.${format.extension}"
            val prepared = prepareForFormat(bitmap, format)

            val bytes = ByteArrayOutputStream().use { baos ->
                val compressFormat = when (format) {
                    ExportImageFormat.PNG -> Bitmap.CompressFormat.PNG
                    ExportImageFormat.JPEG -> Bitmap.CompressFormat.JPEG
                }
                val ok = prepared.compress(compressFormat, jpegQuality, baos)
                require(ok) { "Failed to encode image" }
                baos.toByteArray()
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val resolver = context.contentResolver
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, format.mimeType)
                    put(
                        MediaStore.Images.Media.RELATIVE_PATH,
                        "${Environment.DIRECTORY_PICTURES}/FolioCraft"
                    )
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: error("Could not create MediaStore entry")
                try {
                    resolver.openOutputStream(uri)?.use { out ->
                        out.write(bytes)
                        out.flush()
                    } ?: error("Failed to open output stream")

                    values.clear()
                    values.put(MediaStore.Images.Media.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                } catch (t: Throwable) {
                    resolver.delete(uri, null, null)
                    throw t
                }

                ExportedImageResult(
                    uri = uri,
                    fileName = fileName,
                    locationDescription = "Pictures/FolioCraft/$fileName",
                    widthPx = prepared.width,
                    heightPx = prepared.height,
                    byteSize = bytes.size.toLong()
                )
            } else {
                @Suppress("DEPRECATION")
                val picturesDir = Environment.getExternalStoragePublicDirectory(
                    Environment.DIRECTORY_PICTURES
                )
                val targetDir = File(picturesDir, "FolioCraft").apply { mkdirs() }
                val outFile = File(targetDir, fileName)
                FileOutputStream(outFile).use { out ->
                    out.write(bytes)
                    out.flush()
                }
                MediaScannerConnection.scanFile(
                    context,
                    arrayOf(outFile.absolutePath),
                    arrayOf(format.mimeType),
                    null
                )
                ExportedImageResult(
                    uri = Uri.fromFile(outFile),
                    fileName = fileName,
                    locationDescription = outFile.absolutePath,
                    widthPx = prepared.width,
                    heightPx = prepared.height,
                    byteSize = bytes.size.toLong()
                )
            }
        }
    }

    suspend fun exportToCustomUri(
        context: Context,
        destinationUri: Uri,
        bitmap: Bitmap,
        format: ExportImageFormat,
        jpegQuality: Int = 96
    ): Result<ExportedImageResult> = withContext(Dispatchers.IO) {
        runCatching {
            val prepared = prepareForFormat(bitmap, format)
            val bytes = ByteArrayOutputStream().use { baos ->
                val compressFormat = when (format) {
                    ExportImageFormat.PNG -> Bitmap.CompressFormat.PNG
                    ExportImageFormat.JPEG -> Bitmap.CompressFormat.JPEG
                }
                prepared.compress(compressFormat, jpegQuality, baos)
                baos.toByteArray()
            }
            context.contentResolver.openOutputStream(destinationUri)?.use { out ->
                out.write(bytes)
                out.flush()
            } ?: error("Could not open selected folder destination")

            ExportedImageResult(
                uri = destinationUri,
                fileName = destinationUri.lastPathSegment ?: "export.${format.extension}",
                locationDescription = "Saved to chosen local folder",
                widthPx = prepared.width,
                heightPx = prepared.height,
                byteSize = bytes.size.toLong()
            )
        }
    }

    suspend fun createShareUri(
        context: Context,
        bitmap: Bitmap,
        baseFileName: String,
        format: ExportImageFormat
    ): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val cleanBase = baseFileName.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").ifBlank { "design" }
            val file = File(exportsDir, "${cleanBase}_share.${format.extension}")
            val prepared = prepareForFormat(bitmap, format)
            FileOutputStream(file).use { out ->
                val cf = if (format == ExportImageFormat.PNG) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG
                prepared.compress(cf, 95, out)
                out.flush()
            }
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        }
    }

    private fun prepareForFormat(bitmap: Bitmap, format: ExportImageFormat): Bitmap {
        if (format == ExportImageFormat.PNG) return bitmap
        val opaque = Bitmap.createBitmap(bitmap.width, bitmap.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(opaque)
        canvas.drawColor(Color.WHITE)
        canvas.drawBitmap(bitmap, 0f, 0f, null)
        return opaque
    }
}
