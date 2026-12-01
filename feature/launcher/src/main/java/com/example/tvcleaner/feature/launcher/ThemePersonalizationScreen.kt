package com.example.tvcleaner.feature.launcher

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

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
    Scaffold(
        topBar = { TopAppBar(title = { Text("Themes & Personalization") }) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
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

            Text("Upstream Theme Gallery (${availableThemes.size}):", style = MaterialTheme.typography.titleMedium)

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(availableThemes) { theme ->
                    val isSelected = theme.name == selectedTheme?.name

                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(theme.title, style = MaterialTheme.typography.titleMedium)
                                Text(theme.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
                            }
                            RadioButton(
                                selected = isSelected,
                                onClick = { onSelectTheme(theme) }
                            )
                        }
                    }
                }
            }
        }
    }
}
