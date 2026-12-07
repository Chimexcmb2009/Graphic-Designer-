package com.example.ui.screens

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatAlignLeft
import androidx.compose.material.icons.automirrored.rounded.FormatAlignRight
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Circle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FormatAlignCenter
import androidx.compose.material.icons.rounded.FormatBold
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Rectangle
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.CutoutEntity
import com.example.model.BackgroundStyle
import com.example.model.CanvasBackground
import com.example.model.CvQuickFillData
import com.example.model.DesignDocument
import com.example.model.DesignFont
import com.example.model.DesignLayer
import com.example.model.ImageLayer
import com.example.model.ShapeKind
import com.example.model.ShapeLayer
import com.example.model.TextAlignMode
import com.example.model.TextLayer
import com.example.ui.components.CheckerboardBackground
import com.example.ui.components.ColorSwatchRow
import com.example.ui.components.StudioPalette
import com.example.ui.components.toComposeFontFamily
import kotlin.math.roundToInt

@Composable
fun AddToolsPanel(
    onAddText: () -> Unit,
    onAddShape: (ShapeKind) -> Unit,
    onPickPhoto: () -> Unit,
    onOpenCutoutPicker: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "INSERT ELEMENTS",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            FilledTonalButton(
                onClick = onAddText,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("editor_add_text_btn")
            ) {
                Icon(Icons.Rounded.TextFields, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Add Text")
            }
            FilledTonalButton(
                onClick = onPickPhoto,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("editor_add_photo_btn")
            ) {
                Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Add Photo")
            }
        }
        Button(
            onClick = onOpenCutoutPicker,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("editor_add_cutout_btn"),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.tertiary,
                contentColor = MaterialTheme.colorScheme.onTertiary
            )
        ) {
            Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Insert Cutout / Remove Background")
        }
        Text(
            text = "SHAPES & BADGES",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ShapeKind.entries.forEach { kind ->
                OutlinedButton(
                    onClick = { onAddShape(kind) },
                    modifier = Modifier.height(42.dp)
                ) {
                    Text(kind.label)
                }
            }
        }
    }
}

