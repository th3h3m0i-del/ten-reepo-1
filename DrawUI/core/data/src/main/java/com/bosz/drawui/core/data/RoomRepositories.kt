package com.bosz.drawui.core.data

import com.bosz.drawui.core.common.AppClock
import com.bosz.drawui.core.common.AppError
import com.bosz.drawui.core.common.AppResult
import com.bosz.drawui.core.common.IdGenerator
import com.bosz.drawui.core.database.DrawUiDatabase
import com.bosz.drawui.core.datastore.DrawUiPreferencesStore
import com.bosz.drawui.core.domain.AssetRepository
import com.bosz.drawui.core.domain.BuildRepository
import com.bosz.drawui.core.domain.CreatedBuildResult
import com.bosz.drawui.core.domain.FlowRepository
import com.bosz.drawui.core.domain.SessionRepository
import com.bosz.drawui.core.domain.SettingsRepository
import com.bosz.drawui.core.domain.TemplateRepository
import com.bosz.drawui.core.domain.WorkspaceRepository
import com.bosz.drawui.core.filesystem.IntegrityStatus
import com.bosz.drawui.core.filesystem.LocalAssetFileStore
import com.bosz.drawui.core.model.ActionRecord
import com.bosz.drawui.core.model.AppSettings
import com.bosz.drawui.core.model.AssetCategory
import com.bosz.drawui.core.model.AssetMetadata
import com.bosz.drawui.core.model.BuildDocument
import com.bosz.drawui.core.model.BuildRevision
import com.bosz.drawui.core.model.ExecutionSession
import com.bosz.drawui.core.model.FlowDocument
import com.bosz.drawui.core.model.FlowEdge
import com.bosz.drawui.core.model.FlowScreen
import com.bosz.drawui.core.model.NodeTransition
import com.bosz.drawui.core.model.ScreenGeometry
import com.bosz.drawui.core.model.ScreenSnapshot
import com.bosz.drawui.core.model.SessionStatus
import com.bosz.drawui.core.model.StorageIntegrityReport
import com.bosz.drawui.core.model.TemplateDocument
import com.bosz.drawui.core.model.TemplateStep
import com.bosz.drawui.core.model.UiNode
import com.bosz.drawui.core.model.Workspace
import com.bosz.drawui.core.model.WorkspaceCounts
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

class RoomWorkspaceRepository(
    private val database: DrawUiDatabase,
    private val fileStore: LocalAssetFileStore
) : WorkspaceRepository {
    private val dao = database.workspaceDao()

    override fun observeWorkspaces(): Flow<List<Workspace>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    override fun observeWorkspace(workspaceId: String): Flow<Workspace?> =
        dao.observeById(workspaceId).map { it?.toDomain() }

    override fun observeWorkspaceCounts(workspaceId: String): Flow<WorkspaceCounts> =
        combine(
            dao.observeBuildCount(workspaceId),
            dao.observeFlowCount(workspaceId),
            dao.observeTemplateCount(workspaceId)
        ) { builds, flows, templates ->
            WorkspaceCounts(
                buildCount = builds,
                flowCount = flows,
                templateCount = templates
            )
        }

    override suspend fun getWorkspace(workspaceId: String): Workspace? =
        dao.getById(workspaceId)?.toDomain()

    override suspend fun listWorkspaces(): List<Workspace> =
        dao.listAll().map { it.toDomain() }

    override suspend fun upsertWorkspace(workspace: Workspace): AppResult<Workspace> {
        return when (val layout = fileStore.ensureWorkspaceLayout(workspace.workspaceId)) {
            is AppResult.Failure -> layout
            is AppResult.Success -> {
                try {
                    dao.upsert(workspace.toEntity())
                    AppResult.Success(workspace)
                } catch (t: Throwable) {
                    AppResult.Failure(AppError.Database("Failed to upsert workspace: ${t.message}", cause = t))
                }
            }
        }
    }
}

