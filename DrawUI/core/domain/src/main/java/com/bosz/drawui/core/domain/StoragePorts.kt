package com.bosz.drawui.core.domain

import com.bosz.drawui.core.common.AppResult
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
import com.bosz.drawui.core.model.StorageIntegrityReport
import com.bosz.drawui.core.model.TemplateDocument
import com.bosz.drawui.core.model.TemplateStep
import com.bosz.drawui.core.model.UiNode
import com.bosz.drawui.core.model.Workspace
import com.bosz.drawui.core.model.WorkspaceCounts
import kotlinx.coroutines.flow.Flow

data class CreatedBuildResult(
    val build: BuildDocument,
    val revision: BuildRevision,
    val snapshot: ScreenSnapshot,
    val asset: AssetMetadata,
    val nodes: List<UiNode>
)

interface WorkspaceRepository {
    fun observeWorkspaces(): Flow<List<Workspace>>
    fun observeWorkspace(workspaceId: String): Flow<Workspace?>
    fun observeWorkspaceCounts(workspaceId: String): Flow<WorkspaceCounts>
    suspend fun getWorkspace(workspaceId: String): Workspace?
    suspend fun listWorkspaces(): List<Workspace>
    suspend fun upsertWorkspace(workspace: Workspace): AppResult<Workspace>
}

interface AssetRepository {
    suspend fun getAsset(assetId: String): AssetMetadata?
    suspend fun getSnapshot(snapshotId: String): ScreenSnapshot?
    suspend fun listAssets(workspaceId: String): List<AssetMetadata>
    suspend fun saveAssetBytes(
        workspaceId: String,
        category: AssetCategory,
        fileName: String,
        mimeType: String,
        bytes: ByteArray,
        immutable: Boolean = true
    ): AppResult<AssetMetadata>

    suspend fun readAssetBytes(assetId: String): AppResult<ByteArray>
    suspend fun auditIntegrity(workspaceId: String): AppResult<StorageIntegrityReport>
}

interface BuildRepository {
    fun observeBuilds(workspaceId: String): Flow<List<BuildDocument>>
    suspend fun getBuild(buildId: String): BuildDocument?
    suspend fun getLatestRevision(buildId: String): BuildRevision?
    suspend fun getRevision(revisionId: String): BuildRevision?
    suspend fun listRevisions(buildId: String): List<BuildRevision>
    suspend fun getNodesForRevision(revisionId: String): List<UiNode>
    suspend fun getTransitionsForRevision(revisionId: String): List<NodeTransition>

    suspend fun createBuildWithSnapshot(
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
    ): AppResult<CreatedBuildResult>

    suspend fun saveBuildRevision(
        revision: BuildRevision,
        nodes: List<UiNode>,
        transitions: List<NodeTransition>
    ): AppResult<BuildRevision>
}

interface FlowRepository {
    fun observeFlows(workspaceId: String): Flow<List<FlowDocument>>
    suspend fun getFlow(flowId: String): FlowDocument?
    suspend fun getScreens(flowId: String): List<FlowScreen>
    suspend fun getEdges(flowId: String): List<FlowEdge>
    suspend fun saveFlowGraph(
        flow: FlowDocument,
        screens: List<FlowScreen>,
        edges: List<FlowEdge>
    ): AppResult<FlowDocument>
}

interface TemplateRepository {
    fun observeTemplates(workspaceId: String): Flow<List<TemplateDocument>>
    suspend fun getTemplate(templateId: String): TemplateDocument?
    suspend fun getSteps(templateId: String): List<TemplateStep>
    suspend fun saveTemplate(
        template: TemplateDocument,
        steps: List<TemplateStep>
    ): AppResult<TemplateDocument>
}

interface SessionRepository {
    fun observeSessions(workspaceId: String): Flow<List<ExecutionSession>>
    suspend fun getSession(sessionId: String): ExecutionSession?
    suspend fun upsertSession(session: ExecutionSession): AppResult<ExecutionSession>
    suspend fun recordAction(action: ActionRecord): AppResult<ActionRecord>
    suspend fun getActionsForSession(sessionId: String): List<ActionRecord>
    suspend fun markRunningSessionsInterrupted(nowEpochMillis: Long): AppResult<Int>
}

interface SettingsRepository {
    fun observeSettings(): Flow<AppSettings>
    suspend fun getSettings(): AppSettings
    suspend fun setActiveWorkspaceId(workspaceId: String?): AppResult<Unit>
    suspend fun setSelectedTargetPackage(packageName: String?): AppResult<Unit>
    suspend fun setDefaultAnalysisMethod(method: String): AppResult<Unit>
}
