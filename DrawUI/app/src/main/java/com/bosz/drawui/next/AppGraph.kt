package com.bosz.drawui.next

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.ui.NavDisplay
import com.bosz.drawui.core.common.AppResult
import com.bosz.drawui.core.data.DrawUiStorageContainer
import com.bosz.drawui.core.designsystem.DrawUiPalette
import com.bosz.drawui.core.designsystem.DrawUiStatusPill
import com.bosz.drawui.core.model.BuildDetail
import com.bosz.drawui.core.navigation.DrawUiDestination
import com.bosz.drawui.feature.home.HomeScreen
import com.bosz.drawui.feature.home.HomeViewModel
import com.bosz.drawui.feature.vault.BuildVaultScreen
import com.bosz.drawui.feature.vault.BuildVaultViewModel
import com.bosz.drawui.feature.vault.TargetAppPickerScreen
import com.bosz.drawui.feature.vault.TargetAppPickerViewModel
import com.bosz.drawui.feature.vault.queryLaunchableApps

private val destinationBackStackSaver =
    listSaver<SnapshotStateList<DrawUiDestination>, String>(
        save = { stack ->
            stack.map { it.storageKey }
        },
        restore = { savedKeys ->
            mutableStateListOf<DrawUiDestination>().apply {
                addAll(
                    savedKeys.map(DrawUiDestination::fromStorageKey)
                )
                if (isEmpty()) {
                    add(DrawUiDestination.Home)
                }
            }
        }
    )

@Composable
fun DrawUiApp(
    storageContainer: DrawUiStorageContainer
) {
    val appContext = LocalContext.current.applicationContext

    val homeViewModelFactory = remember(storageContainer) {
        HomeViewModel.factory(
            observeWorkspaceOverview = storageContainer.observeWorkspaceOverviewUseCase
        )
    }

    val targetAppPickerFactory = remember(storageContainer, appContext) {
        TargetAppPickerViewModel.factory(
            observeWorkspaceOverview = storageContainer.observeWorkspaceOverviewUseCase,
            setSelectedTargetPackage = storageContainer.setSelectedTargetPackageUseCase,
            loadInstalledApps = { queryLaunchableApps(appContext) }
        )
    }

    val buildVaultFactory = remember(storageContainer) {
        BuildVaultViewModel.factory(
            observeWorkspaceOverview = storageContainer.observeWorkspaceOverviewUseCase,
            observeActiveWorkspaceBuilds = storageContainer.observeActiveWorkspaceBuildsUseCase,
            ensureActiveWorkspace = storageContainer.ensureActiveWorkspaceUseCase,
            createBuildSnapshot = storageContainer.createBuildSnapshotUseCase,
            clock = storageContainer.clock
        )
    }

    val backStack = rememberSaveable(
        saver = destinationBackStackSaver
    ) {
        mutableStateListOf(DrawUiDestination.Home)
    }

    fun navigateTo(destination: DrawUiDestination) {
        if (backStack.lastOrNull() != destination) {
            backStack.add(destination)
        }
    }

    fun goBack() {
        if (backStack.size > 1) {
            backStack.removeAt(backStack.lastIndex)
        }
    }

    NavDisplay(
        backStack = backStack,
        onBack = { goBack() },
        entryProvider = { key ->
            when (key) {
                DrawUiDestination.Home -> NavEntry(key) {
                    HomeScreen(
                        viewModelFactory = homeViewModelFactory,
                        onOpenTargetAppPicker = {
                            navigateTo(DrawUiDestination.TargetAppPicker)
                        },
                        onOpenBuildVault = {
                            navigateTo(DrawUiDestination.BuildVault)
                        },
                        onOpenFlow = {
                            navigateTo(DrawUiDestination.Flow)
                        },
                        onOpenTemplate = {
                            navigateTo(DrawUiDestination.Template)
                        },
                        onOpenAndroidPermissions = {
                            navigateTo(DrawUiDestination.AndroidPermissions)
                        }
                    )
                }

                DrawUiDestination.TargetAppPicker -> NavEntry(key) {
                    TargetAppPickerScreen(
                        viewModelFactory = targetAppPickerFactory,
                        onBack = ::goBack,
                        onSaved = ::goBack
                    )
                }

                DrawUiDestination.BuildVault -> NavEntry(key) {
                    BuildVaultScreen(
                        viewModelFactory = buildVaultFactory,
                        onBack = ::goBack,
                        onOpenBuildEditor = { buildId ->
                            navigateTo(DrawUiDestination.BuildEditor(buildId))
                        }
                    )
                }

                is DrawUiDestination.BuildEditor -> NavEntry(key) {
                    BuildEditorHandoffDestination(
                        buildId = key.buildId,
                        storageContainer = storageContainer,
                        onBack = ::goBack
                    )
                }

                DrawUiDestination.Flow -> NavEntry(key) {
                    PlaceholderDestination(
                        title = "Flow",
                        description =
                            "This destination is wired. Graph editing and transition selection belong to Stage 4.",
                        accent = DrawUiPalette.Flow,
                        onBack = ::goBack
                    )
                }

                DrawUiDestination.Template -> NavEntry(key) {
                    PlaceholderDestination(
                        title = "Template",
                        description =
                            "This destination is wired. Template editing and execution belong to Stage 6.",
                        accent = DrawUiPalette.Template,
                        onBack = ::goBack
                    )
                }

                DrawUiDestination.AndroidPermissions -> NavEntry(key) {
                    PlaceholderDestination(
                        title = "Android Permissions",
                        description =
                            "This destination is wired. Runtime Android permissions and Live services belong to Stage 5.",
                        accent = DrawUiPalette.Flow,
                        onBack = ::goBack
                    )
                }
            }
        }
    )
}