class RoomAssetRepository(
    private val database: DrawUiDatabase,
    private val fileStore: LocalAssetFileStore,
    private val idGenerator: IdGenerator,
    private val clock: AppClock
) : AssetRepository {
    private val dao = database.assetDao()

    override suspend fun getAsset(assetId: String): AssetMetadata? =
        dao.getById(assetId)?.toDomain()

    override suspend fun getSnapshot(snapshotId: String): ScreenSnapshot? =
        dao.getSnapshotById(snapshotId)?.toDomain()

    override suspend fun listAssets(workspaceId: String): List<AssetMetadata> =
        dao.listByWorkspace(workspaceId).map { it.toDomain() }

    override suspend fun saveAssetBytes(
        workspaceId: String,
        category: AssetCategory,
        fileName: String,
        mimeType: String,
        bytes: ByteArray,
        immutable: Boolean
    ): AppResult<AssetMetadata> {
        // Phase 1: atomic write & checksum on File Store (Anchor 11.3)
        val receipt = when (
            val written = fileStore.writeAtomic(
                workspaceId = workspaceId,
                categoryDir = category.dirName,
                fileName = fileName,
                bytes = bytes,
                immutable = immutable
            )
        ) {
            is AppResult.Failure -> return written
            is AppResult.Success -> written.value
        }

        // Phase 2: commit metadata into Room3; do NOT delete immutable source asset if DB fails
        val metadata = AssetMetadata(
            assetId = idGenerator.newId("asset"),
            workspaceId = workspaceId,
            category = category,
            relativePath = receipt.relativePath,
            mimeType = mimeType,
            sizeBytes = receipt.sizeBytes,
            sha256 = receipt.sha256,
            immutable = immutable,
            createdAtEpochMillis = clock.nowEpochMillis()
        )
        return try {
            dao.upsert(metadata.toEntity())
            AppResult.Success(metadata)
        } catch (t: Throwable) {
            AppResult.Failure(
                AppError.Database(
                    message = "Asset written to ${receipt.relativePath} but DB metadata commit failed: ${t.message}",
                    cause = t
                )
            )
        }
    }

    override suspend fun readAssetBytes(assetId: String): AppResult<ByteArray> {
        val asset = dao.getById(assetId)?.toDomain()
            ?: return AppResult.Failure(AppError.NotFound("Asset metadata not found: $assetId"))
        return fileStore.readVerified(asset.relativePath, asset.sha256)
    }

    override suspend fun auditIntegrity(workspaceId: String): AppResult<StorageIntegrityReport> {
        val assets = try {
            dao.listByWorkspace(workspaceId).map { it.toDomain() }
        } catch (t: Throwable) {
            return AppResult.Failure(AppError.Database("Failed to list assets: ${t.message}", cause = t))
        }

        val missingIds = mutableListOf<String>()
        val mismatchIds = mutableListOf<String>()
        val trackedPaths = HashSet<String>(assets.size)

        for (asset in assets) {
            trackedPaths.add(asset.relativePath)
            when (fileStore.verifyIntegrity(asset.relativePath, asset.sha256)) {
                IntegrityStatus.OK -> Unit
                IntegrityStatus.MISSING -> missingIds.add(asset.assetId)
                IntegrityStatus.CHECKSUM_MISMATCH -> mismatchIds.add(asset.assetId)
            }
        }

        val diskFiles = when (val listed = fileStore.listRelativeFilesInWorkspace(workspaceId)) {
            is AppResult.Failure -> return listed
            is AppResult.Success -> listed.value
        }

        // Detect orphans without deleting them (Anchor 11.4)
        val orphans = diskFiles.filter { it !in trackedPaths }

        return AppResult.Success(
            StorageIntegrityReport(
                workspaceId = workspaceId,
                checkedAssets = assets.size,
                missingAssetIds = missingIds,
                checksumMismatchAssetIds = mismatchIds,
                orphanRelativePaths = orphans
            )
        )
    }
}

