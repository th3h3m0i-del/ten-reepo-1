package com.bosz.drawui.feature.vault

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bosz.drawui.core.common.AppResult
import com.bosz.drawui.core.designsystem.DrawUiPalette
import com.bosz.drawui.core.designsystem.DrawUiPrimaryButton
import com.bosz.drawui.core.designsystem.DrawUiStatusPill
import com.bosz.drawui.core.model.BuildDocument
import kotlinx.coroutines.launch

@Composable
fun BuildVaultScreen(
    viewModelFactory: ViewModelProvider.Factory,
    onBack: () -> Unit,
    onOpenBuildEditor: (String) -> Unit
) {
    val vaultViewModel: BuildVaultViewModel = viewModel(factory = viewModelFactory)
    val state by vaultViewModel.uiState.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val openImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            vaultViewModel.setImporting(true)
            when (val decoded = decodeSnapshotFromUri(context, uri)) {
                is AppResult.Success -> {
                    vaultViewModel.importDecodedSnapshot(
                        decoded = decoded.value,
                        onBuildCreated = onOpenBuildEditor
                    )
                }
                is AppResult.Failure -> {
                    vaultViewModel.reportImportError(decoded.error.message)
                }
            }
        }
    }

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
                    label = "${state.builds.size} BUILDS",
                    accent = DrawUiPalette.Build
                )
            }

            Text(
                text = "Build Vault",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = DrawUiPalette.PrimaryText
            )

            Text(
                text = "WORKSPACE: ${state.workspaceName}",
                style = MaterialTheme.typography.labelMedium,
                color = DrawUiPalette.SecondaryText
            )

            if (!state.selectedTargetPackage.isNullOrBlank()) {
                Text(
                    text = "TARGET: ${state.selectedTargetPackage}",
                    style = MaterialTheme.typography.labelSmall,
                    color = DrawUiPalette.SecondaryText
                )
            }

            DrawUiPrimaryButton(
                label = if (state.isImporting) "IMPORTING SNAPSHOT..." else "IMPORT SCREENSHOT",
                onClick = {
                    if (!state.isImporting) {
                        openImageLauncher.launch(arrayOf("image/*"))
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

            if (state.builds.isEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = DrawUiPalette.Elevated,
                    border = BorderStroke(1.dp, DrawUiPalette.Build.copy(alpha = 0.22f))
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "No Build documents yet",
                            style = MaterialTheme.typography.titleMedium,
                            color = DrawUiPalette.PrimaryText,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Import an offline screenshot (PNG, JPG, WebP) to save an immutable SHA-256 snapshot and create Build Revision 1 in Room 3.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = DrawUiPalette.SecondaryText
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(
                        items = state.builds,
                        key = { it.buildId }
                    ) { build ->
                        BuildVaultRow(
                            build = build,
                            onClick = { onOpenBuildEditor(build.buildId) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BuildVaultRow(
    build: BuildDocument,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 84.dp),
        shape = RoundedCornerShape(18.dp),
        color = DrawUiPalette.Elevated,
        border = BorderStroke(1.dp, DrawUiPalette.Build.copy(alpha = 0.28f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = build.name,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                    color = DrawUiPalette.PrimaryText,
                    fontWeight = FontWeight.SemiBold
                )
                DrawUiStatusPill(
                    label = "OPEN",
                    accent = DrawUiPalette.Build
                )
            }
            Text(
                text = "ID: ${build.buildId}",
                style = MaterialTheme.typography.labelSmall,
                color = DrawUiPalette.SecondaryText
            )
        }
    }
}