@Composable
private fun BuildEditorHandoffDestination(
    buildId: String,
    storageContainer: DrawUiStorageContainer,
    onBack: () -> Unit
) {
    var detail by remember(buildId) { mutableStateOf<BuildDetail?>(null) }
    var errorMessage by remember(buildId) { mutableStateOf<String?>(null) }

    LaunchedEffect(buildId) {
        when (val result = storageContainer.getBuildDetailUseCase(buildId)) {
            is AppResult.Success -> {
                detail = result.value
                errorMessage = null
            }
            is AppResult.Failure -> {
                detail = null
                errorMessage = result.error.message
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
                .safeDrawingPadding()
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            TextButton(onClick = onBack) {
                Text(
                    text = "← BACK",
                    color = DrawUiPalette.SecondaryText
                )
            }

            DrawUiStatusPill(
                label = "BUILD LOADED · STAGE 2B CANVAS NEXT",
                accent = DrawUiPalette.Build
            )

            val loaded = detail
            if (loaded != null) {
                Text(
                    text = loaded.build.name,
                    style = MaterialTheme.typography.headlineMedium
                )
                Text(
                    text = "Build ID: ${loaded.build.buildId}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = DrawUiPalette.SecondaryText
                )
                Text(
                    text = "Revision: #${loaded.latestRevision?.revisionNumber ?: 0} · Nodes: ${loaded.nodes.size} · Transitions: ${loaded.transitions.size}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = DrawUiPalette.PrimaryText
                )
                loaded.snapshot?.let { snap ->
                    Text(
                        text = "Snapshot: ${snap.geometry.widthPx}x${snap.geometry.heightPx} (${snap.geometry.orientation}, ${snap.geometry.densityDpi}dpi)",
                        style = MaterialTheme.typography.bodySmall,
                        color = DrawUiPalette.SecondaryText
                    )
                }
                loaded.asset?.let { asset ->
                    Text(
                        text = "SHA-256: ${asset.sha256.take(16)}… · ${asset.sizeBytes} bytes",
                        style = MaterialTheme.typography.bodySmall,
                        color = DrawUiPalette.SecondaryText
                    )
                }
            } else if (errorMessage != null) {
                Text(
                    text = errorMessage ?: "Error loading build",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.error
                )
            } else {
                Text(
                    text = "Loading build $buildId...",
                    style = MaterialTheme.typography.bodyLarge,
                    color = DrawUiPalette.SecondaryText
                )
            }
        }
    }
}

@Composable
private fun PlaceholderDestination(
    title: String,
    description: String,
    accent: androidx.compose.ui.graphics.Color,
    onBack: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = DrawUiPalette.Canvas,
        contentColor = DrawUiPalette.PrimaryText
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            TextButton(
                onClick = onBack
            ) {
                Text(
                    text = "← BACK",
                    color = DrawUiPalette.SecondaryText
                )
            }

            DrawUiStatusPill(
                label = "ROUTE ONLY",
                accent = accent
            )

            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium
            )

            Text(
                text = description,
                style = MaterialTheme.typography.bodyLarge,
                color = DrawUiPalette.SecondaryText
            )
        }
    }
}
