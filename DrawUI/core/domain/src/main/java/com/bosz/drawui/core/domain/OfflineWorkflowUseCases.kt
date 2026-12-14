package com.bosz.drawui.core.domain

import com.bosz.drawui.core.common.AppClock
import com.bosz.drawui.core.common.AppError
import com.bosz.drawui.core.common.AppResult
import com.bosz.drawui.core.model.BuildDetail
import com.bosz.drawui.core.model.BuildDocument
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf

class SetSelectedTargetPackageUseCase(
    private val settingsRepository: SettingsRepository,
    private val workspaceRepository: WorkspaceRepository,
    private val clock: AppClock
) {
    suspend operator fun invoke(rawPackageName: String?): AppResult<String?> {
        val normalized = rawPackageName?.trim()?.takeIf { it.isNotEmpty() }
        if (normalized != null && !PACKAGE_NAME_REGEX.matches(normalized)) {
            return AppResult.Failure(
                AppError.Validation("Invalid Android package name: $normalized")
            )
        }

        when (val savedSetting = settingsRepository.setSelectedTargetPackage(normalized)) {
            is AppResult.Failure -> return savedSetting
            is AppResult.Success -> Unit
        }

        val activeWorkspaceId = settingsRepository.getSettings().activeWorkspaceId
        if (!activeWorkspaceId.isNullOrBlank()) {
            val activeWorkspace = workspaceRepository.getWorkspace(activeWorkspaceId)
            if (activeWorkspace != null && activeWorkspace.targetPackageName != normalized) {
                when (
                    val updatedWs = workspaceRepository.upsertWorkspace(
                        activeWorkspace.copy(
                            targetPackageName = normalized,
                            updatedAtEpochMillis = clock.nowEpochMillis()
                        )
                    )
                ) {
                    is AppResult.Failure -> return updatedWs
                    is AppResult.Success -> Unit
                }
            }
        }

        return AppResult.Success(normalized)
    }

    companion object {
        private val PACKAGE_NAME_REGEX =
            Regex("^[a-zA-Z][a-zA-Z0-9_]*(\\.[a-zA-Z][a-zA-Z0-9_]*)+$")
    }
}

class ObserveActiveWorkspaceBuildsUseCase(
    private val settingsRepository: SettingsRepository,
    private val buildRepository: BuildRepository
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    operator fun invoke(): Flow<List<BuildDocument>> =
        settingsRepository.observeSettings().flatMapLatest { settings ->
            val workspaceId = settings.activeWorkspaceId
            if (workspaceId.isNullOrBlank()) {
                flowOf(emptyList())
            } else {
                buildRepository.observeBuilds(workspaceId)
            }
        }
}

class GetBuildDetailUseCase(
    private val buildRepository: BuildRepository,
    private val assetRepository: AssetRepository
) {
    suspend operator fun invoke(buildId: String): AppResult<BuildDetail> {
        val cleanId = buildId.trim()
        if (cleanId.isEmpty()) {
            return AppResult.Failure(AppError.Validation("buildId must not be blank"))
        }

        val build = buildRepository.getBuild(cleanId)
            ?: return AppResult.Failure(AppError.NotFound("Build not found: $cleanId"))

        val latestRevision = buildRepository.getLatestRevision(cleanId)
        val snapshotId = latestRevision?.snapshotId ?: build.latestSnapshotId
        val snapshot = snapshotId?.let { assetRepository.getSnapshot(it) }
        val asset = snapshot?.let { assetRepository.getAsset(it.assetId) }
        val nodes = latestRevision?.let { buildRepository.getNodesForRevision(it.revisionId) } ?: emptyList()
        val transitions = latestRevision?.let { buildRepository.getTransitionsForRevision(it.revisionId) } ?: emptyList()

        return AppResult.Success(
            BuildDetail(
                build = build,
                latestRevision = latestRevision,
                snapshot = snapshot,
                asset = asset,
                nodes = nodes,
                transitions = transitions
            )
        )
    }
}
