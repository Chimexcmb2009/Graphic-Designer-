package com.example.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.local.CutoutEntity
import com.example.data.local.StudioRepository
import com.example.data.templates.TemplateCatalog
import com.example.engine.CanvasBitmapRenderer
import com.example.engine.ExportedImageResult
import com.example.engine.LocalStorageExporter
import com.example.model.BackgroundStyle
import com.example.model.CanvasBackground
import com.example.model.CvQuickFillData
import com.example.model.DesignCategory
import com.example.model.DesignDocument
import com.example.model.DesignFont
import com.example.model.DesignLayer
import com.example.model.ExportImageFormat
import com.example.model.ExportScale
import com.example.model.ImageLayer
import com.example.model.ShapeKind
import com.example.model.ShapeLayer
import com.example.model.TextAlignMode
import com.example.model.TextLayer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

sealed interface ExportUiState {
    data object Idle : ExportUiState
    data object Exporting : ExportUiState
    data class Success(val result: ExportedImageResult) : ExportUiState
    data class Error(val message: String) : ExportUiState
}

data class EditorUiState(
    val document: DesignDocument = TemplateCatalog.createBlankDocument(DesignCategory.GRAPHIC),
    val selectedLayerId: String? = null,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val isSaving: Boolean = false,
    val statusMessage: String? = null,
    val exportState: ExportUiState = ExportUiState.Idle,
    val showGridGuides: Boolean = true
) {
    val selectedLayer: DesignLayer?
        get() = document.layers.firstOrNull { it.id == selectedLayerId }
}

