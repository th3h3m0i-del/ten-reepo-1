package com.bosz.drawui.core.domain

import com.bosz.drawui.core.common.AppClock
import com.bosz.drawui.core.common.AppError
import com.bosz.drawui.core.common.AppResult
import com.bosz.drawui.core.common.IdGenerator
import com.bosz.drawui.core.model.ActionRecord
import com.bosz.drawui.core.model.AppSettings
import com.bosz.drawui.core.model.AssetCategory
import com.bosz.drawui.core.model.AssetMetadata
import com.bosz.drawui.core.model.BuildDocument
import com.bosz.drawui.core.model.BuildRevision
import com.bosz.drawui.core.model.ExecutionSession
import com.bosz.drawui.core.model.NodeBounds
import com.bosz.drawui.core.model.NodeRole
import com.bosz.drawui.core.model.NodeSource
import com.bosz.drawui.core.model.NodeTransition
import com.bosz.drawui.core.model.ScreenGeometry
import com.bosz.drawui.core.model.ScreenSnapshot
import com.bosz.drawui.core.model.SessionMode
import com.bosz.drawui.core.model.SessionStatus
import com.bosz.drawui.core.model.StorageIntegrityReport
import com.bosz.drawui.core.model.UiNode
import com.bosz.drawui.core.model.Workspace
import com.bosz.drawui.core.model.WorkspaceCounts
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StorageUseCasesTest {

    private class FakeClock(var currentMillis: Long = 1_700_000_000_000L) : AppClock {
        override fun nowEpochMillis(): Long = currentMillis
    }

    private class SequenceIdGenerator : IdGenerator {
        private var counter = 0
        override fun newId(prefix: String): String {
            counter += 1
            return if (prefix.isBlank()) "id_$counter" else "${prefix}_$counter"
        }
    }

    private class FakeWorkspaceRepository : WorkspaceRepository {
        val workspacesFlow = MutableStateFlow<List<Workspace>>(emptyList())
        val countsByWorkspace: MutableStateFlow<Map<String, WorkspaceCounts>> = MutableStateFlow(emptyMap())

        override fun observeWorkspaces(): Flow<List<Workspace>> = workspacesFlow

        override fun observeWorkspace(workspaceId: String): Flow<Workspace?> =
            workspacesFlow.map { list -> list.firstOrNull { it.workspaceId == workspaceId } }

        override fun observeWorkspaceCounts(workspaceId: String): Flow<WorkspaceCounts> =
            countsByWorkspace.map { map -> map[workspaceId] ?: WorkspaceCounts() }

        override suspend fun getWorkspace(workspaceId: String): Workspace? =
            workspacesFlow.value.firstOrNull { it.workspaceId == workspaceId }

        override suspend fun listWorkspaces(): List<Workspace> = workspacesFlow.value

        override suspend fun upsertWorkspace(workspace: Workspace): AppResult<Workspace> {
            val rest = workspacesFlow.value.filterNot { it.workspaceId == workspace.workspaceId }
            workspacesFlow.value = listOf(workspace) + rest
            return AppResult.Success(workspace)
        }
    }

    private class FakeSettingsRepository(
        initial: AppSettings = AppSettings()
    ) : SettingsRepository {
        val state = MutableStateFlow(initial)

        override fun observeSettings(): Flow<AppSettings> = state

        override suspend fun getSettings(): AppSettings = state.value

        override suspend fun setActiveWorkspaceId(workspaceId: String?): AppResult<Unit> {
            state.value = state.value.copy(activeWorkspaceId = workspaceId)
            return AppResult.Success(Unit)
        }

        override suspend fun setSelectedTargetPackage(packageName: String?): AppResult<Unit> {
            state.value = state.value.copy(selectedTargetPackage = packageName)
            return AppResult.Success(Unit)
        }

        override suspend fun setDefaultAnalysisMethod(method: String): AppResult<Unit> {
            state.value = state.value.copy(defaultAnalysisMethod = method)
            return AppResult.Success(Unit)
        }
    }

    private class FakeSessionRepository : SessionRepository {
        val sessions = LinkedHashMap<String, ExecutionSession>()
        val actions = mutableListOf<ActionRecord>()

        override fun observeSessions(workspaceId: String): Flow<List<ExecutionSession>> =
            MutableStateFlow(sessions.values.filter { it.workspaceId == workspaceId })

        override suspend fun getSession(sessionId: String): ExecutionSession? = sessions[sessionId]

        override suspend fun upsertSession(session: ExecutionSession): AppResult<ExecutionSession> {
            sessions[session.sessionId] = session
            return AppResult.Success(session)
        }

        override suspend fun recordAction(action: ActionRecord): AppResult<ActionRecord> {
            actions.add(action)
            return AppResult.Success(action)
        }

        override suspend fun getActionsForSession(sessionId: String): List<ActionRecord> =
            actions.filter { it.sessionId == sessionId }

        override suspend fun markRunningSessionsInterrupted(nowEpochMillis: Long): AppResult<Int> {
            var count = 0
            for ((id, s) in sessions.entries.toList()) {
                if (s.status == SessionStatus.RUNNING) {
                    sessions[id] = s.copy(
                        status = SessionStatus.INTERRUPTED,
                        updatedAtEpochMillis = nowEpochMillis
                    )
                    count += 1
                }
            }
            return AppResult.Success(count)
        }
    }

    private class FakeBuildRepository : BuildRepository {
        var lastCreatedName: String? = null
        var createCalls: Int = 0

        override fun observeBuilds(workspaceId: String): Flow<List<BuildDocument>> =
            MutableStateFlow(emptyList())

        override suspend fun getBuild(buildId: String): BuildDocument? = null
        override suspend fun getLatestRevision(buildId: String): BuildRevision? = null
        override suspend fun getRevision(revisionId: String): BuildRevision? = null
        override suspend fun listRevisions(buildId: String): List<BuildRevision> = emptyList()
        override suspend fun getNodesForRevision(revisionId: String): List<UiNode> = emptyList()
        override suspend fun getTransitionsForRevision(revisionId: String): List<NodeTransition> = emptyList()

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
            createCalls += 1
            lastCreatedName = name
            val asset = AssetMetadata(
                assetId = "asset_1",
                workspaceId = workspaceId,
                category = AssetCategory.SNAPSHOTS,
                relativePath = "workspaces/$workspaceId/snapshots/$snapshotFileName",
                mimeType = snapshotMimeType,
                sizeBytes = snapshotBytes.size.toLong(),
                sha256 = "0".repeat(64),
                immutable = true,
                createdAtEpochMillis = 100L
            )
            val snapshot = ScreenSnapshot(
                snapshotId = "snap_1",
                workspaceId = workspaceId,
                assetId = asset.assetId,
                geometry = geometry,
                packageName = packageName,
                capturedAtEpochMillis = 100L
            )
            val build = BuildDocument(
                buildId = "build_1",
                workspaceId = workspaceId,
                name = name,
                currentRevisionId = "rev_1",
                latestSnapshotId = snapshot.snapshotId,
                createdAtEpochMillis = 100L,
                updatedAtEpochMillis = 100L
            )
            val revision = BuildRevision(
                revisionId = "rev_1",
                buildId = build.buildId,
                workspaceId = workspaceId,
                revisionNumber = 1,
                snapshotId = snapshot.snapshotId,
                analysisSummaryJson = analysisSummaryJson,
                annotationsJson = annotationsJson,
                createdAtEpochMillis = 100L
            )
            return AppResult.Success(
                CreatedBuildResult(build, revision, snapshot, asset, initialNodes)
            )
        }

        override suspend fun saveBuildRevision(
            revision: BuildRevision,
            nodes: List<UiNode>,
            transitions: List<NodeTransition>
        ): AppResult<BuildRevision> = AppResult.Success(revision)
    }

    private class FakeAssetRepository(
        private val report: StorageIntegrityReport
    ) : AssetRepository {
        override suspend fun getAsset(assetId: String): AssetMetadata? = null
        override suspend fun getSnapshot(snapshotId: String): ScreenSnapshot? = null
        override suspend fun listAssets(workspaceId: String): List<AssetMetadata> = emptyList()
        override suspend fun saveAssetBytes(
            workspaceId: String,
            category: AssetCategory,
            fileName: String,
            mimeType: String,
            bytes: ByteArray,
            immutable: Boolean
        ): AppResult<AssetMetadata> = AppResult.Failure(AppError.Unexpected("not used"))

        override suspend fun readAssetBytes(assetId: String): AppResult<ByteArray> =
            AppResult.Failure(AppError.NotFound("not used"))

        override suspend fun auditIntegrity(workspaceId: String): AppResult<StorageIntegrityReport> =
            AppResult.Success(report.copy(workspaceId = workspaceId))
    }

    @Test
    fun ensureActiveWorkspaceCreatesLinksReusesAndFallsBackCleanly() = runBlocking {
        val wsRepo = FakeWorkspaceRepository()
        val settingsRepo = FakeSettingsRepository(AppSettings(selectedTargetPackage = "com.example.target"))
        val useCase = EnsureActiveWorkspaceUseCase(wsRepo, settingsRepo, SequenceIdGenerator(), FakeClock(500L))

        // 1. Empty store -> creates default workspace and links activeWorkspaceId
        val first = useCase()
        assertTrue(first is AppResult.Success)
        val created = (first as AppResult.Success).value
        assertEquals("ws_1", created.workspaceId)
        assertEquals(EnsureActiveWorkspaceUseCase.DEFAULT_WORKSPACE_NAME, created.name)
        assertEquals("com.example.target", created.targetPackageName)
        assertEquals("ws_1", settingsRepo.getSettings().activeWorkspaceId)

        // 2. Subsequent call reuses existing active workspace without duplicating
        val second = useCase()
        assertTrue(second is AppResult.Success)
        assertEquals("ws_1", (second as AppResult.Success).value.workspaceId)
        assertEquals(1, wsRepo.listWorkspaces().size)

        // 3. Stale activeWorkspaceId falls back to existing workspace and repairs setting
        settingsRepo.setActiveWorkspaceId("ws_deleted")
        val repaired = useCase()
        assertTrue(repaired is AppResult.Success)
        assertEquals("ws_1", (repaired as AppResult.Success).value.workspaceId)
        assertEquals("ws_1", settingsRepo.getSettings().activeWorkspaceId)
    }

    @Test
    fun recoverInterruptedSessionsOnlyMarksRunningSessions() = runBlocking {
        val repo = FakeSessionRepository()
        val clock = FakeClock(9_999L)
        repo.upsertSession(
            ExecutionSession("s_run", "ws_1", SessionMode.LIVE, SessionStatus.RUNNING, startedAtEpochMillis = 1L, updatedAtEpochMillis = 2L)
        )
        repo.upsertSession(
            ExecutionSession("s_done", "ws_1", SessionMode.OFFLINE, SessionStatus.COMPLETED, startedAtEpochMillis = 1L, updatedAtEpochMillis = 3L)
        )
        repo.upsertSession(
            ExecutionSession("s_stop", "ws_1", SessionMode.LIVE, SessionStatus.STOPPED, startedAtEpochMillis = 1L, updatedAtEpochMillis = 4L)
        )

        val useCase = RecoverInterruptedSessionsUseCase(repo, clock)
        val result = useCase()
        assertTrue(result is AppResult.Success)
        assertEquals(1, (result as AppResult.Success).value)
        assertEquals(SessionStatus.INTERRUPTED, repo.getSession("s_run")?.status)
        assertEquals(9_999L, repo.getSession("s_run")?.updatedAtEpochMillis)
        assertEquals(SessionStatus.COMPLETED, repo.getSession("s_done")?.status)
        assertEquals(SessionStatus.STOPPED, repo.getSession("s_stop")?.status)
    }

    @Test
    fun observeWorkspaceOverviewEmitsNullThenCombinesWorkspaceCountsAndSettings() = runBlocking {
        val wsRepo = FakeWorkspaceRepository()
        val settingsRepo = FakeSettingsRepository()
        val observe = ObserveWorkspaceOverviewUseCase(wsRepo, settingsRepo)

        assertNull(observe().first())

        val ws = Workspace("ws_live", "Main Lab", null, 10L, 20L)
        wsRepo.upsertWorkspace(ws)
        wsRepo.countsByWorkspace.value = mapOf("ws_live" to WorkspaceCounts(buildCount = 2, flowCount = 1, templateCount = 3))
        settingsRepo.setActiveWorkspaceId("ws_live")
        settingsRepo.setSelectedTargetPackage("com.demo.app")

        val overview = observe().first()
        assertTrue(overview != null)
        assertEquals("Main Lab", overview!!.workspace.name)
        assertEquals(2, overview.counts.buildCount)
        assertEquals(1, overview.counts.flowCount)
        assertEquals(3, overview.counts.templateCount)
        assertEquals("com.demo.app", overview.settings.selectedTargetPackage)
    }

    @Test
    fun createBuildSnapshotValidatesInputsAndDelegatesValidRequest() = runBlocking {
        val repo = FakeBuildRepository()
        val useCase = CreateBuildSnapshotUseCase(repo)
        val goodGeo = ScreenGeometry(1280, 2772, 520, "PORTRAIT")
        val badNode = UiNode(
            nodeId = "n1",
            screenRevisionId = "rev",
            bounds = NodeBounds(100, 10, 50, 20),
            label = "Invalid",
            role = NodeRole.BUTTON,
            source = NodeSource.MANUAL
        )

        val emptyBytes = useCase("ws_1", "Home", "a.png", "image/png", ByteArray(0), goodGeo)
        assertTrue(emptyBytes is AppResult.Failure && emptyBytes.error is AppError.Validation)

        val invalidGeo = useCase("ws_1", "Home", "a.png", "image/png", byteArrayOf(1), goodGeo.copy(widthPx = 0))
        assertTrue(invalidGeo is AppResult.Failure && invalidGeo.error is AppError.Validation)

        val invalidNode = useCase("ws_1", "Home", "a.png", "image/png", byteArrayOf(1), goodGeo, initialNodes = listOf(badNode))
        assertTrue(invalidNode is AppResult.Failure && invalidNode.error is AppError.Validation)
        assertEquals(0, repo.createCalls)

        val ok = useCase("ws_1", "  Login Screen  ", "login.png", "image/png", byteArrayOf(1, 2, 3), goodGeo)
        assertTrue(ok is AppResult.Success)
        assertEquals(1, repo.createCalls)
        assertEquals("Login Screen", repo.lastCreatedName)
    }

    @Test
    fun auditWorkspaceStorageValidatesWorkspaceIdAndReturnsReport() = runBlocking {
        val fakeReport = StorageIntegrityReport("ws_1", 4, emptyList(), emptyList(), emptyList())
        val useCase = AuditWorkspaceStorageUseCase(FakeAssetRepository(fakeReport))

        val blank = useCase("  ")
        assertTrue(blank is AppResult.Failure && blank.error is AppError.Validation)

        val ok = useCase("ws_99")
        assertTrue(ok is AppResult.Success)
        assertEquals("ws_99", (ok as AppResult.Success).value.workspaceId)
        assertTrue(ok.value.isHealthy)
    }
}
