package com.bosz.drawui.feature.vault

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bosz.drawui.core.designsystem.DrawUiPalette
import com.bosz.drawui.core.designsystem.DrawUiPrimaryButton
import com.bosz.drawui.core.designsystem.DrawUiStatusPill
import com.bosz.drawui.core.model.InstalledAppInfo

@Composable
fun TargetAppPickerScreen(
    viewModelFactory: ViewModelProvider.Factory,
    onBack: () -> Unit,
    onSaved: () -> Unit
) {
    val pickerViewModel: TargetAppPickerViewModel = viewModel(factory = viewModelFactory)
    val state by pickerViewModel.uiState.collectAsState()

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = DrawUiPalette.Canvas,
        contentColor = DrawUiPalette.PrimaryText
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(DrawUiPalette.Canvas)
                .safeDrawingPadding()
                .padding(horizontal = 22.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onBack) {
                    Text(
                        text = "← BACK",
                        color = DrawUiPalette.SecondaryText
                    )
                }

                DrawUiStatusPill(
                    label = "${state.installedApps.size} APPS",
                    accent = DrawUiPalette.Build
                )
            }

            Text(
                text = "Target App Picker",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = DrawUiPalette.PrimaryText
            )

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = DrawUiPalette.Elevated,
                border = BorderStroke(1.dp, DrawUiPalette.Build.copy(alpha = 0.28f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "CURRENT TARGET PACKAGE",
                            style = MaterialTheme.typography.labelSmall,
                            color = DrawUiPalette.SecondaryText
                        )
                        Text(
                            text = state.selectedPackage ?: "None selected",
                            style = MaterialTheme.typography.bodyMedium,
                            color = DrawUiPalette.PrimaryText,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    if (!state.selectedPackage.isNullOrBlank()) {
                        OutlinedButton(
                            onClick = { pickerViewModel.clearSelection() },
                            enabled = !state.isSaving
                        ) {
                            Text("CLEAR")
                        }
                    }
                }
            }

            OutlinedTextField(
                value = state.manualPackageInput,
                onValueChange = pickerViewModel::onManualPackageChange,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("Manual package ID (e.g. com.android.settings)") }
            )

            DrawUiPrimaryButton(
                label = if (state.isSaving) "SAVING..." else "SAVE MANUAL PACKAGE",
                onClick = {
                    if (!state.isSaving) {
                        pickerViewModel.saveManualPackage(onSaved = onSaved)
                    }
                }
            )

            state.errorMessage?.let { err ->
                Text(
                    text = err,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            state.statusMessage?.let { msg ->
                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodySmall,
                    color = DrawUiPalette.Template
                )
            }

            OutlinedTextField(
                value = state.query,
                onValueChange = pickerViewModel::onQueryChange,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("Filter installed launchable apps") }
            )

            if (state.isLoadingApps) {
                Text(
                    text = "Scanning installed apps...",
                    style = MaterialTheme.typography.bodyMedium,
                    color = DrawUiPalette.SecondaryText
                )
            } else if (state.filteredApps.isEmpty()) {
                Text(
                    text = "No matching launchable apps found. You can enter a package ID manually above.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = DrawUiPalette.SecondaryText
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(
                        items = state.filteredApps,
                        key = { it.packageName }
                    ) { app ->
                        TargetAppRow(
                            app = app,
                            isSelected = app.packageName == state.selectedPackage,
                            enabled = !state.isSaving,
                            onClick = {
                                pickerViewModel.selectPackage(
                                    packageName = app.packageName,
                                    onSaved = onSaved
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TargetAppRow(
    app: InstalledAppInfo,
    isSelected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp),
        shape = RoundedCornerShape(16.dp),
        color = DrawUiPalette.Elevated,
        border = BorderStroke(
            width = 1.dp,
            color = if (isSelected) DrawUiPalette.Build else DrawUiPalette.Flow.copy(alpha = 0.16f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = app.label,
                    style = MaterialTheme.typography.titleMedium,
                    color = DrawUiPalette.PrimaryText,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = app.packageName,
                    style = MaterialTheme.typography.bodySmall,
                    color = DrawUiPalette.SecondaryText
                )
            }

            if (isSelected) {
                DrawUiStatusPill(
                    label = "ACTIVE",
                    accent = DrawUiPalette.Build
                )
            }
        }
    }
}