class RoomBuildRepository(
    private val database: DrawUiDatabase,
    private val fileStore: LocalAssetFileStore,
    private val idGenerator: IdGenerator,
    private val clock: AppClock
) : BuildRepository {
    private val buildDao = database.buildDao()
    private val assetDao = database.assetDao()

    override fun observeBuilds(workspaceId: String): Flow<List<BuildDocument>> =
        buildDao.observeByWorkspace(workspaceId).map { list -> list.map { it.toDomain() } }

    override suspend fun getBuild(buildId: String): BuildDocument? =
        buildDao.getById(buildId)?.toDomain()

    override suspend fun getLatestRevision(buildId: String): BuildRevision? =
        buildDao.getLatestRevision(buildId)?.toDomain()

    override suspend fun getRevision(revisionId: String): BuildRevision? =
        buildDao.getRevisionById(revisionId)?.toDomain()

    override suspend fun listRevisions(buildId: String): List<BuildRevision> =
        buildDao.listRevisions(buildId).map { it.toDomain() }

    override suspend fun getNodesForRevision(revisionId: String): List<UiNode> =
        buildDao.getNodesForRevision(revisionId).map { it.toDomain() }

    override suspend fun getTransitionsForRevision(revisionId: String): List<NodeTransition> =
        buildDao.getTransitionsForRevision(revisionId).map { it.toDomain() }

    override suspend fun createBuildWithSnapshot(
        workspaceId: String,
        name: String,
        snapshotFileName: String,
        snapshotMimeType: String,
        snapshotBytes: ByteArray,
        geometry: ScreenGeometry,
        packageName: String?,
        initialNodes: List<UiNode>,
        analysisSummaryJson: String?,
        annotationsJson: String?
    ): AppResult<CreatedBuildResult> {
        val receipt = when (
            val written = fileStore.writeAtomic(
                workspaceId = workspaceId,
                categoryDir = AssetCategory.SNAPSHOTS.dirName,
                fileName = snapshotFileName,
                bytes = snapshotBytes,
                immutable = true
            )
        ) {
            is AppResult.Failure -> return written
            is AppResult.Success -> written.value
        }

        val now = clock.nowEpochMillis()
        val asset = AssetMetadata(
            assetId = idGenerator.newId("asset"),
            workspaceId = workspaceId,
            category = AssetCategory.SNAPSHOTS,
            relativePath = receipt.relativePath,
            mimeType = snapshotMimeType,
            sizeBytes = receipt.sizeBytes,
            sha256 = receipt.sha256,
            immutable = true,
            createdAtEpochMillis = now
        )
        val snapshot = ScreenSnapshot(
            snapshotId = idGenerator.newId("snap"),
            workspaceId = workspaceId,
            assetId = asset.assetId,
            geometry = geometry,
            packageName = packageName,
            capturedAtEpochMillis = now
        )
        val buildId = idGenerator.newId("build")
        val revisionId = idGenerator.newId("rev")
        val build = BuildDocument(
            buildId = buildId,
            workspaceId = workspaceId,
            name = name,
            currentRevisionId = revisionId,
            latestSnapshotId = snapshot.snapshotId,
            createdAtEpochMillis = now,
            updatedAtEpochMillis = now
        )
        val revision = BuildRevision(
            revisionId = revisionId,
            buildId = buildId,
            workspaceId = workspaceId,
            revisionNumber = 1,
            snapshotId = snapshot.snapshotId,
            analysisSummaryJson = analysisSummaryJson,
            annotationsJson = annotationsJson,
            createdAtEpochMillis = now
        )
        val boundNodes = initialNodes.map { node ->
            node.copy(screenRevisionId = revisionId)
        }

        return try {
            database.inWriteTransaction {
                assetDao.upsert(asset.toEntity())
                assetDao.upsertSnapshot(snapshot.toEntity())
                buildDao.upsertBuild(build.toEntity())
                buildDao.upsertRevision(revision.toEntity())
                if (boundNodes.isNotEmpty()) {
                    buildDao.upsertNodes(boundNodes.map { it.toEntity() })
                }
            }
            AppResult.Success(
                CreatedBuildResult(
                    build = build,
                    revision = revision,
                    snapshot = snapshot,
                    asset = asset,
                    nodes = boundNodes
                )
            )
        } catch (t: Throwable) {
            AppResult.Failure(
                AppError.Database(
                    message = "Snapshot saved at ${receipt.relativePath} but Room3 transaction failed: ${t.message}",
                    cause = t
                )
            )
        }
    }

    override suspend fun saveBuildRevision(
        revision: BuildRevision,
        nodes: List<UiNode>,
        transitions: List<NodeTransition>
    ): AppResult<BuildRevision> {
        return try {
            database.inWriteTransaction {
                val existingBuild = buildDao.getById(revision.buildId)
                    ?: throw IllegalStateException("Build not found: ${revision.buildId}")
                if (buildDao.getRevisionById(revision.revisionId) != null) {
                    throw IllegalStateException("BuildRevision is immutable and already exists: ${revision.revisionId}")
                }
                buildDao.upsertRevision(revision.toEntity())
                if (nodes.isNotEmpty()) {
                    buildDao.upsertNodes(nodes.map { it.toEntity() })
                }
                if (transitions.isNotEmpty()) {
                    buildDao.upsertTransitions(transitions.map { it.toEntity() })
                }
                buildDao.upsertBuild(
                    existingBuild.copy(
                        currentRevisionId = revision.revisionId,
                        latestSnapshotId = revision.snapshotId,
                        updatedAtEpochMillis = revision.createdAtEpochMillis
                    )
                )
            }
            AppResult.Success(revision)
        } catch (t: Throwable) {
            AppResult.Failure(AppError.Database("Failed to save build revision: ${t.message}", cause = t))
        }
    }
}

