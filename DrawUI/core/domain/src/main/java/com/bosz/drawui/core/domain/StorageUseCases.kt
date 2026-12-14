package com.bosz.drawui.core.domain

import com.bosz.drawui.core.common.AppClock
import com.bosz.drawui.core.common.AppError
import com.bosz.drawui.core.common.AppResult
import com.bosz.drawui.core.common.IdGenerator
import com.bosz.drawui.core.model.ScreenGeometry
import com.bosz.drawui.core.model.StorageIntegrityReport
import com.bosz.drawui.core.model.UiNode
import com.bosz.drawui.core.model.Workspace
import com.bosz.drawui.core.model.WorkspaceOverview
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf

class EnsureActiveWorkspaceUseCase(
    private val workspaceRepository: WorkspaceRepository,
    private val settingsRepository: SettingsRepository,
    private val idGenerator: IdGenerator,
    private val clock: AppClock
) {
    suspend operator fun invoke(defaultName: String = DEFAULT_WORKSPACE_NAME): AppResult<Workspace> {
        val currentSettings = settingsRepository.getSettings()
        val activeId = currentSettings.activeWorkspaceId
        if (!activeId.isNullOrBlank()) {
            val existing = workspaceRepository.getWorkspace(activeId)
            if (existing != null) {
                return AppResult.Success(existing)
            }
        }

        val existingList = workspaceRepository.listWorkspaces()
        if (existingList.isNotEmpty()) {
            val fallback = existingList.first()
            val saved = settingsRepository.setActiveWorkspaceId(fallback.workspaceId)
            return when (saved) {
                is AppResult.Success -> AppResult.Success(fallback)
                is AppResult.Failure -> saved
            }
        }

        val now = clock.nowEpochMillis()
        val created = Workspace(
            workspaceId = idGenerator.newId("ws"),
            name = defaultName.trim().ifBlank { DEFAULT_WORKSPACE_NAME },
            targetPackageName = currentSettings.selectedTargetPackage,
            createdAtEpochMillis = now,
            updatedAtEpochMillis = now
        )
        return when (val persisted = workspaceRepository.upsertWorkspace(created)) {
            is AppResult.Failure -> persisted
            is AppResult.Success -> {
                when (val linked = settingsRepository.setActiveWorkspaceId(persisted.value.workspaceId)) {
                    is AppResult.Success -> persisted
                    is AppResult.Failure -> linked
                }
            }
        }
    }

    companion object {
        const val DEFAULT_WORKSPACE_NAME: String = "Default Workspace"
    }
}

class RecoverInterruptedSessionsUseCase(
    private val sessionRepository: SessionRepository,
    private val clock: AppClock
) {
    suspend operator fun invoke(): AppResult<Int> =
        sessionRepository.markRunningSessionsInterrupted(clock.nowEpochMillis())
}

class ObserveWorkspaceOverviewUseCase(
    private val workspaceRepository: WorkspaceRepository,
    private val settingsRepository: SettingsRepository
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    operator fun invoke(): Flow<WorkspaceOverview?> =
        settingsRepository.observeSettings().flatMapLatest { settings ->
            val workspaceId = settings.activeWorkspaceId
            if (workspaceId.isNullOrBlank()) {
                flowOf(null)
            } else {
                combine(
                    workspaceRepository.observeWorkspace(workspaceId),
                    workspaceRepository.observeWorkspaceCounts(workspaceId)
                ) { workspace, counts ->
                    workspace?.let {
                        WorkspaceOverview(
                            workspace = it,
                            counts = counts,
                            settings = settings
                        )
                    }
                }
            }
        }
}

class CreateBuildSnapshotUseCase(
    private val buildRepository: BuildRepository
) {
    suspend operator fun invoke(
        workspaceId: String,
        name: String,
        snapshotFileName: String,
        snapshotMimeType: String,
        snapshotBytes: ByteArray,
        geometry: ScreenGeometry,
        packageName: String? = null,
        initialNodes: List<UiNode> = emptyList(),
        analysisSummaryJson: String? = null,
        annotationsJson: String? = null
    ): AppResult<CreatedBuildResult> {
        if (workspaceId.isBlank()) {
            return AppResult.Failure(AppError.Validation("workspaceId must not be blank"))
        }
        if (name.isBlank()) {
            return AppResult.Failure(AppError.Validation("Build name must not be blank"))
        }
        if (snapshotBytes.isEmpty()) {
            return AppResult.Failure(AppError.Validation("Snapshot image bytes must not be empty"))
        }
        if (!geometry.isValid) {
            return AppResult.Failure(AppError.Validation("ScreenGeometry must have positive dimensions and density"))
        }
        if (initialNodes.any { !it.bounds.isValid }) {
            return AppResult.Failure(AppError.Validation("All UiNode bounds must satisfy right >= left and bottom >= top"))
        }
        return buildRepository.createBuildWithSnapshot(
            workspaceId = workspaceId,
            name = name.trim(),
            snapshotFileName = snapshotFileName.trim(),
            snapshotMimeType = snapshotMimeType.trim(),
            snapshotBytes = snapshotBytes,
            geometry = geometry,
            packageName = packageName,
            initialNodes = initialNodes,
            analysisSummaryJson = analysisSummaryJson,
            annotationsJson = annotationsJson
        )
    }
}

class AuditWorkspaceStorageUseCase(
    private val assetRepository: AssetRepository
) {
    suspend operator fun invoke(workspaceId: String): AppResult<StorageIntegrityReport> {
        if (workspaceId.isBlank()) {
            return AppResult.Failure(AppError.Validation("workspaceId must not be blank"))
        }
        return assetRepository.auditIntegrity(workspaceId)
    }
}
