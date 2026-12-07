package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

object StudioPalette {
    val colors: List<Long> = listOf(
        0xFFF5F4F0, // Alabaster
        0xFFFFFFFF, // Pure White
        0xFF14161D, // Obsidian
        0xFF0E1015, // Deep Night
        0xFFFF5A36, // Coral Vermilion
        0xFFFFB547, // Amber Gold
        0xFF2EE59D, // Mint Emerald
        0xFF3B82F6, // Cobalt Blue
        0xFFA855F7, // Electric Violet
        0xFFEC4899, // Rose Magenta
        0xFF1E293B, // Slate Navy
        0xFFF4EFE6, // Warm Cream
        0xFF2B1C22, // Deep Maroon
        0xFF0A4D34, // Forest Emerald
        0xFF64748B  // Cool Gray
    )

    val gradientPairs: List<Pair<Long, Long>> = listOf(
        0xFF11131B to 0xFF2B1C22,
        0xFF0E1015 to 0xFF28163A,
        0xFF13191D to 0xFF1D2926,
        0xFFFF5A36 to 0xFFFFB547,
        0xFF1D2671 to 0xFFC33764,
        0xFF0F2027 to 0xFF2C5364,
        0xFFF4EFE6 to 0xFFE5DCCB
    )
}

@Composable
fun ColorSwatchRow(
    selectedColorHex: Long,
    onColorSelected: (Long) -> Unit,
    colors: List<Long> = StudioPalette.colors,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        colors.forEach { hex ->
            val isSelected = hex == selectedColorHex
            val c = Color(hex)
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(c)
                    .border(
                        width = if (isSelected) 2.5.dp else 1.dp,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                        shape = CircleShape
                    )
                    .clickable { onColorSelected(hex) }
                    .semantics { contentDescription = "Color swatch" },
                contentAlignment = Alignment.Center
            ) {
                if (isSelected) {
                    val iconTint = if (hex == 0xFFF5F4F0 || hex == 0xFFFFFFFF || hex == 0xFFF4EFE6 || hex == 0xFFFFB547 || hex == 0xFF2EE59D) {
                        Color(0xFF14161D)
                    } else {
                        Color.White
                    }
                    androidx.compose.material3.Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Selected",
                        tint = iconTint,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun CheckerboardBackground(
    modifier: Modifier = Modifier,
    squareSizeDp: Float = 12f
) {
    Canvas(modifier = modifier) {
        val step = squareSizeDp.dp.toPx().coerceAtLeast(8f)
        val cols = (size.width / step).toInt() + 1
        val rows = (size.height / step).toInt() + 1
        val light = Color(0xFF282C38)
        val dark = Color(0xFF1C1F29)
        for (r in 0..rows) {
            for (c in 0..cols) {
                drawRect(
                    color = if ((r + c) % 2 == 0) light else dark,
                    topLeft = Offset(c * step, r * step),
                    size = Size(step, step)
                )
            }
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        if (actionLabel != null && onAction != null) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onAction)
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            )
        }
    }
}
