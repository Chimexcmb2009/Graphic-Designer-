package com.example.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.local.CutoutEntity
import com.example.data.local.StudioRepository
import com.example.engine.BackgroundRemover
import com.example.engine.CanvasBitmapRenderer
import com.example.engine.ExportedImageResult
import com.example.engine.LocalStorageExporter
import com.example.engine.RemovalMode
import com.example.model.ExportImageFormat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class BackdropPreviewStyle(val label: String) {
    CHECKERBOARD("Transparent"),
    STUDIO_WHITE("Studio White"),
    OBSIDIAN("Obsidian"),
    CORAL_GLOW("Coral Glow")
}

data class CutoutUiState(
    val sourceTitle: String = "Portrait Sample",
    val originalBitmap: Bitmap? = null,
    val currentBitmap: Bitmap? = null,
    val mode: RemovalMode = RemovalMode.AUTO_SMART,
    val tolerance: Float = 36f,
    val featherRadius: Int = 2,
    val brushSizeFraction: Float = 0.06f,
    val backdropPreview: BackdropPreviewStyle = BackdropPreviewStyle.CHECKERBOARD,
    val isProcessing: Boolean = false,
    val canUndo: Boolean = false,
    val statusMessage: String? = null,
    val exportResult: ExportedImageResult? = null
)