@Composable
fun LayerInspectorPanel(
    layer: DesignLayer?,
    onUpdateLayer: ((DesignLayer) -> DesignLayer) -> Unit,
    onRemoveBgFromImage: (ImageLayer) -> Unit,
    onPickReplacementPhoto: () -> Unit,
    onBringForward: () -> Unit,
    onSendBackward: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit
) {
    if (layer == null) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Tap any element on the canvas to edit its font, colors, size, or background.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Arrange Actions Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = layer.name.ifBlank { "Selected Layer" },
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Row {
                IconButton(onClick = onBringForward) {
                    Icon(Icons.Rounded.ArrowUpward, contentDescription = "Bring forward")
                }
                IconButton(onClick = onSendBackward) {
                    Icon(Icons.Rounded.ArrowDownward, contentDescription = "Send backward")
                }
                IconButton(onClick = onDuplicate) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Duplicate")
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                }
            }
        }

        when (layer) {
            is TextLayer -> {
                OutlinedTextField(
                    value = layer.text,
                    onValueChange = { newText ->
                        onUpdateLayer { (it as TextLayer).copy(text = newText) }
                    },
                    label = { Text("Text Content") },
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("inspector_text_input")
                )

                Text("FONT FAMILY", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DesignFont.entries.forEach { font ->
                        FilterChip(
                            selected = layer.font == font,
                            onClick = { onUpdateLayer { (it as TextLayer).copy(font = font) } },
                            label = {
                                Text(
                                    text = font.displayName,
                                    style = TextStyle(fontFamily = font.toComposeFontFamily(), fontSize = 13.sp)
                                )
                            }
                        )
                    }
                }

                Text("TEXT COLOR", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                ColorSwatchRow(
                    selectedColorHex = layer.colorHex,
                    onColorSelected = { hex -> onUpdateLayer { (it as TextLayer).copy(colorHex = hex) } }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Size ${layer.fontSizeSp.roundToInt()}", style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(64.dp))
                    Slider(
                        value = layer.fontSizeSp,
                        onValueChange = { v -> onUpdateLayer { (it as TextLayer).copy(fontSizeSp = v) } },
                        valueRange = 7f..68f,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = layer.bold,
                        onClick = { onUpdateLayer { (it as TextLayer).copy(bold = !layer.bold) } },
                        leadingIcon = { Icon(Icons.Rounded.FormatBold, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("Bold") }
                    )
                    TextAlignMode.entries.forEach { alignMode ->
                        val icon = when (alignMode) {
                            TextAlignMode.LEFT -> Icons.AutoMirrored.Rounded.FormatAlignLeft
                            TextAlignMode.CENTER -> Icons.Rounded.FormatAlignCenter
                            TextAlignMode.RIGHT -> Icons.AutoMirrored.Rounded.FormatAlignRight
                        }
                        IconButton(
                            onClick = { onUpdateLayer { (it as TextLayer).copy(align = alignMode) } }
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = alignMode.label,
                                tint = if (layer.align == alignMode) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    FilterChip(
                        selected = layer.badgeColorHex != null,
                        onClick = {
                            onUpdateLayer {
                                val t = it as TextLayer
                                t.copy(badgeColorHex = if (t.badgeColorHex == null) 0xFFFF5A36 else null)
                            }
                        },
                        label = { Text("Pill BG") }
                    )
                }

                if (layer.badgeColorHex != null) {
                    Text("PILL COLOR", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    ColorSwatchRow(
                        selectedColorHex = layer.badgeColorHex,
                        onColorSelected = { hex -> onUpdateLayer { (it as TextLayer).copy(badgeColorHex = hex) } }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Box Width", style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(68.dp))
                    Slider(
                        value = layer.widthFraction,
                        onValueChange = { v -> onUpdateLayer { (it as TextLayer).copy(widthFraction = v) } },
                        valueRange = 0.16f..0.96f,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            is ShapeLayer -> {
                Text("SHAPE STYLE", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ShapeKind.entries.forEach { kind ->
                        FilterChip(
                            selected = layer.kind == kind,
                            onClick = { onUpdateLayer { (it as ShapeLayer).copy(kind = kind) } },
                            label = { Text(kind.label) }
                        )
                    }
                }
                Text("FILL COLOR", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                ColorSwatchRow(
                    selectedColorHex = layer.fillColorHex,
                    onColorSelected = { hex -> onUpdateLayer { (it as ShapeLayer).copy(fillColorHex = hex) } }
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Width", style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(64.dp))
                    Slider(
                        value = layer.widthFraction,
                        onValueChange = { v -> onUpdateLayer { (it as ShapeLayer).copy(widthFraction = v) } },
                        valueRange = 0.02f..1.0f,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Height", style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(64.dp))
                    Slider(
                        value = layer.heightFraction,
                        onValueChange = { v -> onUpdateLayer { (it as ShapeLayer).copy(heightFraction = v) } },
                        valueRange = 0.004f..1.0f,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Radius", style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(64.dp))
                    Slider(
                        value = layer.cornerRadiusDp,
                        onValueChange = { v -> onUpdateLayer { (it as ShapeLayer).copy(cornerRadiusDp = v) } },
                        valueRange = 0f..48f,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            is ImageLayer -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { onRemoveBgFromImage(layer) },
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .testTag("inspector_remove_bg_btn"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.tertiary,
                            contentColor = MaterialTheme.colorScheme.onTertiary
                        )
                    ) {
                        Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Remove BG")
                    }
                    OutlinedButton(
                        onClick = onPickReplacementPhoto,
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                    ) {
                        Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Replace Photo")
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Circle Mask", style = MaterialTheme.typography.bodyLarge)
                    Switch(
                        checked = layer.circleCrop,
                        onCheckedChange = { checked ->
                            onUpdateLayer { (it as ImageLayer).copy(circleCrop = checked) }
                        }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Scale W", style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(64.dp))
                    Slider(
                        value = layer.widthFraction,
                        onValueChange = { v -> onUpdateLayer { (it as ImageLayer).copy(widthFraction = v) } },
                        valueRange = 0.12f..1.0f,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Scale H", style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(64.dp))
                    Slider(
                        value = layer.heightFraction,
                        onValueChange = { v -> onUpdateLayer { (it as ImageLayer).copy(heightFraction = v) } },
                        valueRange = 0.10f..1.0f,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Common Opacity & Rotation
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Opacity ${(layer.opacity * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(84.dp))
            Slider(
                value = layer.opacity,
                onValueChange = { v ->
                    onUpdateLayer {
                        when (it) {
                            is TextLayer -> it.copy(opacity = v)
                            is ShapeLayer -> it.copy(opacity = v)
                            is ImageLayer -> it.copy(opacity = v)
                        }
                    }
                },
                valueRange = 0.1f..1f,
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Rotate ${layer.rotation.roundToInt()}°", style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(84.dp))
            Slider(
                value = layer.rotation,
                onValueChange = { v ->
                    onUpdateLayer {
                        when (it) {
                            is TextLayer -> it.copy(rotation = v)
                            is ShapeLayer -> it.copy(rotation = v)
                            is ImageLayer -> it.copy(rotation = v)
                        }
                    }
                },
                valueRange = -180f..180f,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun BackgroundInspectorPanel(
    document: DesignDocument,
    onUpdateBackground: (CanvasBackground) -> Unit,
    onResizeCanvas: (Int, Int) -> Unit
) {
    val bg = document.background
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("BACKGROUND STYLE", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BackgroundStyle.entries.forEach { st ->
                FilterChip(
                    selected = bg.style == st,
                    onClick = { onUpdateBackground(bg.copy(style = st)) },
                    label = { Text(st.label) }
                )
            }
        }

        Text("PRIMARY COLOR", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        ColorSwatchRow(
            selectedColorHex = bg.primaryColorHex,
            onColorSelected = { hex -> onUpdateBackground(bg.copy(primaryColorHex = hex)) }
        )

        if (bg.style != BackgroundStyle.SOLID) {
            Text("SECONDARY GRADIENT", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StudioPalette.gradientPairs.forEach { (c1, c2) ->
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Brush.linearGradient(listOf(Color(c1), Color(c2))))
                            .border(
                                width = if (bg.primaryColorHex == c1 && bg.secondaryColorHex == c2) 2.dp else 1.dp,
                                color = MaterialTheme.colorScheme.outline,
                                shape = RoundedCornerShape(10.dp)
                            )
                            .clickable {
                                onUpdateBackground(bg.copy(primaryColorHex = c1, secondaryColorHex = c2))
                            }
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Subtle Designer Grid", style = MaterialTheme.typography.bodyLarge)
            Switch(
                checked = bg.showSubtleGrid,
                onCheckedChange = { onUpdateBackground(bg.copy(showSubtleGrid = it)) }
            )
        }

        Text("CANVAS ASPECT PRESETS", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val presets = listOf(
                Triple("CV A4", 1240, 1754),
                Triple("Flyer 4:5", 1080, 1350),
                Triple("Square 1:1", 1440, 1440),
                Triple("Banner 16:9", 1920, 1080),
                Triple("Cover 3:1", 1500, 500)
            )
            presets.forEach { (label, w, h) ->
                val active = document.canvasWidthPx == w && document.canvasHeightPx == h
                FilterChip(
                    selected = active,
                    onClick = { onResizeCanvas(w, h) },
                    label = { Text(label) }
                )
            }
        }
    }
}

@Composable
fun LayersStackPanel(
    layers: List<DesignLayer>,
    selectedLayerId: String?,
    onSelectLayer: (String) -> Unit,
    onToggleLock: (String) -> Unit,
    onDeleteLayer: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 220.dp)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        items(layers.reversed(), key = { it.id }) { layer ->
            val selected = layer.id == selectedLayerId
            val icon = when (layer) {
                is TextLayer -> Icons.Rounded.TextFields
                is ShapeLayer -> if (layer.kind == ShapeKind.CIRCLE) Icons.Rounded.Circle else Icons.Rounded.Rectangle
                is ImageLayer -> Icons.Rounded.Image
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (selected) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceVariant
                    )
                    .clickable { onSelectLayer(layer.id) }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
                Text(
                    text = (layer as? TextLayer)?.text?.lineSequence()?.firstOrNull() ?: layer.name,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = { onToggleLock(layer.id) },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = if (layer.locked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                        contentDescription = "Lock layer",
                        modifier = Modifier.size(16.dp)
                    )
                }
                IconButton(
                    onClick = { onDeleteLayer(layer.id) },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Remove layer",
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CvQuickFillSheet(
    initialData: CvQuickFillData,
    onDismiss: () -> Unit,
    onApply: (CvQuickFillData) -> Unit
) {
    var data by remember(initialData) { mutableStateOf(initialData) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Quick-Fill Resume Details", style = MaterialTheme.typography.headlineMedium)
            Text(
                text = "Update all CV sections at once—then fine-tune fonts or colors on the canvas.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedTextField(
                value = data.fullName,
                onValueChange = { data = data.copy(fullName = it) },
                label = { Text("Full Name") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = data.roleTitle,
                onValueChange = { data = data.copy(roleTitle = it) },
                label = { Text("Role / Title") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = data.contactInfo,
                onValueChange = { data = data.copy(contactInfo = it) },
                label = { Text("Contact (Email, Phone, City)") },
                maxLines = 4,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = data.summary,
                onValueChange = { data = data.copy(summary = it) },
                label = { Text("Professional Summary") },
                maxLines = 4,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = data.experience,
                onValueChange = { data = data.copy(experience = it) },
                label = { Text("Experience") },
                maxLines = 6,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = data.skills,
                onValueChange = { data = data.copy(skills = it) },
                label = { Text("Skills") },
                maxLines = 4,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = data.education,
                onValueChange = { data = data.copy(education = it) },
                label = { Text("Education") },
                maxLines = 3,
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = { onApply(data) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("cv_quickfill_apply_btn")
            ) {
                Text("Apply to CV Canvas")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CutoutPickerSheet(
    cutouts: List<CutoutEntity>,
    onDismiss: () -> Unit,
    onSelectCutout: (CutoutEntity) -> Unit,
    onOpenCutoutLab: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Cutout Library", style = MaterialTheme.typography.headlineMedium)
                    Text("Transparent PNG subjects ready to layer", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Button(onClick = onOpenCutoutLab) {
                    Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("New Cutout")
                }
            }

            if (cutouts.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No cutouts saved yet. Tap \"New Cutout\" to remove the background from any photo.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.heightIn(max = 280.dp)
                ) {
                    items(cutouts, key = { it.id }) { item ->
                        val bmp = remember(item.filePath) {
                            BitmapFactory.decodeFile(item.filePath)?.asImageBitmap()
                        }
                        Box(
                            modifier = Modifier
                                .height(100.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                                .clickable { onSelectCutout(item) }
                        ) {
                            CheckerboardBackground(Modifier.fillMaxSize(), squareSizeDp = 8f)
                            if (bmp != null) {
                                Image(
                                    bitmap = bmp,
                                    contentDescription = item.title,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(6.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
