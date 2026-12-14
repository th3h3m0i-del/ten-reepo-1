package com.bosz.drawui.feature.vault

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.bosz.drawui.core.common.AppClock
import com.bosz.drawui.core.common.AppResult
import com.bosz.drawui.core.domain.CreateBuildSnapshotUseCase
import com.bosz.drawui.core.domain.EnsureActiveWorkspaceUseCase
import com.bosz.drawui.core.domain.ObserveActiveWorkspaceBuildsUseCase
import com.bosz.drawui.core.domain.ObserveWorkspaceOverviewUseCase
import com.bosz.drawui.core.model.BuildDocument
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class BuildVaultUiState(
    val workspaceId: String? = null,
    val workspaceName: String = "Default Workspace",
    val selectedTargetPackage: String? = null,
    val builds: List<BuildDocument> = emptyList(),
    val isImporting: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null
)

private data class VaultTransientState(
    val isImporting: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null
)

class BuildVaultViewModel(
    observeWorkspaceOverview: ObserveWorkspaceOverviewUseCase,
    observeActiveWorkspaceBuilds: ObserveActiveWorkspaceBuildsUseCase,
    private val ensureActiveWorkspace: EnsureActiveWorkspaceUseCase,
    private val createBuildSnapshot: CreateBuildSnapshotUseCase,
    private val clock: AppClock
) : ViewModel() {

    private val transientState = MutableStateFlow(VaultTransientState())

    val uiState: StateFlow<BuildVaultUiState> =
        combine(
            observeWorkspaceOverview(),
            observeActiveWorkspaceBuilds(),
            transientState
        ) { overview, builds, transient ->
            BuildVaultUiState(
                workspaceId = overview?.workspace?.workspaceId,
                workspaceName = overview?.workspace?.name ?: "Initializing workspace...",
                selectedTargetPackage = overview?.settings?.selectedTargetPackage
                    ?: overview?.workspace?.targetPackageName,
                builds = builds,
                isImporting = transient.isImporting,
                statusMessage = transient.statusMessage,
                errorMessage = transient.errorMessage
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = BuildVaultUiState()
        )

    fun setImporting(active: Boolean) {
        transientState.update {
            it.copy(
                isImporting = active,
                errorMessage = if (active) null else it.errorMessage,
                statusMessage = if (active) null else it.statusMessage
            )
        }
    }

    fun reportImportError(message: String) {
        transientState.update {
            it.copy(isImporting = false, errorMessage = message)
        }
    }

    fun importDecodedSnapshot(
        decoded: DecodedSnapshotImport,
        onBuildCreated: (String) -> Unit
    ) {
        viewModelScope.launch {
            transientState.update { it.copy(isImporting = true, errorMessage = null, statusMessage = null) }

            val workspaceId = uiState.value.workspaceId ?: when (val ws = ensureActiveWorkspace()) {
                is AppResult.Success -> ws.value.workspaceId
                is AppResult.Failure -> {
                    transientState.update {
                        it.copy(isImporting = false, errorMessage = ws.error.message)
                    }
                    return@launch
                }
            }

            val uniqueFileName = "snap_${clock.nowEpochMillis()}_${decoded.sanitizedFileName}"
            val result = createBuildSnapshot(
                workspaceId = workspaceId,
                name = decoded.suggestedBuildName,
                snapshotFileName = uniqueFileName,
                snapshotMimeType = decoded.mimeType,
                snapshotBytes = decoded.bytes,
                geometry = decoded.geometry,
                packageName = uiState.value.selectedTargetPackage
            )

            when (result) {
                is AppResult.Success -> {
                    val created = result.value
                    transientState.update {
                        it.copy(
                            isImporting = false,
                            statusMessage = "Imported ${created.build.name} (${decoded.geometry.widthPx}x${decoded.geometry.heightPx})"
                        )
                    }
                    onBuildCreated(created.build.buildId)
                }
                is AppResult.Failure -> {
                    transientState.update {
                        it.copy(
                            isImporting = false,
                            errorMessage = result.error.message
                        )
                    }
                }
            }
        }
    }

    companion object {
        fun factory(
            observeWorkspaceOverview: ObserveWorkspaceOverviewUseCase,
            observeActiveWorkspaceBuilds: ObserveActiveWorkspaceBuildsUseCase,
            ensureActiveWorkspace: EnsureActiveWorkspaceUseCase,
            createBuildSnapshot: CreateBuildSnapshotUseCase,
            clock: AppClock
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(BuildVaultViewModel::class.java)) {
                    return BuildVaultViewModel(
                        observeWorkspaceOverview = observeWorkspaceOverview,
                        observeActiveWorkspaceBuilds = observeActiveWorkspaceBuilds,
                        ensureActiveWorkspace = ensureActiveWorkspace,
                        createBuildSnapshot = createBuildSnapshot,
                        clock = clock
                    ) as T
                }
                throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
            }
        }
    }
}
