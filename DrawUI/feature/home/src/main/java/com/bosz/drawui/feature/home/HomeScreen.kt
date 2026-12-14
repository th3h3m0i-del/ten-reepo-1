package com.bosz.drawui.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bosz.drawui.core.designsystem.DrawUiPalette
import com.bosz.drawui.core.designsystem.DrawUiPrimaryButton
import com.bosz.drawui.core.designsystem.DrawUiStatusPill
import com.bosz.drawui.core.designsystem.DrawUiWorkspaceCard

@Composable
fun HomeScreen(
    viewModelFactory: ViewModelProvider.Factory,
    onOpenTargetAppPicker: () -> Unit,
    onOpenBuildVault: () -> Unit,
    onOpenFlow: () -> Unit,
    onOpenTemplate: () -> Unit,
    onOpenAndroidPermissions: () -> Unit
) {
    val homeViewModel: HomeViewModel = viewModel(factory = viewModelFactory)
    val state by homeViewModel.uiState.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DrawUiPalette.Canvas)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(
                horizontal = 22.dp,
                vertical = 24.dp
            ),
        verticalArrangement = Arrangement.spacedBy(17.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = "DRAWUI",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp,
                    color = DrawUiPalette.PrimaryText
                )

                Text(
                    text = state.eyebrow,
                    style = MaterialTheme.typography.labelSmall,
                    color = DrawUiPalette.SecondaryText
                )
            }

            DrawUiStatusPill(
                label = if (state.isStorageReady) "STORAGE READY" else "LOCAL-FIRST",
                accent = DrawUiPalette.Build
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = state.title,
            style = MaterialTheme.typography.displaySmall,
            color = DrawUiPalette.PrimaryText,
            fontWeight = FontWeight.Bold
        )

        Text(
            text = state.description,
            style = MaterialTheme.typography.bodyLarge,
            color = DrawUiPalette.SecondaryText
        )

        Text(
            text = "WORKSPACE: ${state.activeWorkspaceName}",
            style = MaterialTheme.typography.labelMedium,
            color = DrawUiPalette.SecondaryText
        )

        Spacer(modifier = Modifier.height(5.dp))

        Text(
            text = "TARGET APPLICATION",
            style = MaterialTheme.typography.labelLarge,
            color = DrawUiPalette.SecondaryText,
            fontWeight = FontWeight.SemiBold
        )

        if (!state.selectedTargetPackage.isNullOrBlank()) {
            Text(
                text = state.selectedTargetPackage ?: "",
                style = MaterialTheme.typography.bodyMedium,
                color = DrawUiPalette.PrimaryText
            )
        }

        DrawUiPrimaryButton(
            label = "SELECT TARGET APP",
            onClick = onOpenTargetAppPicker
        )

        Spacer(modifier = Modifier.height(5.dp))

        Text(
            text = "WORKSPACES",
            style = MaterialTheme.typography.labelLarge,
            color = DrawUiPalette.SecondaryText,
            fontWeight = FontWeight.SemiBold
        )

        state.workspaces.forEach { workspace ->
            val accent = when (workspace.kind) {
                HomeWorkspaceKind.BUILD -> DrawUiPalette.Build
                HomeWorkspaceKind.FLOW -> DrawUiPalette.Flow
                HomeWorkspaceKind.TEMPLATE -> DrawUiPalette.Template
            }

            val navigate = when (workspace.kind) {
                HomeWorkspaceKind.BUILD -> onOpenBuildVault
                HomeWorkspaceKind.FLOW -> onOpenFlow
                HomeWorkspaceKind.TEMPLATE -> onOpenTemplate
            }

            DrawUiWorkspaceCard(
                title = workspace.title,
                description = workspace.description,
                badge = workspace.badge,
                accent = accent,
                onClick = navigate
            )
        }

        Spacer(modifier = Modifier.height(3.dp))

        TextButton(
            onClick = onOpenAndroidPermissions,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
        ) {
            Text(
                text = "ANDROID PERMISSIONS  →",
                color = DrawUiPalette.SecondaryText,
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}
