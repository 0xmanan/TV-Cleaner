package com.example.tvcleaner.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.tvcleaner.core.model.ConnectionState
import com.example.tvcleaner.core.model.PackageAction
import com.example.tvcleaner.core.model.PackageItem
import com.example.tvcleaner.core.operations.ChangePlan
import com.example.tvcleaner.core.operations.ExecutionProgress

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DebloatScreen(
    connectionState: ConnectionState,
    requestedActions: Map<String, PackageAction>,
    changePlan: ChangePlan?,
    executionProgress: ExecutionProgress?,
    operationStatus: String?,
    onUpdateAction: (String, PackageAction) -> Unit,
    onPreparePlan: (List<PackageItem>) -> Unit,
    onDismissPlan: () -> Unit,
    onExecutePlan: () -> Unit
) {
    val connectedState = connectionState as? ConnectionState.Connected ?: return

    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("All") }

    val filteredPackages = remember(connectedState.packages, searchQuery, selectedFilter) {
        connectedState.packages.filter { pkg ->
            val matchesSearch = pkg.packageName.contains(searchQuery, ignoreCase = true) || pkg.label.contains(searchQuery, ignoreCase = true)
            val matchesFilter = when (selectedFilter) {
                "System" -> pkg.isSystem
                "Third-Party" -> !pkg.isSystem
                "Disabled" -> !pkg.isEnabled
                else -> true
            }
            matchesSearch && matchesFilter
        }
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Debloat Manager (${connectedState.deviceInfo.model})") }) },
        floatingActionButton = {
            if (requestedActions.isNotEmpty()) {
                ExtendedFloatingActionButton(
                    onClick = { onPreparePlan(connectedState.packages) },
                    icon = { Text("📋") },
                    text = { Text("Preview Plan (${requestedActions.size})") }
                )
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text("Search Packages...") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("All", "System", "Third-Party", "Disabled").forEach { filter ->
                    FilterChip(
                        selected = selectedFilter == filter,
                        onClick = { selectedFilter = filter },
                        label = { Text(filter) }
                    )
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

            if (executionProgress != null) {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Executing Step ${executionProgress.currentStep}/${executionProgress.totalSteps}: ${executionProgress.currentPackage}")
                        LinearProgressIndicator(
                            progress = executionProgress.currentStep.toFloat() / executionProgress.totalSteps.toFloat(),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filteredPackages) { pkg ->
                    val currentReq = requestedActions[pkg.packageName] ?: pkg.recommendation

                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(pkg.label, style = MaterialTheme.typography.titleMedium)
                                    Text(pkg.packageName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
                                }
                                Surface(
                                    color = when {
                                        pkg.recommendation == PackageAction.PROTECTED -> MaterialTheme.colorScheme.primaryContainer
                                        !pkg.isEnabled -> MaterialTheme.colorScheme.errorContainer
                                        else -> MaterialTheme.colorScheme.surfaceVariant
                                    },
                                    shape = MaterialTheme.shapes.small
                                ) {
                                    Text(
                                        text = if (pkg.recommendation == PackageAction.PROTECTED) "PROTECTED" else if (!pkg.isEnabled) "DISABLED" else "ENABLED",
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            }

                            if (pkg.recommendation != PackageAction.PROTECTED) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = { onUpdateAction(pkg.packageName, PackageAction.DISABLE) },
                                        enabled = currentReq != PackageAction.DISABLE
                                    ) {
                                        Text("Disable")
                                    }
                                    OutlinedButton(
                                        onClick = { onUpdateAction(pkg.packageName, PackageAction.KEEP) },
                                        enabled = currentReq != PackageAction.KEEP
                                    ) {
                                        Text("Keep")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (changePlan != null) {
        AlertDialog(
            onDismissRequest = onDismissPlan,
            title = { Text("Preview Debloat Plan") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Total Changes: ${changePlan.totalChangesCount}")
                    Text("Protected Packages Kept Safe: ${changePlan.protectedCount}")
                    Divider()
                    LazyColumn(modifier = Modifier.heightIn(max = 200.dp)) {
                        items(changePlan.items) { item ->
                            Text(
                                text = "${item.packageName} -> ${item.requestedAction.name}",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (item.isProtected) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = onExecutePlan) {
                    Text("Confirm & Execute")
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissPlan) {
                    Text("Cancel")
                }
            }
        )
    }
}
