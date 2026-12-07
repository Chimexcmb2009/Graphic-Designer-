package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.templates.DesignTemplate
import com.example.data.templates.TemplateCatalog
import com.example.model.DesignCategory
import com.example.ui.components.DesignCanvasView
import com.example.viewmodel.OnlineTemplatesUiState

enum class TemplateSourceTab(val label: String) {
    STUDIO_LIBRARY("Studio Library"),
    ONLINE_GALLERY("Online Gallery")
}

@Composable
fun TemplatesScreen(
    isWideScreen: Boolean,
    onlineState: OnlineTemplatesUiState,
    initialOnlineTab: Boolean = false,
    onFetchOnlineTemplates: (DesignCategory?, String) -> Unit,
    onEnsureOnlineLoaded: (DesignCategory?) -> Unit,
    onSelectTemplate: (DesignTemplate) -> Unit,
    onCreateBlank: (DesignCategory) -> Unit,
    modifier: Modifier = Modifier
) {
    var sourceTab by remember(initialOnlineTab) {
        mutableStateOf(if (initialOnlineTab) TemplateSourceTab.ONLINE_GALLERY else TemplateSourceTab.STUDIO_LIBRARY)
    }
    var selectedCategory by remember { mutableStateOf<DesignCategory?>(null) }
    var styleQuery by remember { mutableStateOf("") }

    LaunchedEffect(sourceTab) {
        if (sourceTab == TemplateSourceTab.ONLINE_GALLERY) {
            onEnsureOnlineLoaded(selectedCategory)
        }
    }

    val localFiltered = remember(selectedCategory) {
        if (selectedCategory == null) TemplateCatalog.allTemplates
        else TemplateCatalog.allTemplates.filter { it.category == selectedCategory }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (sourceTab == TemplateSourceTab.ONLINE_GALLERY) "Online Studio Gallery" else "Template Studio",
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = if (sourceTab == TemplateSourceTab.ONLINE_GALLERY) {
                            "Curated layouts fetched live for your next project"
                        } else {
                            "Tap any design to customize fonts, colors & images"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                FilledTonalButton(
                    onClick = { onCreateBlank(selectedCategory ?: DesignCategory.GRAPHIC) },
                    modifier = Modifier.testTag("templates_blank_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Blank")
                }
            }

            // Segmented Switch: Studio Library vs Online Gallery
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                TemplateSourceTab.entries.forEachIndexed { idx, tab ->
                    SegmentedButton(
                        selected = sourceTab == tab,
                        onClick = { sourceTab = tab },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = idx,
                            count = TemplateSourceTab.entries.size
                        ),
                        icon = {
                            if (tab == TemplateSourceTab.ONLINE_GALLERY) {
                                Icon(
                                    imageVector = Icons.Rounded.CloudDownload,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        },
                        modifier = Modifier.testTag("source_tab_${tab.name}")
                    ) {
                        Text(tab.label)
                    }
                }
            }

            // Category Filter Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedCategory == null,
                    onClick = { selectedCategory = null },
                    label = { Text("All") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                )
                DesignCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    )
                }
            }

            // Online Gallery Style Search & Refresh Bar
            if (sourceTab == TemplateSourceTab.ONLINE_GALLERY) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = styleQuery,
                        onValueChange = { styleQuery = it },
                        placeholder = { Text("Style or topic (e.g. Tech Startup, Cafe, Minimal)") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = { onFetchOnlineTemplates(selectedCategory, styleQuery) }
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("online_style_search_input")
                    )
                    Button(
                        onClick = { onFetchOnlineTemplates(selectedCategory, styleQuery) },
                        enabled = onlineState !is OnlineTemplatesUiState.Loading,
                        modifier = Modifier
                            .height(54.dp)
                            .testTag("online_fetch_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        )
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Fetch online templates")
                        Spacer(Modifier.width(4.dp))
                        Text("Fetch")
                    }
                }
            }
        }

        if (sourceTab == TemplateSourceTab.STUDIO_LIBRARY) {
            TemplateGrid(
                templates = localFiltered,
                isWideScreen = isWideScreen,
                onSelectTemplate = onSelectTemplate
            )
        } else {
            when (onlineState) {
                is OnlineTemplatesUiState.Idle -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CloudDownload,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(44.dp)
                            )
                            Text(
                                text = "Browse Fresh Online Templates",
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                text = "Fetch curated CVs, banners, flyers, and social cards from the online catalog.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Button(
                                onClick = { onFetchOnlineTemplates(selectedCategory, styleQuery) },
                                modifier = Modifier.testTag("online_empty_fetch_btn")
                            ) {
                                Text("Load Online Collection")
                            }
                        }
                    }
                }

                is OnlineTemplatesUiState.Loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                            Text(
                                text = "Fetching online template collection…",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Syncing categorized layouts & typography",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                is OnlineTemplatesUiState.Error -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Could Not Reach Online Gallery",
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                text = onlineState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error,
                                textAlign = TextAlign.Center
                            )
                            Button(onClick = { onFetchOnlineTemplates(selectedCategory, styleQuery) }) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Retry")
                            }
                        }
                    }
                }

                is OnlineTemplatesUiState.Success -> {
                    val displayed = remember(onlineState.templates, selectedCategory) {
                        if (selectedCategory == null) onlineState.templates
                        else onlineState.templates.filter { it.category == selectedCategory }
                    }
                    if (displayed.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "No ${selectedCategory?.shortLabel ?: ""} templates in this batch.",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Button(onClick = { onFetchOnlineTemplates(selectedCategory, styleQuery) }) {
                                    Text("Fetch ${selectedCategory?.shortLabel ?: "More"} Templates")
                                }
                            }
                        }
                    } else {
                        Column(modifier = Modifier.fillMaxSize()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CloudDone,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "${displayed.size} online templates ready to customize",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.tertiary
                                )
                            }
                            TemplateGrid(
                                templates = displayed,
                                isWideScreen = isWideScreen,
                                onSelectTemplate = onSelectTemplate
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TemplateGrid(
    templates: List<DesignTemplate>,
    isWideScreen: Boolean,
    onSelectTemplate: (DesignTemplate) -> Unit
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(if (isWideScreen) 3 else 2),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(templates, key = { it.id }) { template ->
            val previewDoc = remember(template.id) { template.buildDocument() }
            Card(
                onClick = { onSelectTemplate(template) },
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
                    .testTag("template_card_${template.id}")
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(190.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.background)
                            .padding(8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        DesignCanvasView(
                            document = previewDoc,
                            selectedLayerId = null,
                            interactive = false,
                            modifier = Modifier.fillMaxSize()
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(4.dp)
                        ) {
                            Text(
                                text = template.tag,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = template.category.aspectLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = template.title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = template.subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
