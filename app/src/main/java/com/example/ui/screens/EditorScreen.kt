package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.templates.TemplateCatalog
import com.example.model.DesignCategory
import com.example.model.DesignDocument
import com.example.model.ExportImageFormat
import com.example.model.ExportScale
import com.example.model.ImageLayer
import com.example.ui.components.DesignCanvasView
import com.example.ui.components.ExportBottomSheet
import com.example.viewmodel.EditorViewModel

private enum class EditorDockTab(val label: String) {
    ADD("Add"),
    INSPECT("Edit"),
    BACKGROUND("Backdrop"),
    LAYERS("Layers")
}

@Composable
fun EditorScreen(
    viewModel: EditorViewModel,
    onNavigateBack: () -> Unit,
    onOpenCutoutLabForNewLayer: () -> Unit,
    onOpenCutoutLabForImageLayer: (ImageLayer) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val savedCutouts by viewModel.savedCutouts.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    var activeDockTab by remember { mutableStateOf(EditorDockTab.INSPECT) }
    var showExportSheet by remember { mutableStateOf(false) }
    var showCvQuickFill by remember { mutableStateOf(false) }
    var showCutoutPicker by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var pendingSafScale by remember { mutableStateOf(ExportScale.HIGH) }
    var pendingSafFormat by remember { mutableStateOf(ExportImageFormat.PNG) }
    var replaceModeForPhoto by remember { mutableStateOf(false) }
    var dragSnapshot by remember { mutableStateOf<DesignDocument?>(null) }

    BackHandler {
        viewModel.saveProject {
            onNavigateBack()
        }
    }

    LaunchedEffect(state.selectedLayerId) {
        if (state.selectedLayerId != null && activeDockTab == EditorDockTab.ADD) {
            activeDockTab = EditorDockTab.INSPECT
        }
    }

    LaunchedEffect(state.statusMessage) {
        state.statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            if (replaceModeForPhoto) {
                replaceModeForPhoto = false
                viewModel.replaceImageFromUri(uri)
            } else {
                viewModel.addImageFromUri(uri)
            }
        }
    }

    val safPngLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/png")
    ) { uri ->
        uri?.let { viewModel.exportToCustomUri(it, ExportImageFormat.PNG, pendingSafScale) }
    }

    val safJpegLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/jpeg")
    ) { uri ->
        uri?.let { viewModel.exportToCustomUri(it, ExportImageFormat.JPEG, pendingSafScale) }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(
                            onClick = {
                                viewModel.saveProject { onNavigateBack() }
                            },
                            modifier = Modifier.testTag("editor_back_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to Studio")
                        }
                        Column(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { showRenameDialog = true }
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = state.document.title,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${state.document.canvasWidthPx}×${state.document.canvasHeightPx} px",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { viewModel.undo() },
                            enabled = state.canUndo,
                            modifier = Modifier.testTag("editor_undo_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo")
                        }
                        IconButton(
                            onClick = { viewModel.redo() },
                            enabled = state.canRedo,
                            modifier = Modifier.testTag("editor_redo_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Redo, contentDescription = "Redo")
                        }
                        IconButton(
                            onClick = { viewModel.saveProject() },
                            modifier = Modifier.testTag("editor_save_button")
                        ) {
                            Icon(Icons.Rounded.Save, contentDescription = "Save Project")
                        }
                        Button(
                            onClick = {
                                viewModel.clearExportState()
                                showExportSheet = true
                            },
                            modifier = Modifier
                                .height(40.dp)
                                .padding(end = 4.dp)
                                .testTag("editor_export_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary
                            )
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Export")
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding()
        ) {
            // Optional CV Quick-Fill Strip + Guide Toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (state.document.category == DesignCategory.CV) {
                    FilledTonalButton(
                        onClick = { showCvQuickFill = true },
                        modifier = Modifier
                            .height(36.dp)
                            .testTag("editor_cv_quickfill_btn")
                    ) {
                        Icon(Icons.Rounded.Badge, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Quick-Fill CV", style = MaterialTheme.typography.labelLarge)
                    }
                } else {
                    Text(
                        text = state.document.category.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }

                IconButton(
                    onClick = { viewModel.toggleGridGuides() },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GridOn,
                        contentDescription = "Toggle guides",
                        tint = if (state.showGridGuides) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Center Interactive Canvas Workspace
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                DesignCanvasView(
                    document = state.document,
                    selectedLayerId = state.selectedLayerId,
                    interactive = true,
                    showGridGuides = state.showGridGuides,
                    onSelectLayer = { id -> viewModel.selectLayer(id) },
                    onDragStart = { dragSnapshot = state.document },
                    onDragLayer = { id, dx, dy ->
                        viewModel.updateLayerTransient(id) { layer ->
                            val nx = (layer.xFraction + dx).coerceIn(0.02f, 0.98f)
                            val ny = (layer.yFraction + dy).coerceIn(0.02f, 0.98f)
                            when (layer) {
                                is com.example.model.TextLayer -> layer.copy(xFraction = nx, yFraction = ny)
                                is com.example.model.ShapeLayer -> layer.copy(xFraction = nx, yFraction = ny)
                                is ImageLayer -> layer.copy(xFraction = nx, yFraction = ny)
                            }
                        }
                    },
                    onDragEnd = {
                        dragSnapshot?.let { snap -> viewModel.pushUndoSnapshot(snap) }
                        dragSnapshot = null
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Bottom Inspector Panel + Tool Dock
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outline,
                        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
                    )
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Inspector Content Area
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 140.dp, max = 236.dp)
                    ) {
                        when (activeDockTab) {
                            EditorDockTab.ADD -> AddToolsPanel(
                                onAddText = { viewModel.addTextLayer() },
                                onAddShape = { kind -> viewModel.addShapeLayer(kind) },
                                onPickPhoto = {
                                    replaceModeForPhoto = false
                                    photoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                onOpenCutoutPicker = { showCutoutPicker = true }
                            )
                            EditorDockTab.INSPECT -> LayerInspectorPanel(
                                layer = state.selectedLayer,
                                onUpdateLayer = { updater -> viewModel.updateSelectedLayer(updater) },
                                onRemoveBgFromImage = { imgLayer -> onOpenCutoutLabForImageLayer(imgLayer) },
                                onPickReplacementPhoto = {
                                    replaceModeForPhoto = true
                                    photoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                onBringForward = { viewModel.bringSelectedForward() },
                                onSendBackward = { viewModel.sendSelectedBackward() },
                                onDuplicate = { viewModel.duplicateSelectedLayer() },
                                onDelete = { viewModel.deleteSelectedLayer() }
                            )
                            EditorDockTab.BACKGROUND -> BackgroundInspectorPanel(
                                document = state.document,
                                onUpdateBackground = { bg -> viewModel.updateBackground(bg) },
                                onResizeCanvas = { w, h -> viewModel.updateCanvasRatio(w, h) }
                            )
                            EditorDockTab.LAYERS -> LayersStackPanel(
                                layers = state.document.layers,
                                selectedLayerId = state.selectedLayerId,
                                onSelectLayer = { id ->
                                    viewModel.selectLayer(id)
                                    activeDockTab = EditorDockTab.INSPECT
                                },
                                onToggleLock = { id ->
                                    viewModel.selectLayer(id)
                                    viewModel.updateSelectedLayer { layer ->
                                        when (layer) {
                                            is com.example.model.TextLayer -> layer.copy(locked = !layer.locked)
                                            is com.example.model.ShapeLayer -> layer.copy(locked = !layer.locked)
                                            is ImageLayer -> layer.copy(locked = !layer.locked)
                                        }
                                    }
                                },
                                onDeleteLayer = { id ->
                                    viewModel.selectLayer(id)
                                    viewModel.deleteSelectedLayer()
                                }
                            )
                        }
                    }

                    // Bottom Dock Tabs
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        EditorDockTab.entries.forEach { tab ->
                            val selected = activeDockTab == tab
                            val icon = when (tab) {
                                EditorDockTab.ADD -> Icons.Rounded.AddCircleOutline
                                EditorDockTab.INSPECT -> Icons.Rounded.Tune
                                EditorDockTab.BACKGROUND -> Icons.Rounded.Palette
                                EditorDockTab.LAYERS -> Icons.Rounded.Layers
                            }
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (selected) MaterialTheme.colorScheme.primaryContainer
                                        else MaterialTheme.colorScheme.surfaceVariant
                                    )
                                    .clickable { activeDockTab = tab }
                                    .padding(horizontal = 14.dp, vertical = 6.dp)
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = tab.label,
                                    tint = if (selected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showExportSheet) {
        ExportBottomSheet(
            baseWidthPx = state.document.canvasWidthPx,
            baseHeightPx = state.document.canvasHeightPx,
            exportState = state.exportState,
            onDismiss = { showExportSheet = false },
            onExportGallery = { fmt, scale -> viewModel.exportToGallery(fmt, scale) },
            onExportCustomFolder = { fmt, scale ->
                pendingSafFormat = fmt
                pendingSafScale = scale
                val safeTitle = state.document.title.replace(" ", "_").lowercase()
                if (fmt == ExportImageFormat.PNG) {
                    safPngLauncher.launch("$safeTitle.png")
                } else {
                    safJpegLauncher.launch("$safeTitle.jpg")
                }
            },
            onShare = { fmt, scale ->
                viewModel.createShareUri(fmt, scale) { uri ->
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = fmt.mimeType
                        putExtra(Intent.EXTRA_STREAM, uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(Intent.createChooser(shareIntent, "Share Design"))
                }
            }
        )
    }

    if (showCvQuickFill) {
        val currentData = remember(state.document) {
            TemplateCatalog.extractCvQuickFill(state.document)
        }
        CvQuickFillSheet(
            initialData = currentData,
            onDismiss = { showCvQuickFill = false },
            onApply = { updated ->
                viewModel.applyCvQuickFill(updated)
                showCvQuickFill = false
            }
        )
    }

    if (showCutoutPicker) {
        CutoutPickerSheet(
            cutouts = savedCutouts,
            onDismiss = { showCutoutPicker = false },
            onSelectCutout = { entity ->
                viewModel.addImageFromFile(entity.filePath, isCutout = true, label = entity.title)
                showCutoutPicker = false
            },
            onOpenCutoutLab = {
                showCutoutPicker = false
                onOpenCutoutLabForNewLayer()
            }
        )
    }

    if (showRenameDialog) {
        var draftTitle by remember(state.document.title) { mutableStateOf(state.document.title) }
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            title = { Text("Rename Design") },
            text = {
                OutlinedTextField(
                    value = draftTitle,
                    onValueChange = { draftTitle = it },
                    singleLine = true,
                    label = { Text("Project Title") }
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (draftTitle.isNotBlank()) viewModel.updateTitle(draftTitle.trim())
                    showRenameDialog = false
                }) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
