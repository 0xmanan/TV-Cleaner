package com.example.tvcleaner.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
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
    var selectedFilter by remember { mutableStateOf("Recommended") }
    var isAdvancedMode by remember { mutableStateOf(false) }

    val filteredPackages = remember(connectedState.packages, searchQuery, selectedFilter) {
        connectedState.packages.filter { pkg ->
            val matchesSearch = pkg.packageName.contains(searchQuery, ignoreCase = true) || pkg.label.contains(searchQuery, ignoreCase = true)
            val matchesFilter = when (selectedFilter) {
                "Recommended" -> pkg.recommendation == PackageAction.DISABLE
                "System" -> pkg.isSystem
                "User Apps" -> !pkg.isSystem
                "Disabled" -> !pkg.isEnabled
                else -> true
            }
            matchesSearch && matchesFilter
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("TV Application Cleanup (${connectedState.deviceInfo.model})") },
                actions = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        Text("Advanced Mode", style = MaterialTheme.typography.labelSmall)
                        Spacer(modifier = Modifier.width(4.dp))
                        Switch(
                            checked = isAdvancedMode,
                            onCheckedChange = { isAdvancedMode = it }
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            if (requestedActions.isNotEmpty()) {
                ExtendedFloatingActionButton(
                    onClick = { onPreparePlan(connectedState.packages) },
                    icon = { Text("🧹") },
                    text = { Text("Review Cleanup Plan (${requestedActions.size})") }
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
                label = { Text("Search TV Applications...") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(listOf("Recommended", "All", "System", "User Apps", "Disabled")) { filter ->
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
                        Text("Cleaning Step ${executionProgress.currentStep}/${executionProgress.totalSteps}: ${executionProgress.currentPackage}")
                        LinearProgressIndicator(
                            progress = { executionProgress.currentStep.toFloat() / executionProgress.totalSteps.toFloat() },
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
                    // DEFAULT SELECTION IS ALWAYS KEEP, INDEPENDENT OF RECOMMENDATIONS
                    val currentReq = requestedActions[pkg.packageName] ?: PackageAction.KEEP

                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(pkg.label, style = MaterialTheme.typography.titleMedium)
                                    Text(pkg.category, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                                Surface(
                                    color = when {
                                        pkg.recommendation == PackageAction.PROTECTED -> MaterialTheme.colorScheme.primaryContainer
                                        !pkg.isEnabled -> MaterialTheme.colorScheme.errorContainer
                                        pkg.recommendation == PackageAction.DISABLE -> MaterialTheme.colorScheme.tertiaryContainer
                                        else -> MaterialTheme.colorScheme.surfaceVariant
                                    },
                                    shape = MaterialTheme.shapes.small
                                ) {
                                    Text(
                                        text = when {
                                            pkg.recommendation == PackageAction.PROTECTED -> "PROTECTED"
                                            !pkg.isEnabled -> "DISABLED"
                                            pkg.recommendation == PackageAction.DISABLE -> "RECOMMENDED CLEANUP"
                                            else -> "KEEP"
                                        },
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))
                            Text(pkg.description, style = MaterialTheme.typography.bodyMedium)

                            if (pkg.cleanupReason.isNotBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("Why Cleanup: ${pkg.cleanupReason}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
                            }

                            if (pkg.riskAssessment.isNotBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("Safety Risk: ${pkg.riskAssessment}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                            }

                            if (isAdvancedMode) {
                                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                                Text("Technical Identifier: ${pkg.packageName}", style = MaterialTheme.typography.labelSmall)
                                Text("Type: ${if (pkg.isSystem) "System App" else "Third-Party App"}", style = MaterialTheme.typography.labelSmall)
                                Text("ADB Execution Command: pm disable-user --user 0 ${pkg.packageName}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                            }

                            if (pkg.recommendation != PackageAction.PROTECTED) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { onUpdateAction(pkg.packageName, PackageAction.DISABLE) },
                                        enabled = currentReq != PackageAction.DISABLE,
                                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                                    ) {
                                        Text("Disable App")
                                    }
                                    OutlinedButton(
                                        onClick = { onUpdateAction(pkg.packageName, PackageAction.KEEP) },
                                        enabled = currentReq != PackageAction.KEEP
                                    ) {
                                        Text("Keep App")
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
            title = { Text("Confirm Cleanup Plan") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Total Apps Selected for Cleanup: ${changePlan.totalChangesCount}")
                    Text("Protected System Components Kept Safe: ${changePlan.protectedCount}")
                    Text("A pre-cleanup snapshot will be automatically created in the Room database prior to execution.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    HorizontalDivider()
                    LazyColumn(modifier = Modifier.heightIn(max = 180.dp)) {
                        items(changePlan.items) { item ->
                            Text(
                                text = "• ${item.packageName} -> ${item.requestedAction.name}",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (item.isProtected) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = onExecutePlan) {
                    Text("Confirm & Execute Cleanup")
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