class CutoutViewModel(
    private val appContext: Context,
    private val repository: StudioRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(CutoutUiState())
    val uiState: StateFlow<CutoutUiState> = _uiState.asStateFlow()

    val savedCutouts: StateFlow<List<CutoutEntity>> = repository.savedCutouts
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val undoStack = ArrayDeque<Bitmap>()

    init {
        loadSampleDrawable(R.drawable.img_sample_portrait, "Portrait Sample")
    }

    fun loadSampleDrawable(resId: Int, title: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessing = true, sourceTitle = title) }
            val bmp = withContext(Dispatchers.IO) {
                val decoded = BitmapFactory.decodeResource(appContext.resources, resId)
                BackgroundRemover.downscaleForEditing(decoded, 1080)
            }
            setNewSourceBitmap(bmp, title)
        }
    }

    fun loadFromFilePath(filePath: String, title: String = "Selected Layer") {
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessing = true, sourceTitle = title) }
            val bmp = withContext(Dispatchers.IO) {
                val decoded = BitmapFactory.decodeFile(filePath) ?: return@withContext null
                BackgroundRemover.downscaleForEditing(decoded, 1080)
            }
            if (bmp != null) {
                setNewSourceBitmap(bmp, title)
            } else {
                _uiState.update { it.copy(isProcessing = false, statusMessage = "Failed to load image") }
            }
        }
    }

    fun loadFromUri(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessing = true) }
            val bmp = withContext(Dispatchers.IO) {
                appContext.contentResolver.openInputStream(uri)?.use { stream ->
                    val raw = stream.readBytes()
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeByteArray(raw, 0, raw.size, bounds)
                    val sample = CanvasBitmapRenderer.calculateInSampleSize(
                        bounds.outWidth,
                        bounds.outHeight,
                        1200,
                        1200
                    )
                    val opts = BitmapFactory.Options().apply {
                        inSampleSize = sample
                        inPreferredConfig = Bitmap.Config.ARGB_8888
                    }
                    val decoded = BitmapFactory.decodeByteArray(raw, 0, raw.size, opts)
                        ?: return@withContext null
                    BackgroundRemover.downscaleForEditing(decoded, 1080)
                }
            }
            if (bmp != null) {
                setNewSourceBitmap(bmp, "Imported Photo")
            } else {
                _uiState.update { it.copy(isProcessing = false, statusMessage = "Unable to decode photo") }
            }
        }
    }

    private fun setNewSourceBitmap(bitmap: Bitmap, title: String) {
        undoStack.clear()
        _uiState.update {
            it.copy(
                sourceTitle = title,
                originalBitmap = bitmap,
                currentBitmap = bitmap.copy(Bitmap.Config.ARGB_8888, true),
                isProcessing = false,
                canUndo = false,
                statusMessage = null,
                exportResult = null
            )
        }
    }

    fun setMode(mode: RemovalMode) {
        _uiState.update { it.copy(mode = mode) }
    }

    fun setTolerance(value: Float) {
        _uiState.update { it.copy(tolerance = value) }
    }

    fun setFeather(value: Int) {
        _uiState.update { it.copy(featherRadius = value) }
    }

    fun setBrushSize(fraction: Float) {
        _uiState.update { it.copy(brushSizeFraction = fraction) }
    }

    fun setBackdropPreview(style: BackdropPreviewStyle) {
        _uiState.update { it.copy(backdropPreview = style) }
    }

    fun runAutoRemoveBackground() {
        val original = _uiState.value.originalBitmap ?: return
        val current = _uiState.value.currentBitmap
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessing = true) }
            if (current != null) pushUndo(current)
            val (result, label) = BackgroundRemover.autoRemoveBackground(
                original = original,
                tolerance = _uiState.value.tolerance,
                featherRadius = _uiState.value.featherRadius
            )
            _uiState.update {
                it.copy(
                    currentBitmap = result,
                    isProcessing = false,
                    canUndo = undoStack.isNotEmpty(),
                    statusMessage = label
                )
            }
        }
    }

    fun handleMagicTap(xFraction: Float, yFraction: Float) {
        val current = _uiState.value.currentBitmap ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessing = true) }
            pushUndo(current)
            val result = BackgroundRemover.removeRegionAtPoint(
                current = current,
                xFraction = xFraction,
                yFraction = yFraction,
                tolerance = _uiState.value.tolerance,
                featherRadius = _uiState.value.featherRadius
            )
            _uiState.update {
                it.copy(
                    currentBitmap = result,
                    isProcessing = false,
                    canUndo = undoStack.isNotEmpty(),
                    statusMessage = "Region erased"
                )
            }
        }
    }

    fun applyBrushStroke(pointsNormalized: List<Pair<Float, Float>>, erase: Boolean) {
        val current = _uiState.value.currentBitmap ?: return
        val original = _uiState.value.originalBitmap ?: return
        if (pointsNormalized.isEmpty()) return
        viewModelScope.launch {
            pushUndo(current)
            val updated = withContext(Dispatchers.Default) {
                BackgroundRemover.applyBrushStroke(
                    current = current,
                    original = original,
                    pointsNormalized = pointsNormalized,
                    brushRadiusFraction = _uiState.value.brushSizeFraction,
                    erase = erase
                )
            }
            _uiState.update {
                it.copy(
                    currentBitmap = updated,
                    canUndo = undoStack.isNotEmpty()
                )
            }
        }
    }

    fun undo() {
        if (undoStack.isEmpty()) return
        val prev = undoStack.removeLast()
        _uiState.update {
            it.copy(
                currentBitmap = prev,
                canUndo = undoStack.isNotEmpty()
            )
        }
    }

    fun resetToOriginal() {
        val orig = _uiState.value.originalBitmap ?: return
        _uiState.value.currentBitmap?.let { pushUndo(it) }
        _uiState.update {
            it.copy(
                currentBitmap = orig.copy(Bitmap.Config.ARGB_8888, true),
                canUndo = undoStack.isNotEmpty(),
                statusMessage = "Reset to original"
            )
        }
    }

    fun exportTransparentPngToGallery() {
        val bmp = _uiState.value.currentBitmap ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessing = true) }
            val result = LocalStorageExporter.exportToGallery(
                context = appContext,
                bitmap = bmp,
                baseFileName = "${_uiState.value.sourceTitle}_cutout",
                format = ExportImageFormat.PNG
            )
            _uiState.update {
                it.copy(
                    isProcessing = false,
                    exportResult = result.getOrNull(),
                    statusMessage = result.fold(
                        onSuccess = { info -> "Saved PNG to ${info.locationDescription}" },
                        onFailure = { err -> err.message ?: "Export failed" }
                    )
                )
            }
        }
    }

    fun exportToCustomUri(uri: Uri) {
        val bmp = _uiState.value.currentBitmap ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessing = true) }
            val result = LocalStorageExporter.exportToCustomUri(
                context = appContext,
                destinationUri = uri,
                bitmap = bmp,
                format = ExportImageFormat.PNG
            )
            _uiState.update {
                it.copy(
                    isProcessing = false,
                    exportResult = result.getOrNull(),
                    statusMessage = result.fold(
                        onSuccess = { "Transparent PNG saved to chosen folder" },
                        onFailure = { err -> err.message ?: "Save failed" }
                    )
                )
            }
        }
    }

    fun saveCutoutAndGetFile(onSaved: (CutoutEntity) -> Unit) {
        val bmp = _uiState.value.currentBitmap ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessing = true) }
            val entity = repository.saveCutoutAsset(bmp, _uiState.value.sourceTitle)
            _uiState.update {
                it.copy(
                    isProcessing = false,
                    statusMessage = "Cutout saved to Studio Library"
                )
            }
            onSaved(entity)
        }
    }

    fun clearStatus() {
        _uiState.update { it.copy(statusMessage = null, exportResult = null) }
    }

    private fun pushUndo(bitmap: Bitmap) {
        if (undoStack.size >= 15) undoStack.removeFirst()
        undoStack.addLast(bitmap.copy(Bitmap.Config.ARGB_8888, true))
    }

    companion object {
        fun provideFactory(appContext: Context, repository: StudioRepository): ViewModelProvider.Factory =
            viewModelFactory {
                initializer { CutoutViewModel(appContext.applicationContext, repository) }
            }
    }
}
