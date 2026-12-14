package com.bosz.drawui.core.domain

import com.bosz.drawui.core.common.AppClock
import com.bosz.drawui.core.common.AppError
import com.bosz.drawui.core.common.AppResult
import com.bosz.drawui.core.common.IdGenerator
import com.bosz.drawui.core.model.BuildDetail
import com.bosz.drawui.core.model.BuildDocument
import com.bosz.drawui.core.model.BuildGeometryUtils
import com.bosz.drawui.core.model.BuildRevision
import com.bosz.drawui.core.model.NodeTransition
import com.bosz.drawui.core.model.SavedBuildRevisionResult
import com.bosz.drawui.core.model.UiNode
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
    suspend operator fun invoke(
        buildId: String,
        revisionId: String? = null
    ): AppResult<BuildDetail> {
        val cleanId = buildId.trim()
        if (cleanId.isEmpty()) {
            return AppResult.Failure(AppError.Validation("buildId must not be blank"))
        }

        val build = buildRepository.getBuild(cleanId)
            ?: return AppResult.Failure(AppError.NotFound("Build not found: $cleanId"))

        val listedRevisions = buildRepository.listRevisions(cleanId)
            .sortedByDescending { it.revisionNumber }
        val latestRevision = listedRevisions.firstOrNull() ?: buildRepository.getLatestRevision(cleanId)
        val allRevisions = if (listedRevisions.isNotEmpty()) listedRevisions else listOfNotNull(latestRevision)

        val cleanRevisionId = revisionId?.trim()?.takeIf { it.isNotEmpty() }
        val activeRevision = if (cleanRevisionId == null) {
            latestRevision
        } else {
            val found = allRevisions.firstOrNull { it.revisionId == cleanRevisionId }
                ?: buildRepository.getRevision(cleanRevisionId)
            if (found == null || found.buildId != cleanId) {
                return AppResult.Failure(
                    AppError.NotFound("Revision $cleanRevisionId not found for build $cleanId")
                )
            }
            found
        }

        val snapshotId = activeRevision?.snapshotId ?: build.latestSnapshotId
        val snapshot = snapshotId?.let { assetRepository.getSnapshot(it) }
        val asset = snapshot?.let { assetRepository.getAsset(it.assetId) }
        val nodes = activeRevision?.let { buildRepository.getNodesForRevision(it.revisionId) } ?: emptyList()
        val transitions = activeRevision?.let { buildRepository.getTransitionsForRevision(it.revisionId) } ?: emptyList()

        return AppResult.Success(
            BuildDetail(
                build = build,
                latestRevision = latestRevision,
                snapshot = snapshot,
                asset = asset,
                nodes = nodes,
                transitions = transitions,
                activeRevision = activeRevision,
                revisions = allRevisions
            )
        )
    }
}

class LoadSnapshotImageUseCase(
    private val assetRepository: AssetRepository
) {
    suspend operator fun invoke(assetId: String): AppResult<ByteArray> {
        val cleanId = assetId.trim()
        if (cleanId.isEmpty()) {
            return AppResult.Failure(AppError.Validation("assetId must not be blank"))
        }
        return assetRepository.readAssetBytes(cleanId)
    }
}

