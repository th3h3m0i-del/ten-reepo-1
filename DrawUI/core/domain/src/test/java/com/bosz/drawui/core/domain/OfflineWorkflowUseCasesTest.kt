package com.bosz.drawui.core.domain

import com.bosz.drawui.core.common.AppClock
import com.bosz.drawui.core.common.AppError
import com.bosz.drawui.core.common.AppResult
import com.bosz.drawui.core.common.IdGenerator
import com.bosz.drawui.core.model.AppSettings
import com.bosz.drawui.core.model.AssetCategory
import com.bosz.drawui.core.model.AssetMetadata
import com.bosz.drawui.core.model.BuildDocument
import com.bosz.drawui.core.model.BuildRevision
import com.bosz.drawui.core.model.NodeBounds
import com.bosz.drawui.core.model.NodeRole
import com.bosz.drawui.core.model.NodeSource
import com.bosz.drawui.core.model.NodeTransition
import com.bosz.drawui.core.model.ScreenGeometry
import com.bosz.drawui.core.model.ScreenSnapshot
import com.bosz.drawui.core.model.StorageIntegrityReport
import com.bosz.drawui.core.model.UiNode
import com.bosz.drawui.core.model.Workspace
import com.bosz.drawui.core.model.WorkspaceCounts
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OfflineWorkflowUseCasesTest {

    private class FixedClock(var now: Long = 2_000L) : AppClock {
        override fun nowEpochMillis(): Long = now
    }

    private class SequenceIdGenerator : IdGenerator {
        private var seq: Int = 0
        override fun newId(prefix: String): String = "${prefix}_${++seq}"
    }

    private class InMemorySettingsRepository(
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

    private class InMemoryWorkspaceRepository(
        initial: List<Workspace> = emptyList()
    ) : WorkspaceRepository {
        val items = MutableStateFlow(initial)
        override fun observeWorkspaces(): Flow<List<Workspace>> = items
        override fun observeWorkspace(workspaceId: String): Flow<Workspace?> =
            items.map { list -> list.firstOrNull { it.workspaceId == workspaceId } }
        override fun observeWorkspaceCounts(workspaceId: String): Flow<WorkspaceCounts> =
            MutableStateFlow(WorkspaceCounts())
        override suspend fun getWorkspace(workspaceId: String): Workspace? =
            items.value.firstOrNull { it.workspaceId == workspaceId }
        override suspend fun listWorkspaces(): List<Workspace> = items.value
        override suspend fun upsertWorkspace(workspace: Workspace): AppResult<Workspace> {
            items.value = listOf(workspace) + items.value.filterNot { it.workspaceId == workspace.workspaceId }
            return AppResult.Success(workspace)
        }
    }

    private class InMemoryBuildRepository : BuildRepository {
        val buildsFlow = MutableStateFlow(emptyList<BuildDocument>())
        val revisionsById = LinkedHashMap<String, BuildRevision>()
        val nodesById = LinkedHashMap<String, UiNode>()
        val transitionsById = LinkedHashMap<String, NodeTransition>()

        override fun observeBuilds(workspaceId: String): Flow<List<BuildDocument>> =
            buildsFlow.map { list -> list.filter { it.workspaceId == workspaceId } }

        override suspend fun getBuild(buildId: String): BuildDocument? =
            buildsFlow.value.firstOrNull { it.buildId == buildId }

        override suspend fun getLatestRevision(buildId: String): BuildRevision? =
            revisionsById.values.filter { it.buildId == buildId }.maxByOrNull { it.revisionNumber }

        override suspend fun getRevision(revisionId: String): BuildRevision? =
            revisionsById[revisionId]

        override suspend fun listRevisions(buildId: String): List<BuildRevision> =
            revisionsById.values
                .filter { it.buildId == buildId }
                .sortedByDescending { it.revisionNumber }

        override suspend fun getNodesForRevision(revisionId: String): List<UiNode> =
            nodesById.values.filter { it.screenRevisionId == revisionId }

        override suspend fun getTransitionsForRevision(revisionId: String): List<NodeTransition> =
            transitionsById.values.filter { it.buildRevisionId == revisionId }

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
        ): AppResult<CreatedBuildResult> =
            AppResult.Failure(AppError.Unexpected("not used"))

        override suspend fun saveBuildRevision(
            revision: BuildRevision,
            nodes: List<UiNode>,
            transitions: List<NodeTransition>
        ): AppResult<BuildRevision> {
            if (revisionsById.containsKey(revision.revisionId)) {
                return AppResult.Failure(AppError.Database("Revision already exists"))
            }
            revisionsById[revision.revisionId] = revision
            // Simulate Room @Upsert global primary key semantics to prove D-09 remap protects prior revisions
            for (n in nodes) {
                nodesById[n.nodeId] = n
            }
            for (t in transitions) {
                transitionsById[t.transitionId] = t
            }
            buildsFlow.value = buildsFlow.value.map { b ->
                if (b.buildId == revision.buildId) {
                    b.copy(
                        currentRevisionId = revision.revisionId,
                        latestSnapshotId = revision.snapshotId,
                        updatedAtEpochMillis = revision.createdAtEpochMillis
                    )
                } else {
                    b
                }
            }
            return AppResult.Success(revision)
        }
    }

    private class InMemoryAssetRepository : AssetRepository {
        val assets = mutableListOf<AssetMetadata>()
        val snapshots = mutableListOf<ScreenSnapshot>()
        val bytesByAssetId = LinkedHashMap<String, ByteArray>()

        override suspend fun getAsset(assetId: String): AssetMetadata? =
            assets.firstOrNull { it.assetId == assetId }

        override suspend fun getSnapshot(snapshotId: String): ScreenSnapshot? =
            snapshots.firstOrNull { it.snapshotId == snapshotId }

        override suspend fun listAssets(workspaceId: String): List<AssetMetadata> =
            assets.filter { it.workspaceId == workspaceId }

        override suspend fun saveAssetBytes(
            workspaceId: String,
            category: AssetCategory,
            fileName: String,
            mimeType: String,
            bytes: ByteArray,
            immutable: Boolean
        ): AppResult<AssetMetadata> =
            AppResult.Failure(AppError.Unexpected("not used"))

        override suspend fun readAssetBytes(assetId: String): AppResult<ByteArray> =
            bytesByAssetId[assetId]?.let { AppResult.Success(it) }
                ?: AppResult.Failure(AppError.NotFound("Asset bytes not found: $assetId"))

        override suspend fun auditIntegrity(workspaceId: String): AppResult<StorageIntegrityReport> =
            AppResult.Success(StorageIntegrityReport(workspaceId, 0, emptyList(), emptyList(), emptyList()))
    }

    @Test
    fun setSelectedTargetPackageValidatesAndSyncsSettingsAndActiveWorkspace() = runBlocking {
        val ws = Workspace("ws_1", "Default Workspace", null, 100L, 100L)
        val settingsRepo = InMemorySettingsRepository(AppSettings(activeWorkspaceId = "ws_1"))
        val wsRepo = InMemoryWorkspaceRepository(listOf(ws))
        val useCase = SetSelectedTargetPackageUseCase(settingsRepo, wsRepo, FixedClock(5_000L))

        val badSingleSegment = useCase("calculator")
        assertTrue(badSingleSegment is AppResult.Failure && badSingleSegment.error is AppError.Validation)

        val badDigitsStart = useCase("com.123bad.app")
        assertTrue(badDigitsStart is AppResult.Failure && badDigitsStart.error is AppError.Validation)

        val ok = useCase("  com.android.settings  ")
        assertTrue(ok is AppResult.Success)
        assertEquals("com.android.settings", (ok as AppResult.Success).value)
        assertEquals("com.android.settings", settingsRepo.getSettings().selectedTargetPackage)
        assertEquals("com.android.settings", wsRepo.getWorkspace("ws_1")?.targetPackageName)
        assertEquals(5_000L, wsRepo.getWorkspace("ws_1")?.updatedAtEpochMillis)

        val cleared = useCase("   ")
        assertTrue(cleared is AppResult.Success)
        assertNull((cleared as AppResult.Success).value)
        assertNull(settingsRepo.getSettings().selectedTargetPackage)
        assertNull(wsRepo.getWorkspace("ws_1")?.targetPackageName)
    }

    @Test
    fun observeActiveWorkspaceBuildsSwitchesWithActiveWorkspace() = runBlocking {
        val settingsRepo = InMemorySettingsRepository(AppSettings(activeWorkspaceId = null))
        val buildRepo = InMemoryBuildRepository()
        buildRepo.buildsFlow.value = listOf(
            BuildDocument("b1", "ws_1", "Login", "r1", "s1", 10L, 20L),
            BuildDocument("b2", "ws_2", "Checkout", "r2", "s2", 10L, 30L)
        )
        val useCase = ObserveActiveWorkspaceBuildsUseCase(settingsRepo, buildRepo)

        assertTrue(useCase().first().isEmpty())

        settingsRepo.setActiveWorkspaceId("ws_1")
        assertEquals(listOf("b1"), useCase().first().map { it.buildId })

        settingsRepo.setActiveWorkspaceId("ws_2")
        assertEquals(listOf("b2"), useCase().first().map { it.buildId })
    }

    @Test
    fun getBuildDetailValidatesAndLoadsSpecificOrLatestRevision() = runBlocking {
        val buildRepo = InMemoryBuildRepository()
        val assetRepo = InMemoryAssetRepository()
        val useCase = GetBuildDetailUseCase(buildRepo, assetRepo)

        val blank = useCase("  ")
        assertTrue(blank is AppResult.Failure && blank.error is AppError.Validation)

        val missing = useCase("build_missing")
        assertTrue(missing is AppResult.Failure && missing.error is AppError.NotFound)

        val asset = AssetMetadata(
            assetId = "asset_1",
            workspaceId = "ws_1",
            category = AssetCategory.SNAPSHOTS,
            relativePath = "workspaces/ws_1/snapshots/home.png",
            mimeType = "image/png",
            sizeBytes = 1024L,
            sha256 = "a".repeat(64),
            immutable = true,
            createdAtEpochMillis = 10L
        )
        val snapshot = ScreenSnapshot(
            snapshotId = "snap_1",
            workspaceId = "ws_1",
            assetId = "asset_1",
            geometry = ScreenGeometry(1280, 2772, 520, "PORTRAIT"),
            packageName = "com.demo.app",
            capturedAtEpochMillis = 10L
        )
        val build = BuildDocument("build_1", "ws_1", "Home Screen", "rev_2", "snap_1", 10L, 30L)
        val rev1 = BuildRevision("rev_1", "build_1", "ws_1", 1, "snap_1", null, null, 20L)
        val rev2 = BuildRevision("rev_2", "build_1", "ws_1", 2, "snap_1", null, null, 30L)
        val node1 = UiNode("node_1", "rev_1", NodeBounds(10, 20, 210, 90), "V1 Button", NodeRole.BUTTON, source = NodeSource.MANUAL)
        val node2 = UiNode("node_2", "rev_2", NodeBounds(20, 30, 300, 120), "V2 Button", NodeRole.BUTTON, source = NodeSource.MANUAL)
        val tr2 = NodeTransition("tr_2", "rev_2", "node_2", "CLICK", "{}", "Next", 30L)

        assetRepo.assets.add(asset)
        assetRepo.snapshots.add(snapshot)
        buildRepo.buildsFlow.value = listOf(build)
        buildRepo.revisionsById["rev_1"] = rev1
        buildRepo.revisionsById["rev_2"] = rev2
        buildRepo.nodesById["node_1"] = node1
        buildRepo.nodesById["node_2"] = node2
        buildRepo.transitionsById["tr_2"] = tr2

        val loadedLatest = useCase("build_1") as AppResult.Success
        assertEquals(2, loadedLatest.value.latestRevision?.revisionNumber)
        assertEquals(2, loadedLatest.value.activeRevision?.revisionNumber)
        assertEquals(listOf(2, 1), loadedLatest.value.revisions.map { it.revisionNumber })
        assertEquals("V2 Button", loadedLatest.value.nodes.single().label)
        assertEquals(1, loadedLatest.value.transitions.size)

        val loadedOld = useCase("build_1", revisionId = "rev_1") as AppResult.Success
        assertEquals(2, loadedOld.value.latestRevision?.revisionNumber)
        assertEquals(1, loadedOld.value.activeRevision?.revisionNumber)
        assertEquals("V1 Button", loadedOld.value.nodes.single().label)
        assertTrue(loadedOld.value.transitions.isEmpty())

        val badRev = useCase("build_1", revisionId = "rev_unknown")
        assertTrue(badRev is AppResult.Failure && badRev.error is AppError.NotFound)
    }

    @Test
    fun loadSnapshotImageValidatesAndReadsVerifiedBytes() = runBlocking {
        val assetRepo = InMemoryAssetRepository()
        val payload = byteArrayOf(1, 2, 3, 4)
        assetRepo.bytesByAssetId["asset_9"] = payload
        val useCase = LoadSnapshotImageUseCase(assetRepo)

        val blank = useCase("  ")
        assertTrue(blank is AppResult.Failure && blank.error is AppError.Validation)

        val loaded = useCase("asset_9")
        assertTrue(loaded is AppResult.Success)
        assertArrayEquals(payload, (loaded as AppResult.Success).value)
    }

    @Test
    fun saveBuildRevisionPreservesPriorRevisionImmutabilityAndRemapsIds() = runBlocking {
        val buildRepo = InMemoryBuildRepository()
        val assetRepo = InMemoryAssetRepository()
        val clock = FixedClock(10_000L)
        val useCase = SaveBuildRevisionUseCase(buildRepo, assetRepo, SequenceIdGenerator(), clock)

        val snapshot = ScreenSnapshot(
            snapshotId = "snap_1",
            workspaceId = "ws_1",
            assetId = "asset_1",
            geometry = ScreenGeometry(1080, 2400, 440, "PORTRAIT"),
            packageName = "com.demo.app",
            capturedAtEpochMillis = 1_000L
        )
        assetRepo.snapshots.add(snapshot)

        val build = BuildDocument("build_1", "ws_1", "Login", "rev_init", "snap_1", 1_000L, 1_000L)
        val rev1 = BuildRevision("rev_init", "build_1", "ws_1", 1, "snap_1", null, null, 1_000L)
        val v1Node = UiNode("node_v1", "rev_init", NodeBounds(50, 100, 450, 220), "Sign In", NodeRole.BUTTON, source = NodeSource.MANUAL)
        val v1Transition = NodeTransition("tr_v1", "rev_init", "node_v1", "CLICK", "{}", "Home", 1_000L)

        buildRepo.buildsFlow.value = listOf(build)
        buildRepo.revisionsById[rev1.revisionId] = rev1
        buildRepo.nodesById[v1Node.nodeId] = v1Node
        buildRepo.transitionsById[v1Transition.transitionId] = v1Transition

        // Edit v1 node in place with SAME draft nodeId/transitionId and save as Revision 2
        val editedDraftNode = v1Node.copy(label = "Sign In Updated", bounds = NodeBounds(60, 120, 500, 250))
        val editedDraftTransition = v1Transition.copy(actionType = "long_click", targetHint = "Account")

        val savedRes = useCase(
            buildId = "build_1",
            nodes = listOf(editedDraftNode),
            transitions = listOf(editedDraftTransition)
        )
        assertTrue(savedRes is AppResult.Success)
        val saved = (savedRes as AppResult.Success).value

        assertEquals(2, saved.revision.revisionNumber)
        assertNotEquals("rev_init", saved.revision.revisionId)
        assertEquals(1, saved.nodes.size)
        assertEquals(1, saved.transitions.size)

        val v2Node = saved.nodes.single()
        val v2Transition = saved.transitions.single()
        assertNotEquals("node_v1", v2Node.nodeId)
        assertEquals(saved.revision.revisionId, v2Node.screenRevisionId)
        assertEquals("Sign In Updated", v2Node.label)
        assertNotEquals("tr_v1", v2Transition.transitionId)
        assertEquals(v2Node.nodeId, v2Transition.sourceNodeId)
        assertEquals("LONG_CLICK", v2Transition.actionType)

        // D-09 critical check: Revision 1 nodes and transitions remain 100% intact
        val rev1NodesAfter = buildRepo.getNodesForRevision("rev_init")
        val rev1TransitionsAfter = buildRepo.getTransitionsForRevision("rev_init")
        assertEquals(1, rev1NodesAfter.size)
        assertEquals("node_v1", rev1NodesAfter.single().nodeId)
        assertEquals("Sign In", rev1NodesAfter.single().label)
        assertEquals(1, rev1TransitionsAfter.size)
        assertEquals("node_v1", rev1TransitionsAfter.single().sourceNodeId)
        assertEquals("CLICK", rev1TransitionsAfter.single().actionType)
    }

    @Test
    fun saveBuildRevisionRejectsInvalidBoundsAndDanglingTransition() = runBlocking {
        val buildRepo = InMemoryBuildRepository()
        val assetRepo = InMemoryAssetRepository()
        val useCase = SaveBuildRevisionUseCase(buildRepo, assetRepo, SequenceIdGenerator(), FixedClock())

        assetRepo.snapshots.add(
            ScreenSnapshot(
                snapshotId = "snap_1",
                workspaceId = "ws_1",
                assetId = "asset_1",
                geometry = ScreenGeometry(1000, 2000, 440, "PORTRAIT"),
                capturedAtEpochMillis = 100L
            )
        )
        buildRepo.buildsFlow.value = listOf(
            BuildDocument("build_1", "ws_1", "Screen", "rev_1", "snap_1", 100L, 100L)
        )
        buildRepo.revisionsById["rev_1"] = BuildRevision("rev_1", "build_1", "ws_1", 1, "snap_1", null, null, 100L)

        val outOfBoundsNode = UiNode("d1", "rev_1", NodeBounds(10, 10, 1200, 200), "Wide", NodeRole.BUTTON, source = NodeSource.MANUAL)
        val badBounds = useCase("build_1", listOf(outOfBoundsNode), emptyList())
        assertTrue(badBounds is AppResult.Failure && badBounds.error is AppError.Validation)

        val validNode = UiNode("d1", "rev_1", NodeBounds(10, 10, 200, 100), "OK", NodeRole.BUTTON, source = NodeSource.MANUAL)
        val danglingTr = NodeTransition("t1", "rev_1", "missing_node", "CLICK", "{}", "Next", 100L)
        val badTr = useCase("build_1", listOf(validNode), listOf(danglingTr))
        assertTrue(badTr is AppResult.Failure && badTr.error is AppError.Validation)

        val badActionTr = NodeTransition("t2", "rev_1", "d1", "SHELL_EXEC", "{}", null, 100L)
        val badAction = useCase("build_1", listOf(validNode), listOf(badActionTr))
        assertTrue(badAction is AppResult.Failure && badAction.error is AppError.Validation)
    }
}
