package com.bosz.drawui.core.database

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkspaceDao {
    @Query("SELECT * FROM workspaces ORDER BY updatedAtEpochMillis DESC")
    fun observeAll(): Flow<List<WorkspaceEntity>>

    @Query("SELECT * FROM workspaces WHERE workspaceId = :workspaceId LIMIT 1")
    fun observeById(workspaceId: String): Flow<WorkspaceEntity?>

    @Query("SELECT * FROM workspaces WHERE workspaceId = :workspaceId LIMIT 1")
    suspend fun getById(workspaceId: String): WorkspaceEntity?

    @Query("SELECT * FROM workspaces ORDER BY updatedAtEpochMillis DESC")
    suspend fun listAll(): List<WorkspaceEntity>

    @Upsert
    suspend fun upsert(entity: WorkspaceEntity)

    @Query("SELECT COUNT(*) FROM builds WHERE workspaceId = :workspaceId")
    fun observeBuildCount(workspaceId: String): Flow<Int>

    @Query("SELECT COUNT(*) FROM flows WHERE workspaceId = :workspaceId")
    fun observeFlowCount(workspaceId: String): Flow<Int>

    @Query("SELECT COUNT(*) FROM templates WHERE workspaceId = :workspaceId")
    fun observeTemplateCount(workspaceId: String): Flow<Int>
}

@Dao
interface AssetDao {
    @Query("SELECT * FROM asset_metadata WHERE assetId = :assetId LIMIT 1")
    suspend fun getById(assetId: String): AssetMetadataEntity?

    @Query("SELECT * FROM asset_metadata WHERE workspaceId = :workspaceId ORDER BY createdAtEpochMillis DESC")
    suspend fun listByWorkspace(workspaceId: String): List<AssetMetadataEntity>

    @Upsert
    suspend fun upsert(entity: AssetMetadataEntity)

    @Upsert
    suspend fun upsertSnapshot(entity: ScreenSnapshotEntity)

    @Query("SELECT * FROM screen_snapshots WHERE snapshotId = :snapshotId LIMIT 1")
    suspend fun getSnapshotById(snapshotId: String): ScreenSnapshotEntity?
}

@Dao
interface BuildDao {
    @Query("SELECT * FROM builds WHERE workspaceId = :workspaceId ORDER BY updatedAtEpochMillis DESC")
    fun observeByWorkspace(workspaceId: String): Flow<List<BuildDocumentEntity>>

    @Query("SELECT * FROM builds WHERE buildId = :buildId LIMIT 1")
    suspend fun getById(buildId: String): BuildDocumentEntity?

    @Upsert
    suspend fun upsertBuild(entity: BuildDocumentEntity)

    @Upsert
    suspend fun upsertRevision(entity: BuildRevisionEntity)

    @Query(
        "SELECT * FROM build_revisions WHERE buildId = :buildId " +
            "ORDER BY revisionNumber DESC LIMIT 1"
    )
    suspend fun getLatestRevision(buildId: String): BuildRevisionEntity?

    @Query("SELECT * FROM build_revisions WHERE revisionId = :revisionId LIMIT 1")
    suspend fun getRevisionById(revisionId: String): BuildRevisionEntity?

    @Query(
        "SELECT * FROM build_revisions WHERE buildId = :buildId " +
            "ORDER BY revisionNumber DESC"
    )
    suspend fun listRevisions(buildId: String): List<BuildRevisionEntity>

    @Upsert
    suspend fun upsertNodes(entities: List<UiNodeEntity>)

    @Query("SELECT * FROM ui_nodes WHERE screenRevisionId = :revisionId")
    suspend fun getNodesForRevision(revisionId: String): List<UiNodeEntity>

    @Upsert
    suspend fun upsertTransitions(entities: List<NodeTransitionEntity>)

    @Query("SELECT * FROM node_transitions WHERE buildRevisionId = :revisionId")
    suspend fun getTransitionsForRevision(revisionId: String): List<NodeTransitionEntity>
}

@Dao
interface FlowDao {
    @Query("SELECT * FROM flows WHERE workspaceId = :workspaceId ORDER BY updatedAtEpochMillis DESC")
    fun observeByWorkspace(workspaceId: String): Flow<List<FlowDocumentEntity>>

    @Query("SELECT * FROM flows WHERE flowId = :flowId LIMIT 1")
    suspend fun getById(flowId: String): FlowDocumentEntity?

    @Upsert
    suspend fun upsertFlow(entity: FlowDocumentEntity)

    @Query("SELECT * FROM flow_screens WHERE flowId = :flowId")
    suspend fun getScreens(flowId: String): List<FlowScreenEntity>

    @Query("SELECT * FROM flow_edges WHERE flowId = :flowId")
    suspend fun getEdges(flowId: String): List<FlowEdgeEntity>

    @Query("DELETE FROM flow_edges WHERE flowId = :flowId")
    suspend fun deleteEdgesForFlow(flowId: String)

    @Query("DELETE FROM flow_screens WHERE flowId = :flowId")
    suspend fun deleteScreensForFlow(flowId: String)

    @Upsert
    suspend fun upsertScreens(entities: List<FlowScreenEntity>)

    @Upsert
    suspend fun upsertEdges(entities: List<FlowEdgeEntity>)
}

@Dao
interface TemplateDao {
    @Query("SELECT * FROM templates WHERE workspaceId = :workspaceId ORDER BY updatedAtEpochMillis DESC")
    fun observeByWorkspace(workspaceId: String): Flow<List<TemplateDocumentEntity>>

    @Query("SELECT * FROM templates WHERE templateId = :templateId LIMIT 1")
    suspend fun getById(templateId: String): TemplateDocumentEntity?

    @Upsert
    suspend fun upsertTemplate(entity: TemplateDocumentEntity)

    @Query("SELECT * FROM template_steps WHERE templateId = :templateId ORDER BY sequenceOrder ASC")
    suspend fun getSteps(templateId: String): List<TemplateStepEntity>

    @Query("DELETE FROM template_steps WHERE templateId = :templateId")
    suspend fun deleteStepsForTemplate(templateId: String)

    @Upsert
    suspend fun upsertSteps(entities: List<TemplateStepEntity>)
}

@Dao
interface SessionDao {
    @Query("SELECT * FROM execution_sessions WHERE workspaceId = :workspaceId ORDER BY startedAtEpochMillis DESC")
    fun observeByWorkspace(workspaceId: String): Flow<List<ExecutionSessionEntity>>

    @Query("SELECT * FROM execution_sessions WHERE sessionId = :sessionId LIMIT 1")
    suspend fun getById(sessionId: String): ExecutionSessionEntity?

    @Upsert
    suspend fun upsertSession(entity: ExecutionSessionEntity)

    @Query(
        "UPDATE execution_sessions " +
            "SET status = :interruptedStatus, updatedAtEpochMillis = :updatedAt " +
            "WHERE status = :runningStatus"
    )
    suspend fun markRunningAsInterrupted(
        runningStatus: String,
        interruptedStatus: String,
        updatedAt: Long
    ): Int
}

@Dao
interface ActionRecordDao {
    @Upsert
    suspend fun upsert(entity: ActionRecordEntity)

    @Query("SELECT * FROM action_records WHERE sessionId = :sessionId ORDER BY sequence ASC")
    suspend fun listBySession(sessionId: String): List<ActionRecordEntity>
}