class EditorViewModel(
    private val appContext: Context,
    private val repository: StudioRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(EditorUiState())
    val uiState: StateFlow<EditorUiState> = _uiState.asStateFlow()

    val savedCutouts: StateFlow<List<CutoutEntity>> = repository.savedCutouts
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val undoStack = ArrayDeque<DesignDocument>()
    private val redoStack = ArrayDeque<DesignDocument>()

    fun loadProjectOrTemplate(
        projectId: String?,
        templateId: String?,
        blankCategoryName: String?,
        initialCutoutPath: String? = null
    ) {
        viewModelScope.launch {
            undoStack.clear()
            redoStack.clear()
            var loadedDoc = when {
                !projectId.isNullOrBlank() -> repository.getProject(projectId)
                    ?: TemplateCatalog.createBlankDocument(DesignCategory.GRAPHIC)
                !templateId.isNullOrBlank() -> TemplateCatalog.findTemplateById(templateId)
                    ?.buildDocument?.invoke()
                    ?: TemplateCatalog.createBlankDocument(DesignCategory.GRAPHIC)
                !blankCategoryName.isNullOrBlank() -> {
                    val cat = DesignCategory.entries.firstOrNull { it.name == blankCategoryName }
                        ?: DesignCategory.GRAPHIC
                    TemplateCatalog.createBlankDocument(cat)
                }
                else -> TemplateCatalog.allTemplates.first().buildDocument()
            }
            if (!initialCutoutPath.isNullOrBlank()) {
                val cutoutLayer = ImageLayer(
                    id = UUID.randomUUID().toString(),
                    name = "Cutout Subject",
                    localFilePath = initialCutoutPath,
                    widthFraction = 0.56f,
                    heightFraction = 0.56f,
                    cornerRadiusDp = 0f,
                    isCutout = true
                )
                loadedDoc = loadedDoc.copy(layers = loadedDoc.layers + cutoutLayer)
            }
            _uiState.value = EditorUiState(
                document = loadedDoc,
                selectedLayerId = loadedDoc.layers.lastOrNull()?.id,
                canUndo = false,
                canRedo = false
            )
        }
    }

    private fun commitChange(transform: (DesignDocument) -> DesignDocument) {
        val current = _uiState.value.document
        val next = transform(current)
        if (next == current) return
        if (undoStack.size >= 30) undoStack.removeFirst()
        undoStack.addLast(current)
        redoStack.clear()
        _uiState.update {
            it.copy(
                document = next,
                canUndo = undoStack.isNotEmpty(),
                canRedo = false
            )
        }
    }

    fun undo() {
        if (undoStack.isEmpty()) return
        val prev = undoStack.removeLast()
        redoStack.addLast(_uiState.value.document)
        _uiState.update {
            it.copy(
                document = prev,
                selectedLayerId = prev.layers.firstOrNull { l -> l.id == it.selectedLayerId }?.id,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty()
            )
        }
    }

    fun redo() {
        if (redoStack.isEmpty()) return
        val next = redoStack.removeLast()
        undoStack.addLast(_uiState.value.document)
        _uiState.update {
            it.copy(
                document = next,
                selectedLayerId = next.layers.firstOrNull { l -> l.id == it.selectedLayerId }?.id,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty()
            )
        }
    }

    fun selectLayer(layerId: String?) {
        _uiState.update { it.copy(selectedLayerId = layerId) }
    }

    fun toggleGridGuides() {
        _uiState.update { it.copy(showGridGuides = !it.showGridGuides) }
    }

    fun updateTitle(title: String) {
        commitChange { it.copy(title = title) }
    }

    fun updateCanvasRatio(widthPx: Int, heightPx: Int) {
        commitChange { it.copy(canvasWidthPx = widthPx, canvasHeightPx = heightPx) }
    }

    fun updateBackground(background: CanvasBackground) {
        commitChange { it.copy(background = background) }
    }

    fun updateLayerTransient(layerId: String, updater: (DesignLayer) -> DesignLayer) {
        _uiState.update { state ->
            val updated = state.document.layers.map { if (it.id == layerId) updater(it) else it }
            state.copy(document = state.document.copy(layers = updated))
        }
    }

    fun pushUndoSnapshot(snapshotBeforeDrag: DesignDocument) {
        if (snapshotBeforeDrag == _uiState.value.document) return
        if (undoStack.size >= 30) undoStack.removeFirst()
        undoStack.addLast(snapshotBeforeDrag)
        redoStack.clear()
        _uiState.update {
            it.copy(canUndo = undoStack.isNotEmpty(), canRedo = false)
        }
    }

    fun updateSelectedLayer(updater: (DesignLayer) -> DesignLayer) {
        val targetId = _uiState.value.selectedLayerId ?: return
        commitChange { doc ->
            doc.copy(layers = doc.layers.map { if (it.id == targetId) updater(it) else it })
        }
    }

    fun addTextLayer(text: String = "New Heading", font: DesignFont = DesignFont.SPACE_GROTESK) {
        val isLightBg = isColorLight(_uiState.value.document.background.primaryColorHex)
        val newLayer = TextLayer(
            id = UUID.randomUUID().toString(),
            name = text.take(16),
            text = text,
            font = font,
            fontSizeSp = 22f,
            colorHex = if (isLightBg) 0xFF14161D else 0xFFF5F4F0,
            align = TextAlignMode.CENTER,
            bold = true
        )
        commitChange { it.copy(layers = it.layers + newLayer) }
        _uiState.update { it.copy(selectedLayerId = newLayer.id) }
    }

    fun addShapeLayer(kind: ShapeKind, colorHex: Long = 0xFFFF5A36) {
        val newLayer = ShapeLayer(
            id = UUID.randomUUID().toString(),
            name = kind.label,
            kind = kind,
            widthFraction = if (kind == ShapeKind.LINE) 0.6f else 0.36f,
            heightFraction = when (kind) {
                ShapeKind.LINE -> 0.008f
                ShapeKind.PILL -> 0.09f
                else -> 0.24f
            },
            fillColorHex = colorHex,
            cornerRadiusDp = if (kind == ShapeKind.PILL) 40f else 14f
        )
        commitChange { it.copy(layers = it.layers + newLayer) }
        _uiState.update { it.copy(selectedLayerId = newLayer.id) }
    }

    fun addImageFromUri(uri: Uri) {
        viewModelScope.launch {
            val localPath = repository.importImageUriToLocalFile(uri)
            if (localPath == null) {
                _uiState.update { it.copy(statusMessage = "Could not load selected image") }
                return@launch
            }
            addImageFromFile(localPath, isCutout = false, label = "Photo")
        }
    }

    fun replaceImageFromUri(uri: Uri) {
        viewModelScope.launch {
            val localPath = repository.importImageUriToLocalFile(uri)
            if (localPath == null) {
                _uiState.update { it.copy(statusMessage = "Could not load selected image") }
                return@launch
            }
            replaceSelectedImageWithFile(localPath, isCutout = false)
        }
    }

    fun addImageFromFile(filePath: String, isCutout: Boolean, label: String = "Image") {
        val selected = _uiState.value.selectedLayer
        // If user selected an existing CV photo slot or image layer, offer option or insert new layer
        val newLayer = ImageLayer(
            id = UUID.randomUUID().toString(),
            name = label,
            localFilePath = filePath,
            widthFraction = 0.48f,
            heightFraction = 0.40f,
            cornerRadiusDp = if (isCutout) 0f else 14f,
            isCutout = isCutout
        )
        commitChange { it.copy(layers = it.layers + newLayer) }
        _uiState.update { it.copy(selectedLayerId = newLayer.id) }
    }

    fun replaceSelectedImageWithFile(filePath: String, isCutout: Boolean) {
        val targetId = _uiState.value.selectedLayerId ?: return
        commitChange { doc ->
            doc.copy(
                layers = doc.layers.map { layer ->
                    if (layer.id == targetId && layer is ImageLayer) {
                        layer.copy(
                            localFilePath = filePath,
                            drawableName = null,
                            isCutout = isCutout,
                            cornerRadiusDp = if (isCutout) 0f else layer.cornerRadiusDp
                        )
                    } else {
                        layer
                    }
                }
            )
        }
    }

    fun bringSelectedForward() {
        val id = _uiState.value.selectedLayerId ?: return
        commitChange { doc ->
            val idx = doc.layers.indexOfFirst { it.id == id }
            if (idx in 0 until doc.layers.lastIndex) {
                val mutable = doc.layers.toMutableList()
                val item = mutable.removeAt(idx)
                mutable.add(idx + 1, item)
                doc.copy(layers = mutable)
            } else doc
        }
    }

    fun sendSelectedBackward() {
        val id = _uiState.value.selectedLayerId ?: return
        commitChange { doc ->
            val idx = doc.layers.indexOfFirst { it.id == id }
            if (idx > 0) {
                val mutable = doc.layers.toMutableList()
                val item = mutable.removeAt(idx)
                mutable.add(idx - 1, item)
                doc.copy(layers = mutable)
            } else doc
        }
    }

    fun duplicateSelectedLayer() {
        val selected = _uiState.value.selectedLayer ?: return
        val copy: DesignLayer = when (selected) {
            is TextLayer -> selected.copy(
                id = UUID.randomUUID().toString(),
                xFraction = (selected.xFraction + 0.04f).coerceAtMost(0.92f),
                yFraction = (selected.yFraction + 0.04f).coerceAtMost(0.92f),
                cvFieldKey = null
            )
            is ShapeLayer -> selected.copy(
                id = UUID.randomUUID().toString(),
                xFraction = (selected.xFraction + 0.04f).coerceAtMost(0.92f),
                yFraction = (selected.yFraction + 0.04f).coerceAtMost(0.92f)
            )
            is ImageLayer -> selected.copy(
                id = UUID.randomUUID().toString(),
                xFraction = (selected.xFraction + 0.04f).coerceAtMost(0.92f),
                yFraction = (selected.yFraction + 0.04f).coerceAtMost(0.92f),
                cvFieldKey = null
            )
        }
        commitChange { it.copy(layers = it.layers + copy) }
        _uiState.update { it.copy(selectedLayerId = copy.id) }
    }

    fun deleteSelectedLayer() {
        val id = _uiState.value.selectedLayerId ?: return
        commitChange { doc ->
            doc.copy(layers = doc.layers.filterNot { it.id == id })
        }
        _uiState.update {
            it.copy(selectedLayerId = it.document.layers.lastOrNull()?.id)
        }
    }

    fun applyCvQuickFill(data: CvQuickFillData) {
        commitChange { TemplateCatalog.applyCvQuickFill(it, data) }
    }

    fun saveProject(onSaved: (() -> Unit)? = null) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            val saved = repository.saveProject(_uiState.value.document)
            _uiState.update {
                it.copy(
                    document = saved,
                    isSaving = false,
                    statusMessage = "Project saved locally"
                )
            }
            onSaved?.invoke()
        }
    }

    fun exportToGallery(format: ExportImageFormat, scale: ExportScale) {
        viewModelScope.launch {
            _uiState.update { it.copy(exportState = ExportUiState.Exporting) }
            val doc = _uiState.value.document
            val saved = repository.saveProject(doc)
            _uiState.update { it.copy(document = saved) }

            val targetW = (doc.canvasWidthPx * scale.multiplier).toInt().coerceIn(320, 4096)
            val targetH = (doc.canvasHeightPx * scale.multiplier).toInt().coerceIn(320, 4096)
            val bitmap = withContext(Dispatchers.Default) {
                CanvasBitmapRenderer.renderDocument(appContext, doc, targetW, targetH)
            }
            val result = LocalStorageExporter.exportToGallery(
                context = appContext,
                bitmap = bitmap,
                baseFileName = doc.title,
                format = format
            )
            _uiState.update {
                it.copy(
                    exportState = result.fold(
                        onSuccess = { info -> ExportUiState.Success(info) },
                        onFailure = { err -> ExportUiState.Error(err.message ?: "Export failed") }
                    )
                )
            }
        }
    }

    fun exportToCustomUri(uri: Uri, format: ExportImageFormat, scale: ExportScale) {
        viewModelScope.launch {
            _uiState.update { it.copy(exportState = ExportUiState.Exporting) }
            val doc = _uiState.value.document
            val targetW = (doc.canvasWidthPx * scale.multiplier).toInt().coerceIn(320, 4096)
            val targetH = (doc.canvasHeightPx * scale.multiplier).toInt().coerceIn(320, 4096)
            val bitmap = withContext(Dispatchers.Default) {
                CanvasBitmapRenderer.renderDocument(appContext, doc, targetW, targetH)
            }
            val result = LocalStorageExporter.exportToCustomUri(
                context = appContext,
                destinationUri = uri,
                bitmap = bitmap,
                format = format
            )
            _uiState.update {
                it.copy(
                    exportState = result.fold(
                        onSuccess = { info -> ExportUiState.Success(info) },
                        onFailure = { err -> ExportUiState.Error(err.message ?: "Save failed") }
                    )
                )
            }
        }
    }

    fun createShareUri(format: ExportImageFormat, scale: ExportScale, onReady: (Uri) -> Unit) {
        viewModelScope.launch {
            val doc = _uiState.value.document
            val targetW = (doc.canvasWidthPx * scale.multiplier).toInt().coerceIn(320, 3200)
            val targetH = (doc.canvasHeightPx * scale.multiplier).toInt().coerceIn(320, 3200)
            val bitmap = withContext(Dispatchers.Default) {
                CanvasBitmapRenderer.renderDocument(appContext, doc, targetW, targetH)
            }
            LocalStorageExporter.createShareUri(appContext, bitmap, doc.title, format)
                .onSuccess(onReady)
                .onFailure { err ->
                    _uiState.update { it.copy(statusMessage = err.message ?: "Share failed") }
                }
        }
    }

    fun clearExportState() {
        _uiState.update { it.copy(exportState = ExportUiState.Idle) }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    private fun isColorLight(colorHex: Long): Boolean {
        val c = colorHex.toInt()
        val r = android.graphics.Color.red(c)
        val g = android.graphics.Color.green(c)
        val b = android.graphics.Color.blue(c)
        val luma = 0.299 * r + 0.587 * g + 0.114 * b
        return luma > 150
    }

    companion object {
        fun provideFactory(appContext: Context, repository: StudioRepository): ViewModelProvider.Factory =
            viewModelFactory {
                initializer { EditorViewModel(appContext.applicationContext, repository) }
            }
    }
}