class SaveBuildRevisionUseCase(
    private val buildRepository: BuildRepository,
    private val assetRepository: AssetRepository,
    private val idGenerator: IdGenerator,
    private val clock: AppClock
) {
    suspend operator fun invoke(
        buildId: String,
        nodes: List<UiNode>,
        transitions: List<NodeTransition>,
        snapshotIdOverride: String? = null,
        analysisSummaryJson: String? = null,
        annotationsJson: String? = null
    ): AppResult<SavedBuildRevisionResult> {
        val cleanBuildId = buildId.trim()
        if (cleanBuildId.isEmpty()) {
            return AppResult.Failure(AppError.Validation("buildId must not be blank"))
        }

        val build = buildRepository.getBuild(cleanBuildId)
            ?: return AppResult.Failure(AppError.NotFound("Build not found: $cleanBuildId"))

        val latestRevision = buildRepository.getLatestRevision(cleanBuildId)
        val targetSnapshotId = snapshotIdOverride?.trim()?.takeIf { it.isNotEmpty() }
            ?: latestRevision?.snapshotId
            ?: build.latestSnapshotId
            ?: return AppResult.Failure(AppError.Validation("Build has no snapshot attached"))

        val snapshot = assetRepository.getSnapshot(targetSnapshotId)
            ?: return AppResult.Failure(AppError.NotFound("Snapshot not found: $targetSnapshotId"))

        if (!snapshot.geometry.isValid) {
            return AppResult.Failure(AppError.Validation("Snapshot geometry is invalid"))
        }

        // Validate draft nodes and build deterministic remap table for D-09 immutability
        val seenDraftNodeIds = LinkedHashSet<String>(nodes.size)
        for (node in nodes) {
            val cleanDraftId = node.nodeId.trim()
            if (cleanDraftId.isEmpty()) {
                return AppResult.Failure(AppError.Validation("Every UI node must have a non-blank draft ID"))
            }
            if (!seenDraftNodeIds.add(cleanDraftId)) {
                return AppResult.Failure(AppError.Validation("Duplicate UI node ID in draft: $cleanDraftId"))
            }
            if (node.label.isBlank()) {
                return AppResult.Failure(AppError.Validation("UI node label must not be blank"))
            }
            if (!BuildGeometryUtils.isBoundsInsideGeometry(node.bounds, snapshot.geometry)) {
                return AppResult.Failure(
                    AppError.Validation(
                        "UI node '${node.label}' bounds ${node.bounds} exceed screen geometry " +
                            "${snapshot.geometry.widthPx}x${snapshot.geometry.heightPx}"
                    )
                )
            }
        }

        for (tr in transitions) {
            val sourceKey = tr.sourceNodeId.trim()
            if (sourceKey !in seenDraftNodeIds) {
                return AppResult.Failure(
                    AppError.Validation("NodeTransition references unknown sourceNodeId: $sourceKey")
                )
            }
            val normalizedAction = tr.actionType.trim().uppercase()
            if (normalizedAction !in ALLOWED_ACTION_TYPES) {
                return AppResult.Failure(
                    AppError.Validation("Unsupported transition actionType: ${tr.actionType}")
                )
            }
            if (tr.actionSpecJson.isBlank()) {
                return AppResult.Failure(
                    AppError.Validation("NodeTransition actionSpecJson must not be blank")
                )
            }
        }

        val now = clock.nowEpochMillis()
        val nextRevisionNumber = (latestRevision?.revisionNumber ?: 0) + 1
        val newRevisionId = idGenerator.newId("rev")

        // D-09: Mint fresh immutable IDs for every node & transition so prior revisions are never overwritten
        val nodeIdMap = LinkedHashMap<String, String>(nodes.size)
        val remappedNodes = nodes.map { node ->
            val freshNodeId = idGenerator.newId("node")
            nodeIdMap[node.nodeId.trim()] = freshNodeId
            node.copy(
                nodeId = freshNodeId,
                screenRevisionId = newRevisionId,
                label = node.label.trim()
            )
        }

        val remappedTransitions = transitions.map { tr ->
            val mappedSourceId = nodeIdMap.getValue(tr.sourceNodeId.trim())
            tr.copy(
                transitionId = idGenerator.newId("tr"),
                buildRevisionId = newRevisionId,
                sourceNodeId = mappedSourceId,
                actionType = tr.actionType.trim().uppercase(),
                actionSpecJson = tr.actionSpecJson.trim(),
                targetHint = tr.targetHint?.trim()?.takeIf { it.isNotEmpty() },
                createdAtEpochMillis = now
            )
        }

        val newRevision = BuildRevision(
            revisionId = newRevisionId,
            buildId = build.buildId,
            workspaceId = build.workspaceId,
            revisionNumber = nextRevisionNumber,
            snapshotId = snapshot.snapshotId,
            analysisSummaryJson = analysisSummaryJson ?: latestRevision?.analysisSummaryJson,
            annotationsJson = annotationsJson ?: latestRevision?.annotationsJson,
            createdAtEpochMillis = now
        )

        return when (
            val persisted = buildRepository.saveBuildRevision(
                revision = newRevision,
                nodes = remappedNodes,
                transitions = remappedTransitions
            )
        ) {
            is AppResult.Failure -> persisted
            is AppResult.Success -> AppResult.Success(
                SavedBuildRevisionResult(
                    revision = persisted.value,
                    nodes = remappedNodes,
                    transitions = remappedTransitions
                )
            )
        }
    }

    companion object {
        val ALLOWED_ACTION_TYPES: Set<String> = setOf(
            "CLICK",
            "LONG_CLICK",
            "INPUT_TEXT",
            "SWIPE",
            "BACK",
            "WAIT"
        )
    }
}