class RoomFlowRepository(
    private val database: DrawUiDatabase
) : FlowRepository {
    private val dao = database.flowDao()

    override fun observeFlows(workspaceId: String): Flow<List<FlowDocument>> =
        dao.observeByWorkspace(workspaceId).map { list -> list.map { it.toDomain() } }

    override suspend fun getFlow(flowId: String): FlowDocument? =
        dao.getById(flowId)?.toDomain()

    override suspend fun getScreens(flowId: String): List<FlowScreen> =
        dao.getScreens(flowId).map { it.toDomain() }

    override suspend fun getEdges(flowId: String): List<FlowEdge> =
        dao.getEdges(flowId).map { it.toDomain() }

    override suspend fun saveFlowGraph(
        flow: FlowDocument,
        screens: List<FlowScreen>,
        edges: List<FlowEdge>
    ): AppResult<FlowDocument> {
        return try {
            database.inWriteTransaction {
                dao.upsertFlow(flow.toEntity())
                dao.deleteEdgesForFlow(flow.flowId)
                dao.deleteScreensForFlow(flow.flowId)
                if (screens.isNotEmpty()) {
                    dao.upsertScreens(screens.map { it.toEntity() })
                }
                if (edges.isNotEmpty()) {
                    dao.upsertEdges(edges.map { it.toEntity() })
                }
            }
            AppResult.Success(flow)
        } catch (t: Throwable) {
            AppResult.Failure(AppError.Database("Failed to save flow graph: ${t.message}", cause = t))
        }
    }
}

