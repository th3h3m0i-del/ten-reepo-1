package com.bosz.drawui.core.domain

import com.bosz.drawui.core.common.AppClock
import com.bosz.drawui.core.common.AppError
import com.bosz.drawui.core.common.AppResult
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
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OfflineWorkflowUseCasesTest {

    private class FixedClock(var now: Long = 2_000L) : AppClock {
        override fun nowEpochMillis(): Long = now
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
        val revisions = mutableListOf<BuildRevision>()
        val nodes = mutableListOf<UiNode>()
        val transitions = mutableListOf<NodeTransition>()

        override fun observeBuilds(workspaceId: String): Flow<List<BuildDocument>> =
            buildsFlow.map { list -> list.filter { it.workspaceId == workspaceId } }

        override suspend fun getBuild(buildId: String): BuildDocument? =
            buildsFlow.value.firstOrNull { it.buildId == buildId }

        override suspend fun getLatestRevision(buildId: String): BuildRevision? =
            revisions.filter { it.buildId == buildId }.maxByOrNull { it.revisionNumber }

        override suspend fun getNodesForRevision(revisionId: String): List<UiNode> =
            nodes.filter { it.screenRevisionId == revisionId }

        override suspend fun getTransitionsForRevision(revisionId: String): List<NodeTransition> =
            transitions.filter { it.buildRevisionId == revisionId }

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
        ): AppResult<BuildRevision> = AppResult.Success(revision)
    }

    private class InMemoryAssetRepository : AssetRepository {
        val assets = mutableListOf<AssetMetadata>()
        val snapshots = mutableListOf<ScreenSnapshot>()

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
            AppResult.Failure(AppError.NotFound("not used"))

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
    fun getBuildDetailValidatesAndAssemblesFullAggregate() = runBlocking {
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
        val build = BuildDocument("build_1", "ws_1", "Home Screen", "rev_1", "snap_1", 10L, 20L)
        val revision = BuildRevision("rev_1", "build_1", "ws_1", 1, "snap_1", null, null, 20L)
        val node = UiNode("node_1", "rev_1", NodeBounds(10, 20, 210, 90), "Continue", NodeRole.BUTTON, source = NodeSource.MANUAL)
        val transition = NodeTransition("tr_1", "rev_1", "node_1", "CLICK", "{}", "Next", 20L)

        assetRepo.assets.add(asset)
        assetRepo.snapshots.add(snapshot)
        buildRepo.buildsFlow.value = listOf(build)
        buildRepo.revisions.add(revision)
        buildRepo.nodes.add(node)
        buildRepo.transitions.add(transition)

        val loaded = useCase("build_1")
        assertTrue(loaded is AppResult.Success)
        val detail = (loaded as AppResult.Success).value
        assertEquals("Home Screen", detail.build.name)
        assertEquals(1, detail.latestRevision?.revisionNumber)
        assertEquals(1280, detail.snapshot?.geometry?.widthPx)
        assertEquals("a".repeat(64), detail.asset?.sha256)
        assertEquals(1, detail.nodes.size)
        assertEquals(1, detail.transitions.size)
    }
}
