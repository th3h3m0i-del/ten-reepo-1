package com.bosz.drawui.core.database

import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey

@Entity(tableName = "workspaces")
data class WorkspaceEntity(
    @PrimaryKey val workspaceId: String,
    val name: String,
    val targetPackageName: String?,
    val createdAtEpochMillis: Long,
    val updatedAtEpochMillis: Long
)

@Entity(
    tableName = "asset_metadata",
    foreignKeys = [
        ForeignKey(
            entity = WorkspaceEntity::class,
            parentColumns = ["workspaceId"],
            childColumns = ["workspaceId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index(value = ["workspaceId"]),
        Index(value = ["workspaceId", "relativePath"], unique = true)
    ]
)
data class AssetMetadataEntity(
    @PrimaryKey val assetId: String,
    val workspaceId: String,
    val category: String,
    val relativePath: String,
    val mimeType: String,
    val sizeBytes: Long,
    val sha256: String,
    val immutable: Boolean,
    val createdAtEpochMillis: Long
)

@Entity(
    tableName = "screen_snapshots",
    foreignKeys = [
        ForeignKey(
            entity = WorkspaceEntity::class,
            parentColumns = ["workspaceId"],
            childColumns = ["workspaceId"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = AssetMetadataEntity::class,
            parentColumns = ["assetId"],
            childColumns = ["assetId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index(value = ["workspaceId"]),
        Index(value = ["assetId"])
    ]
)
data class ScreenSnapshotEntity(
    @PrimaryKey val snapshotId: String,
    val workspaceId: String,
    val assetId: String,
    val widthPx: Int,
    val heightPx: Int,
    val densityDpi: Int,
    val orientation: String,
    val coordinateSpace: String,
    val packageName: String?,
    val capturedAtEpochMillis: Long
)

@Entity(
    tableName = "builds",
    foreignKeys = [
        ForeignKey(
            entity = WorkspaceEntity::class,
            parentColumns = ["workspaceId"],
            childColumns = ["workspaceId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index(value = ["workspaceId"])
    ]
)
data class BuildDocumentEntity(
    @PrimaryKey val buildId: String,
    val workspaceId: String,
    val name: String,
    val currentRevisionId: String?,
    val latestSnapshotId: String?,
    val createdAtEpochMillis: Long,
    val updatedAtEpochMillis: Long
)

@Entity(
    tableName = "build_revisions",
    foreignKeys = [
        ForeignKey(
            entity = BuildDocumentEntity::class,
            parentColumns = ["buildId"],
            childColumns = ["buildId"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = WorkspaceEntity::class,
            parentColumns = ["workspaceId"],
            childColumns = ["workspaceId"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = ScreenSnapshotEntity::class,
            parentColumns = ["snapshotId"],
            childColumns = ["snapshotId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index(value = ["buildId"]),
        Index(value = ["workspaceId"]),
        Index(value = ["snapshotId"]),
        Index(value = ["buildId", "revisionNumber"], unique = true)
    ]
)
data class BuildRevisionEntity(
    @PrimaryKey val revisionId: String,
    val buildId: String,
    val workspaceId: String,
    val revisionNumber: Int,
    val snapshotId: String,
    val analysisSummaryJson: String?,
    val annotationsJson: String?,
    val createdAtEpochMillis: Long
)

@Entity(
    tableName = "ui_nodes",
    foreignKeys = [
        ForeignKey(
            entity = BuildRevisionEntity::class,
            parentColumns = ["revisionId"],
            childColumns = ["screenRevisionId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["screenRevisionId"])
    ]
)
data class UiNodeEntity(
    @PrimaryKey val nodeId: String,
    val screenRevisionId: String,
    val boundsLeft: Int,
    val boundsTop: Int,
    val boundsRight: Int,
    val boundsBottom: Int,
    val label: String,
    val role: String,
    val className: String?,
    val packageName: String?,
    val source: String,
    val confidence: Float?,
    val isEditable: Boolean
)

@Entity(
    tableName = "node_transitions",
    foreignKeys = [
        ForeignKey(
            entity = BuildRevisionEntity::class,
            parentColumns = ["revisionId"],
            childColumns = ["buildRevisionId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = UiNodeEntity::class,
            parentColumns = ["nodeId"],
            childColumns = ["sourceNodeId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["buildRevisionId"]),
        Index(value = ["sourceNodeId"])
    ]
)
data class NodeTransitionEntity(
    @PrimaryKey val transitionId: String,
    val buildRevisionId: String,
    val sourceNodeId: String,
    val actionType: String,
    val actionSpecJson: String,
    val targetHint: String?,
    val createdAtEpochMillis: Long
)

@Entity(
    tableName = "flows",
    foreignKeys = [
        ForeignKey(
            entity = WorkspaceEntity::class,
            parentColumns = ["workspaceId"],
            childColumns = ["workspaceId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index(value = ["workspaceId"])
    ]
)
data class FlowDocumentEntity(
    @PrimaryKey val flowId: String,
    val workspaceId: String,
    val name: String,
    val revisionNumber: Int,
    val startScreenId: String?,
    val createdAtEpochMillis: Long,
    val updatedAtEpochMillis: Long
)

@Entity(
    tableName = "flow_screens",
    foreignKeys = [
        ForeignKey(
            entity = FlowDocumentEntity::class,
            parentColumns = ["flowId"],
            childColumns = ["flowId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = BuildRevisionEntity::class,
            parentColumns = ["revisionId"],
            childColumns = ["buildRevisionId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index(value = ["flowId"]),
        Index(value = ["buildRevisionId"])
    ]
)
data class FlowScreenEntity(
    @PrimaryKey val flowScreenId: String,
    val flowId: String,
    val buildRevisionId: String,
    val label: String,
    val positionX: Float,
    val positionY: Float
)

@Entity(
    tableName = "flow_edges",
    foreignKeys = [
        ForeignKey(
            entity = FlowDocumentEntity::class,
            parentColumns = ["flowId"],
            childColumns = ["flowId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = FlowScreenEntity::class,
            parentColumns = ["flowScreenId"],
            childColumns = ["sourceFlowScreenId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = FlowScreenEntity::class,
            parentColumns = ["flowScreenId"],
            childColumns = ["targetFlowScreenId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = NodeTransitionEntity::class,
            parentColumns = ["transitionId"],
            childColumns = ["nodeTransitionId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index(value = ["flowId"]),
        Index(value = ["sourceFlowScreenId"]),
        Index(value = ["targetFlowScreenId"]),
        Index(value = ["nodeTransitionId"])
    ]
)
data class FlowEdgeEntity(
    @PrimaryKey val flowEdgeId: String,
    val flowId: String,
    val sourceFlowScreenId: String,
    val targetFlowScreenId: String,
    val nodeTransitionId: String?,
    val label: String
)

@Entity(
    tableName = "templates",
    foreignKeys = [
        ForeignKey(
            entity = WorkspaceEntity::class,
            parentColumns = ["workspaceId"],
            childColumns = ["workspaceId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index(value = ["workspaceId"])
    ]
)
data class TemplateDocumentEntity(
    @PrimaryKey val templateId: String,
    val workspaceId: String,
    val name: String,
    val description: String,
    val revisionNumber: Int,
    val createdAtEpochMillis: Long,
    val updatedAtEpochMillis: Long
)

@Entity(
    tableName = "template_steps",
    foreignKeys = [
        ForeignKey(
            entity = TemplateDocumentEntity::class,
            parentColumns = ["templateId"],
            childColumns = ["templateId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["templateId"]),
        Index(value = ["templateId", "sequenceOrder"], unique = true)
    ]
)
data class TemplateStepEntity(
    @PrimaryKey val stepId: String,
    val templateId: String,
    val sequenceOrder: Int,
    val stepType: String,
    val analysisMethod: String,
    val targetSelectorJson: String,
    val actionSpecJson: String,
    val expectedResultJson: String?,
    val timeoutMillis: Long,
    val retryPolicyJson: String?,
    val onFailureAction: String
)

@Entity(
    tableName = "execution_sessions",
    foreignKeys = [
        ForeignKey(
            entity = WorkspaceEntity::class,
            parentColumns = ["workspaceId"],
            childColumns = ["workspaceId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index(value = ["workspaceId"]),
        Index(value = ["status"])
    ]
)
data class ExecutionSessionEntity(
    @PrimaryKey val sessionId: String,
    val workspaceId: String,
    val mode: String,
    val status: String,
    val flowId: String?,
    val templateId: String?,
    val targetPackageName: String?,
    val checkpointJson: String?,
    val startedAtEpochMillis: Long,
    val updatedAtEpochMillis: Long,
    val finishedAtEpochMillis: Long?
)

@Entity(
    tableName = "action_records",
    foreignKeys = [
        ForeignKey(
            entity = WorkspaceEntity::class,
            parentColumns = ["workspaceId"],
            childColumns = ["workspaceId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index(value = ["workspaceId"]),
        Index(value = ["sessionId"]),
        Index(value = ["buildId"]),
        Index(value = ["flowId"]),
        Index(value = ["sequence"])
    ]
)
data class ActionRecordEntity(
    @PrimaryKey val actionId: String,
    val sequence: Int,
    val workspaceId: String,
    val buildId: String?,
    val flowId: String?,
    val sessionId: String?,
    val nodeId: String?,
    val actionType: String,
    val actionSpecJson: String,
    val beforeSnapshotId: String?,
    val afterSnapshotId: String?,
    val beforeLeft: Int?,
    val beforeTop: Int?,
    val beforeRight: Int?,
    val beforeBottom: Int?,
    val afterLeft: Int?,
    val afterTop: Int?,
    val afterRight: Int?,
    val afterBottom: Int?,
    val overlayGeometryJson: String?,
    val analysisMethod: String?,
    val metadataJson: String?,
    val resultSummary: String?,
    val status: String,
    val schemaVersion: Int,
    val timestampEpochMillis: Long
)
