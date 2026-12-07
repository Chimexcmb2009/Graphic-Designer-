package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Colorize
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Healing
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.engine.RemovalMode
import com.example.ui.components.CheckerboardBackground
import com.example.viewmodel.BackdropPreviewStyle
import com.example.viewmodel.CutoutViewModel
import kotlin.math.min
import kotlin.math.roundToInt

@Composable
fun CutoutLabScreen(
    viewModel: CutoutViewModel,
    openedFromEditor: Boolean,
    onNavigateBack: (() -> Unit)?,
    onUseCutoutInDesign: (filePath: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let { viewModel.loadFromUri(it) }
    }

    val createPngLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/png")
    ) { uri ->
        uri?.let { viewModel.exportToCustomUri(it) }
    }

    val activeStrokeOffsets = remember { mutableStateListOf<Offset>() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Top Header & Photo Pickers
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (onNavigateBack != null) {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
                Column {
                    Text(
                        text = "Background Removal Lab",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = state.sourceTitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { viewModel.undo() },
                    enabled = state.canUndo && !state.isProcessing
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo")
                }
                IconButton(
                    onClick = { viewModel.resetToOriginal() },
                    enabled = state.originalBitmap != null && !state.isProcessing
                ) {
                    Icon(Icons.Rounded.RestartAlt, contentDescription = "Reset")
                }
                FilledTonalButton(
                    onClick = {
                        photoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.testTag("cutout_pick_photo_button")
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Pick Photo")
                }
            }
        }

        // Sample Quick-Load & Backdrop Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterChip(
                selected = state.sourceTitle == "Portrait Sample",
                onClick = { viewModel.loadSampleDrawable(R.drawable.img_sample_portrait, "Portrait Sample") },
                label = { Text("Portrait Demo") }
            )
            FilterChip(
                selected = state.sourceTitle == "Product Sample",
                onClick = { viewModel.loadSampleDrawable(R.drawable.img_sample_product, "Product Demo".let { "Product Sample" }) },
                label = { Text("Object Demo") }
            )
            Spacer(Modifier.width(4.dp))
            BackdropPreviewStyle.entries.forEach { bg ->
                FilterChip(
                    selected = state.backdropPreview == bg,
                    onClick = { viewModel.setBackdropPreview(bg) },
                    label = { Text(bg.label) }
                )
            }
        }

        // Status / Export Banner
        state.statusMessage?.let { msg ->
            Surface(
                color = if (state.exportResult != null) MaterialTheme.colorScheme.tertiaryContainer
                else MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = if (state.exportResult != null) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Interactive Cutout Preview Stage
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(20.dp))
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp)),
            contentAlignment = Alignment.Center
        ) {
            // Backdrop Layer
            when (state.backdropPreview) {
                BackdropPreviewStyle.CHECKERBOARD -> CheckerboardBackground(Modifier.fillMaxSize())
                BackdropPreviewStyle.STUDIO_WHITE -> Box(Modifier.fillMaxSize().background(Color(0xFFF6F6F4)))
                BackdropPreviewStyle.OBSIDIAN -> Box(Modifier.fillMaxSize().background(Color(0xFF0E1015)))
                BackdropPreviewStyle.CORAL_GLOW -> Box(
                    Modifier.fillMaxSize().background(
                        Brush.linearGradient(listOf(Color(0xFFFF5A36), Color(0xFFFFB547)))
                    )
                )
            }

            val bmp: Bitmap? = state.currentBitmap
            if (bmp != null) {
                val density = LocalDensity.current
                val boxW = with(density) { maxWidth.toPx() }
                val boxH = with(density) { maxHeight.toPx() }
                val bmpRatio = bmp.width.toFloat() / bmp.height.coerceAtLeast(1)
                val boxRatio = boxW / boxH.coerceAtLeast(1f)

                val (drawW, drawH) = if (bmpRatio > boxRatio) {
                    boxW to (boxW / bmpRatio)
                } else {
                    (boxH * bmpRatio) to boxH
                }
                val left = (boxW - drawW) / 2f
                val top = (boxH - drawH) / 2f

                val imgBitmap = remember(bmp) { bmp.asImageBitmap() }

                val pointerModifier = when (state.mode) {
                    RemovalMode.MAGIC_WAND -> Modifier.pointerInput(bmp, state.tolerance, state.featherRadius) {
                        detectTapGestures { offset ->
                            val nx = ((offset.x - left) / drawW).coerceIn(0f, 1f)
                            val ny = ((offset.y - top) / drawH).coerceIn(0f, 1f)
                            viewModel.handleMagicTap(nx, ny)
                        }
                    }
                    RemovalMode.BRUSH_ERASE, RemovalMode.BRUSH_RESTORE -> {
                        val eraseMode = state.mode == RemovalMode.BRUSH_ERASE
                        Modifier.pointerInput(bmp, state.mode, state.brushSizeFraction) {
                            detectDragGestures(
                                onDragStart = { start ->
                                    activeStrokeOffsets.clear()
                                    activeStrokeOffsets.add(start)
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    activeStrokeOffsets.add(change.position)
                                },
                                onDragEnd = {
                                    val normalized = activeStrokeOffsets.map { pt ->
                                        ((pt.x - left) / drawW).coerceIn(0f, 1f) to
                                            ((pt.y - top) / drawH).coerceIn(0f, 1f)
                                    }
                                    activeStrokeOffsets.clear()
                                    viewModel.applyBrushStroke(normalized, erase = eraseMode)
                                },
                                onDragCancel = {
                                    activeStrokeOffsets.clear()
                                }
                            )
                        }
                    }
                    RemovalMode.AUTO_SMART -> Modifier
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(pointerModifier)
                ) {
                    Image(
                        bitmap = imgBitmap,
                        contentDescription = "Cutout preview",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )

                    if (activeStrokeOffsets.isNotEmpty()) {
                        val strokeWidthPx = (state.brushSizeFraction * min(drawW, drawH) * 2f)
                            .coerceIn(10f, 140f)
                        val strokeColor = if (state.mode == RemovalMode.BRUSH_ERASE) {
                            Color(0x99FF5A36)
                        } else {
                            Color(0x992EE59D)
                        }
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            if (activeStrokeOffsets.size == 1) {
                                drawCircle(
                                    color = strokeColor,
                                    radius = strokeWidthPx / 2f,
                                    center = activeStrokeOffsets.first()
                                )
                            } else {
                                for (i in 0 until activeStrokeOffsets.lastIndex) {
                                    drawLine(
                                        color = strokeColor,
                                        start = activeStrokeOffsets[i],
                                        end = activeStrokeOffsets[i + 1],
                                        strokeWidth = strokeWidthPx,
                                        cap = StrokeCap.Round
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (state.isProcessing) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0x880E1015)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        Text(
                            text = "Isolating subject…",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                    }
                }
            }
        }

        // Removal Mode Tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            RemovalMode.entries.forEach { mode ->
                val active = state.mode == mode
                val icon = when (mode) {
                    RemovalMode.AUTO_SMART -> Icons.Rounded.AutoFixHigh
                    RemovalMode.MAGIC_WAND -> Icons.Rounded.Colorize
                    RemovalMode.BRUSH_ERASE -> Icons.Rounded.Brush
                    RemovalMode.BRUSH_RESTORE -> Icons.Rounded.Healing
                }
                FilterChip(
                    selected = active,
                    onClick = { viewModel.setMode(mode) },
                    leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text(mode.label) }
                )
            }
        }

        // Context Slider & Auto Trigger
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = state.mode.subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary
                )

                when (state.mode) {
                    RemovalMode.AUTO_SMART, RemovalMode.MAGIC_WAND -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Tolerance ${state.tolerance.roundToInt()}",
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.width(96.dp)
                            )
                            Slider(
                                value = state.tolerance,
                                onValueChange = { viewModel.setTolerance(it) },
                                valueRange = 10f..85f,
                                modifier = Modifier.weight(1f),
                                colors = SliderDefaults.colors(thumbColor = MaterialTheme.colorScheme.primary)
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Soft Edge ${state.featherRadius}px",
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.width(96.dp)
                            )
                            Slider(
                                value = state.featherRadius.toFloat(),
                                onValueChange = { viewModel.setFeather(it.roundToInt()) },
                                valueRange = 0f..5f,
                                steps = 4,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (state.mode == RemovalMode.AUTO_SMART) {
                            Button(
                                onClick = { viewModel.runAutoRemoveBackground() },
                                enabled = !state.isProcessing,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("cutout_auto_remove_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary
                                )
                            ) {
                                Icon(Icons.Rounded.AutoFixHigh, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("Auto Remove Background")
                            }
                        }
                    }
                    RemovalMode.BRUSH_ERASE, RemovalMode.BRUSH_RESTORE -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Brush ${(state.brushSizeFraction * 100).roundToInt()}%",
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.width(96.dp)
                            )
                            Slider(
                                value = state.brushSizeFraction,
                                onValueChange = { viewModel.setBrushSize(it) },
                                valueRange = 0.02f..0.15f,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // Export Transparent PNG & Use in Design Actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilledTonalButton(
                onClick = { viewModel.exportTransparentPngToGallery() },
                enabled = !state.isProcessing && state.currentBitmap != null,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("cutout_save_png_button")
            ) {
                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Save PNG")
            }
            OutlinedButton(
                onClick = {
                    val safeName = state.sourceTitle.replace(" ", "_").lowercase()
                    createPngLauncher.launch("${safeName}_cutout.png")
                },
                enabled = !state.isProcessing && state.currentBitmap != null,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("cutout_save_as_button")
            ) {
                Icon(Icons.Rounded.FolderOpen, contentDescription = "Save to folder", modifier = Modifier.size(18.dp))
            }
            Button(
                onClick = {
                    viewModel.saveCutoutAndGetFile { entity ->
                        onUseCutoutInDesign(entity.filePath)
                    }
                },
                enabled = !state.isProcessing && state.currentBitmap != null,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("cutout_use_in_design_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.tertiary,
                    contentColor = MaterialTheme.colorScheme.onTertiary
                )
            ) {
                Icon(Icons.Rounded.Layers, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (openedFromEditor) "Apply" else "Use in Design")
            }
        }
    }
}
