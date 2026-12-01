package com.example.tvcleaner.feature.launcher

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog

@Composable
fun rememberThemeScreenshot(themeName: String): ImageBitmap? {
    val context = LocalContext.current
    return remember(themeName) {
        try {
            context.assets.open("themes/$themeName/screenshot.jpg").use { stream ->
                BitmapFactory.decodeStream(stream)?.asImageBitmap()
            }
        } catch (_: Exception) {
            null
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemePersonalizationScreen(
    availableThemes: List<ThemeItem>,
    selectedTheme: ThemeItem?,
    operationStatus: String?,
    onSelectTheme: (ThemeItem) -> Unit,
    onApplyTheme: () -> Unit,
    onPushWallpaper: (ByteArray) -> Unit
) {
    var previewingTheme by remember { mutableStateOf<ThemeItem?>(null) }

    Scaffold(
        topBar = { TopAppBar(title = { Text("TV Home Theme Marketplace") }) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Selected Active Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Selected Theme: ${selectedTheme?.title ?: "None"}", style = MaterialTheme.typography.titleMedium)
                    Text(selectedTheme?.description ?: "Select a theme from the gallery below", style = MaterialTheme.typography.bodySmall)
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = onApplyTheme,
                        enabled = selectedTheme != null,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Apply Selected Theme to TV")
                    }
                }
            }

            if (operationStatus != null) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Text(
                        text = operationStatus,
                        modifier = Modifier.padding(12.dp),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            Text("Visual Theme Gallery (${availableThemes.size}):", style = MaterialTheme.typography.titleMedium)

            // Two-column visual theme grid
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(availableThemes) { theme ->
                    val isSelected = theme.name == selectedTheme?.name
                    val bitmap = rememberThemeScreenshot(theme.name)

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onSelectTheme(theme)
                                previewingTheme = theme
                            },
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface
                        )
                    ) {
                        Column {
                            if (bitmap != null) {
                                Image(
                                    bitmap = bitmap,
                                    contentDescription = theme.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(110.dp)
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(110.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(theme.title, style = MaterialTheme.typography.titleSmall)
                                }
                            }

                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(theme.title, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                                Text(theme.description, style = MaterialTheme.typography.bodySmall, maxLines = 2, color = MaterialTheme.colorScheme.outline)

                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedButton(
                                        onClick = { previewingTheme = theme },
                                        modifier = Modifier.weight(1f),
                                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                                    ) {
                                        Text("Preview", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Fullscreen Theme Preview Dialog
    val currentPreview = previewingTheme
    if (currentPreview != null) {
        val previewBitmap = rememberThemeScreenshot(currentPreview.name)

        Dialog(onDismissRequest = { previewingTheme = null }) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentHeight(),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Theme Preview: ${currentPreview.title}", style = MaterialTheme.typography.titleMedium)

                    if (previewBitmap != null) {
                        Image(
                            bitmap = previewBitmap,
                            contentDescription = currentPreview.title,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp)
                        )
                    }

                    Text(currentPreview.description, style = MaterialTheme.typography.bodyMedium)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                onSelectTheme(currentPreview)
                                onApplyTheme()
                                previewingTheme = null
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Apply to TV")
                        }

                        TextButton(
                            onClick = { previewingTheme = null },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Close")
                        }
                    }
                }
            }
        }
    }
}