class RoomTemplateRepository(
    private val database: DrawUiDatabase
) : TemplateRepository {
    private val dao = database.templateDao()

    override fun observeTemplates(workspaceId: String): Flow<List<TemplateDocument>> =
        dao.observeByWorkspace(workspaceId).map { list -> list.map { it.toDomain() } }

    override suspend fun getTemplate(templateId: String): TemplateDocument? =
        dao.getById(templateId)?.toDomain()

    override suspend fun getSteps(templateId: String): List<TemplateStep> =
        dao.getSteps(templateId).map { it.toDomain() }

    override suspend fun saveTemplate(
        template: TemplateDocument,
        steps: List<TemplateStep>
    ): AppResult<TemplateDocument> {
        return try {
            database.inWriteTransaction {
                dao.upsertTemplate(template.toEntity())
                dao.deleteStepsForTemplate(template.templateId)
                if (steps.isNotEmpty()) {
                    dao.upsertSteps(steps.map { it.toEntity() })
                }
            }
            AppResult.Success(template)
        } catch (t: Throwable) {
            AppResult.Failure(AppError.Database("Failed to save template: ${t.message}", cause = t))
        }
    }
}

class RoomSessionRepository(
    private val database: DrawUiDatabase
) : SessionRepository {
    private val sessionDao = database.sessionDao()
    private val actionDao = database.actionRecordDao()

    override fun observeSessions(workspaceId: String): Flow<List<ExecutionSession>> =
        sessionDao.observeByWorkspace(workspaceId).map { list -> list.map { it.toDomain() } }

    override suspend fun getSession(sessionId: String): ExecutionSession? =
        sessionDao.getById(sessionId)?.toDomain()

    override suspend fun upsertSession(session: ExecutionSession): AppResult<ExecutionSession> =
        try {
            sessionDao.upsertSession(session.toEntity())
            AppResult.Success(session)
        } catch (t: Throwable) {
            AppResult.Failure(AppError.Database("Failed to upsert session: ${t.message}", cause = t))
        }

    override suspend fun recordAction(action: ActionRecord): AppResult<ActionRecord> =
        try {
            actionDao.upsert(action.toEntity())
            AppResult.Success(action)
        } catch (t: Throwable) {
            AppResult.Failure(AppError.Database("Failed to record action: ${t.message}", cause = t))
        }

    override suspend fun getActionsForSession(sessionId: String): List<ActionRecord> =
        actionDao.listBySession(sessionId).map { it.toDomain() }

    override suspend fun markRunningSessionsInterrupted(nowEpochMillis: Long): AppResult<Int> =
        try {
            val updated = sessionDao.markRunningAsInterrupted(
                runningStatus = SessionStatus.RUNNING.name,
                interruptedStatus = SessionStatus.INTERRUPTED.name,
                updatedAt = nowEpochMillis
            )
            AppResult.Success(updated)
        } catch (t: Throwable) {
            AppResult.Failure(AppError.Database("Failed to recover interrupted sessions: ${t.message}", cause = t))
        }
}

class DataStoreSettingsRepository(
    private val preferencesStore: DrawUiPreferencesStore
) : SettingsRepository {
    override fun observeSettings(): Flow<AppSettings> =
        preferencesStore.preferencesFlow.map { it.toDomain() }

    override suspend fun getSettings(): AppSettings =
        preferencesStore.readSnapshot().toDomain()

    override suspend fun setActiveWorkspaceId(workspaceId: String?): AppResult<Unit> =
        try {
            preferencesStore.setActiveWorkspaceId(workspaceId)
            AppResult.Success(Unit)
        } catch (t: Throwable) {
            AppResult.Failure(AppError.StorageIo("Failed to persist activeWorkspaceId: ${t.message}", cause = t))
        }

    override suspend fun setSelectedTargetPackage(packageName: String?): AppResult<Unit> =
        try {
            preferencesStore.setSelectedTargetPackage(packageName)
            AppResult.Success(Unit)
        } catch (t: Throwable) {
            AppResult.Failure(AppError.StorageIo("Failed to persist selectedTargetPackage: ${t.message}", cause = t))
        }

    override suspend fun setDefaultAnalysisMethod(method: String): AppResult<Unit> =
        try {
            preferencesStore.setDefaultAnalysisMethod(method)
            AppResult.Success(Unit)
        } catch (t: Throwable) {
            AppResult.Failure(AppError.StorageIo("Failed to persist defaultAnalysisMethod: ${t.message}", cause = t))
        }
}
