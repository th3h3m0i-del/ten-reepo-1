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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.ui.NavDisplay
import com.bosz.drawui.core.data.DrawUiStorageContainer
import com.bosz.drawui.core.designsystem.DrawUiPalette
import com.bosz.drawui.core.designsystem.DrawUiStatusPill
import com.bosz.drawui.core.navigation.DrawUiDestination
import com.bosz.drawui.feature.home.HomeScreen
import com.bosz.drawui.feature.home.HomeViewModel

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
    val homeViewModelFactory = remember(storageContainer) {
        HomeViewModel.factory(
            observeWorkspaceOverview = storageContainer.observeWorkspaceOverviewUseCase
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
                    PlaceholderDestination(
                        title = "Target App Picker",
                        description =
                            "Navigation is connected. App discovery and target selection are outside Stage 1.",
                        accent = DrawUiPalette.Build,
                        onBack = ::goBack
                    )
                }

                DrawUiDestination.BuildVault -> NavEntry(key) {
                    PlaceholderDestination(
                        title = "Build Vault",
                        description =
                            "This destination is wired. Build documents and editing workflows are not implemented in Stage 1.",
                        accent = DrawUiPalette.Build,
                        onBack = ::goBack
                    )
                }

                DrawUiDestination.Flow -> NavEntry(key) {
                    PlaceholderDestination(
                        title = "Flow",
                        description =
                            "This destination is wired. Graph editing and transition selection are not implemented in Stage 1.",
                        accent = DrawUiPalette.Flow,
                        onBack = ::goBack
                    )
                }

                DrawUiDestination.Template -> NavEntry(key) {
                    PlaceholderDestination(
                        title = "Template",
                        description =
                            "This destination is wired. Template editing and execution are not implemented in Stage 1.",
                        accent = DrawUiPalette.Template,
                        onBack = ::goBack
                    )
                }

                DrawUiDestination.AndroidPermissions -> NavEntry(key) {
                    PlaceholderDestination(
                        title = "Android Permissions",
                        description =
                            "This destination is wired. No Android permission prompt or service is started in Stage 1.",
                        accent = DrawUiPalette.Flow,
                        onBack = ::goBack
                    )
                }
            }
        }
    )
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
