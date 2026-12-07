package com.example.data.local

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.example.engine.CanvasBitmapRenderer
import com.example.model.DesignDocument
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

data class SavedProjectSummary(
    val id: String,
    val title: String,
    val categoryName: String,
    val canvasWidthPx: Int,
    val canvasHeightPx: Int,
    val thumbnailPath: String?,
    val updatedAtMillis: Long,
    val document: DesignDocument
)

class StudioRepository(
    private val context: Context,
    private val database: FolioCraftDatabase = FolioCraftDatabase.getInstance(context)
) {
    private val projectDao = database.designProjectDao()
    private val cutoutDao = database.cutoutDao()

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        classDiscriminator = "layerType"
    }

    val savedProjects: Flow<List<SavedProjectSummary>> =
        projectDao.observeAllProjects().map { list ->
            list.mapNotNull { entity ->
                runCatching {
                    val doc = json.decodeFromString<DesignDocument>(entity.documentJson)
                    SavedProjectSummary(
                        id = entity.id,
                        title = entity.title,
                        categoryName = entity.category,
                        canvasWidthPx = entity.canvasWidthPx,
                        canvasHeightPx = entity.canvasHeightPx,
                        thumbnailPath = entity.thumbnailPath,
                        updatedAtMillis = entity.updatedAtMillis,
                        document = doc
                    )
                }.getOrNull()
            }
        }

    val savedCutouts: Flow<List<CutoutEntity>> = cutoutDao.observeAllCutouts()

    suspend fun getProject(id: String): DesignDocument? = withContext(Dispatchers.IO) {
        val entity = projectDao.getProjectById(id) ?: return@withContext null
        runCatching { json.decodeFromString<DesignDocument>(entity.documentJson) }.getOrNull()
    }

    suspend fun saveProject(document: DesignDocument): DesignDocument = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val updatedDoc = document.copy(updatedAtMillis = now)
        val thumbPath = renderAndSaveThumbnail(updatedDoc)
        val serialized = json.encodeToString(updatedDoc)

        projectDao.upsertProject(
            DesignProjectEntity(
                id = updatedDoc.id,
                title = updatedDoc.title,
                category = updatedDoc.category.name,
                canvasWidthPx = updatedDoc.canvasWidthPx,
                canvasHeightPx = updatedDoc.canvasHeightPx,
                documentJson = serialized,
                thumbnailPath = thumbPath,
                updatedAtMillis = now
            )
        )
        updatedDoc
    }

    suspend fun deleteProject(id: String) = withContext(Dispatchers.IO) {
        projectDao.deleteProjectById(id)
        File(File(context.filesDir, "projects"), "$id.png").delete()
    }

    suspend fun duplicateProject(summary: SavedProjectSummary): DesignDocument = withContext(Dispatchers.IO) {
        val copyDoc = summary.document.copy(
            id = UUID.randomUUID().toString(),
            title = "${summary.title} (Copy)",
            updatedAtMillis = System.currentTimeMillis()
        )
        saveProject(copyDoc)
    }

    suspend fun importImageUriToLocalFile(uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val importsDir = File(context.filesDir, "imports").apply { mkdirs() }
            val input = context.contentResolver.openInputStream(uri) ?: return@runCatching null
            val rawBytes = input.use { it.readBytes() }
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
            val sample = CanvasBitmapRenderer.calculateInSampleSize(
                bounds.outWidth,
                bounds.outHeight,
                1600,
                1600
            )
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val bitmap = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, opts)
                ?: return@runCatching null

            val outFile = File(importsDir, "img_${UUID.randomUUID()}.png")
            FileOutputStream(outFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
                out.flush()
            }
            outFile.absolutePath
        }.getOrNull()
    }

    suspend fun saveCutoutAsset(bitmap: Bitmap, title: String): CutoutEntity = withContext(Dispatchers.IO) {
        val id = UUID.randomUUID().toString()
        val cutoutsDir = File(context.filesDir, "cutouts").apply { mkdirs() }
        val file = File(cutoutsDir, "cutout_$id.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            out.flush()
        }
        val entity = CutoutEntity(
            id = id,
            title = title.ifBlank { "Cutout" },
            filePath = file.absolutePath,
            widthPx = bitmap.width,
            heightPx = bitmap.height,
            createdAtMillis = System.currentTimeMillis()
        )
        cutoutDao.insertCutout(entity)
        entity
    }

    suspend fun deleteCutout(cutout: CutoutEntity) = withContext(Dispatchers.IO) {
        cutoutDao.deleteCutoutById(cutout.id)
        File(cutout.filePath).delete()
    }

    private fun renderAndSaveThumbnail(doc: DesignDocument): String? {
        return runCatching {
            val projectsDir = File(context.filesDir, "projects").apply { mkdirs() }
            val thumbFile = File(projectsDir, "${doc.id}.png")
            val maxThumb = 420
            val ratio = doc.aspectRatio
            val tw = if (ratio >= 1f) maxThumb else (maxThumb * ratio).toInt().coerceAtLeast(120)
            val th = if (ratio >= 1f) (maxThumb / ratio).toInt().coerceAtLeast(120) else maxThumb
            val thumbBmp = CanvasBitmapRenderer.renderDocument(context, doc, tw, th)
            FileOutputStream(thumbFile).use { out ->
                thumbBmp.compress(Bitmap.CompressFormat.PNG, 90, out)
                out.flush()
            }
            thumbFile.absolutePath
        }.getOrNull()
    }
}
