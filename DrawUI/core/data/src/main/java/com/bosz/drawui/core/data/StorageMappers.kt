package com.bosz.drawui.core.data

import com.bosz.drawui.core.database.ActionRecordEntity
import com.bosz.drawui.core.database.AssetMetadataEntity
import com.bosz.drawui.core.database.BuildDocumentEntity
import com.bosz.drawui.core.database.BuildRevisionEntity
import com.bosz.drawui.core.database.ExecutionSessionEntity
import com.bosz.drawui.core.database.FlowDocumentEntity
import com.bosz.drawui.core.database.FlowEdgeEntity
import com.bosz.drawui.core.database.FlowScreenEntity
import com.bosz.drawui.core.database.NodeTransitionEntity
import com.bosz.drawui.core.database.ScreenSnapshotEntity
import com.bosz.drawui.core.database.TemplateDocumentEntity
import com.bosz.drawui.core.database.TemplateStepEntity
import com.bosz.drawui.core.database.UiNodeEntity
import com.bosz.drawui.core.database.WorkspaceEntity
import com.bosz.drawui.core.datastore.StoredPreferences
import com.bosz.drawui.core.model.ActionRecord
import com.bosz.drawui.core.model.ActionStatus
import com.bosz.drawui.core.model.AppSettings
import com.bosz.drawui.core.model.AssetCategory
import com.bosz.drawui.core.model.AssetMetadata
import com.bosz.drawui.core.model.BuildDocument
import com.bosz.drawui.core.model.BuildRevision
import com.bosz.drawui.core.model.ExecutionSession
import com.bosz.drawui.core.model.FlowDocument
import com.bosz.drawui.core.model.FlowEdge
import com.bosz.drawui.core.model.FlowScreen
import com.bosz.drawui.core.model.NodeBounds
import com.bosz.drawui.core.model.NodeRole
import com.bosz.drawui.core.model.NodeSource
import com.bosz.drawui.core.model.NodeTransition
import com.bosz.drawui.core.model.ScreenGeometry
import com.bosz.drawui.core.model.ScreenSnapshot
import com.bosz.drawui.core.model.SessionMode
import com.bosz.drawui.core.model.SessionStatus
import com.bosz.drawui.core.model.TemplateDocument
import com.bosz.drawui.core.model.TemplateStep
import com.bosz.drawui.core.model.UiNode
import com.bosz.drawui.core.model.Workspace

private inline fun <reified E : Enum<E>> safeEnumValueOf(raw: String, fallback: E): E =
    enumValues<E>().firstOrNull { it.name == raw } ?: fallback

internal fun WorkspaceEntity.toDomain(): Workspace = Workspace(
    workspaceId = workspaceId,
    name = name,
    targetPackageName = targetPackageName,
    createdAtEpochMillis = createdAtEpochMillis,
    updatedAtEpochMillis = updatedAtEpochMillis
)

internal fun Workspace.toEntity(): WorkspaceEntity = WorkspaceEntity(
    workspaceId = workspaceId,
    name = name,
    targetPackageName = targetPackageName,
    createdAtEpochMillis = createdAtEpochMillis,
    updatedAtEpochMillis = updatedAtEpochMillis
)

internal fun AssetMetadataEntity.toDomain(): AssetMetadata = AssetMetadata(
    assetId = assetId,
    workspaceId = workspaceId,
    category = safeEnumValueOf(category, AssetCategory.SNAPSHOTS),
    relativePath = relativePath,
    mimeType = mimeType,
    sizeBytes = sizeBytes,
    sha256 = sha256,
    immutable = immutable,
    createdAtEpochMillis = createdAtEpochMillis
)

internal fun AssetMetadata.toEntity(): AssetMetadataEntity = AssetMetadataEntity(
    assetId = assetId,
    workspaceId = workspaceId,
    category = category.name,
    relativePath = relativePath,
    mimeType = mimeType,
    sizeBytes = sizeBytes,
    sha256 = sha256,
    immutable = immutable,
    createdAtEpochMillis = createdAtEpochMillis
)

internal fun ScreenSnapshotEntity.toDomain(): ScreenSnapshot = ScreenSnapshot(
    snapshotId = snapshotId,
    workspaceId = workspaceId,
    assetId = assetId,
    geometry = ScreenGeometry(
        widthPx = widthPx,
        heightPx = heightPx,
        densityDpi = densityDpi,
        orientation = orientation,
        coordinateSpace = coordinateSpace
    ),
    packageName = packageName,
    capturedAtEpochMillis = capturedAtEpochMillis
)

internal fun ScreenSnapshot.toEntity(): ScreenSnapshotEntity = ScreenSnapshotEntity(
    snapshotId = snapshotId,
    workspaceId = workspaceId,
    assetId = assetId,
    widthPx = geometry.widthPx,
    heightPx = geometry.heightPx,
    densityDpi = geometry.densityDpi,
    orientation = geometry.orientation,
    coordinateSpace = geometry.coordinateSpace,
    packageName = packageName,
    capturedAtEpochMillis = capturedAtEpochMillis
)

internal fun BuildDocumentEntity.toDomain(): BuildDocument = BuildDocument(
    buildId = buildId,
    workspaceId = workspaceId,
    name = name,
    currentRevisionId = currentRevisionId,
    latestSnapshotId = latestSnapshotId,
    createdAtEpochMillis = createdAtEpochMillis,
    updatedAtEpochMillis = updatedAtEpochMillis
)

internal fun BuildDocument.toEntity(): BuildDocumentEntity = BuildDocumentEntity(
    buildId = buildId,
    workspaceId = workspaceId,
    name = name,
    currentRevisionId = currentRevisionId,
    latestSnapshotId = latestSnapshotId,
    createdAtEpochMillis = createdAtEpochMillis,
    updatedAtEpochMillis = updatedAtEpochMillis
)

internal fun BuildRevisionEntity.toDomain(): BuildRevision = BuildRevision(
    revisionId = revisionId,
    buildId = buildId,
    workspaceId = workspaceId,
    revisionNumber = revisionNumber,
    snapshotId = snapshotId,
    analysisSummaryJson = analysisSummaryJson,
    annotationsJson = annotationsJson,
    createdAtEpochMillis = createdAtEpochMillis
)

internal fun BuildRevision.toEntity(): BuildRevisionEntity = BuildRevisionEntity(
    revisionId = revisionId,
    buildId = buildId,
    workspaceId = workspaceId,
    revisionNumber = revisionNumber,
    snapshotId = snapshotId,
    analysisSummaryJson = analysisSummaryJson,
    annotationsJson = annotationsJson,
    createdAtEpochMillis = createdAtEpochMillis
)

internal fun UiNodeEntity.toDomain(): UiNode = UiNode(
    nodeId = nodeId,
    screenRevisionId = screenRevisionId,
    bounds = NodeBounds(
        left = boundsLeft,
        top = boundsTop,
        right = boundsRight,
        bottom = boundsBottom
    ),
    label = label,
    role = safeEnumValueOf(role, NodeRole.UNKNOWN),
    className = className,
    packageName = packageName,
    source = safeEnumValueOf(source, NodeSource.MANUAL),
    confidence = confidence,
    isEditable = isEditable
)

internal fun UiNode.toEntity(): UiNodeEntity = UiNodeEntity(
    nodeId = nodeId,
    screenRevisionId = screenRevisionId,
    boundsLeft = bounds.left,
    boundsTop = bounds.top,
    boundsRight = bounds.right,
    boundsBottom = bounds.bottom,
    label = label,
    role = role.name,
    className = className,
    packageName = packageName,
    source = source.name,
    confidence = confidence,
    isEditable = isEditable
)

internal fun NodeTransitionEntity.toDomain(): NodeTransition = NodeTransition(
    transitionId = transitionId,
    buildRevisionId = buildRevisionId,
    sourceNodeId = sourceNodeId,
    actionType = actionType,
    actionSpecJson = actionSpecJson,
    targetHint = targetHint,
    createdAtEpochMillis = createdAtEpochMillis
)

internal fun NodeTransition.toEntity(): NodeTransitionEntity = NodeTransitionEntity(
    transitionId = transitionId,
    buildRevisionId = buildRevisionId,
    sourceNodeId = sourceNodeId,
    actionType = actionType,
    actionSpecJson = actionSpecJson,
    targetHint = targetHint,
    createdAtEpochMillis = createdAtEpochMillis
)

internal fun FlowDocumentEntity.toDomain(): FlowDocument = FlowDocument(
    flowId = flowId,
    workspaceId = workspaceId,
    name = name,
    revisionNumber = revisionNumber,
    startScreenId = startScreenId,
    createdAtEpochMillis = createdAtEpochMillis,
    updatedAtEpochMillis = updatedAtEpochMillis
)

internal fun FlowDocument.toEntity(): FlowDocumentEntity = FlowDocumentEntity(
    flowId = flowId,
    workspaceId = workspaceId,
    name = name,
    revisionNumber = revisionNumber,
    startScreenId = startScreenId,
    createdAtEpochMillis = createdAtEpochMillis,
    updatedAtEpochMillis = updatedAtEpochMillis
)

internal fun FlowScreenEntity.toDomain(): FlowScreen = FlowScreen(
    flowScreenId = flowScreenId,
    flowId = flowId,
    buildRevisionId = buildRevisionId,
    label = label,
    positionX = positionX,
    positionY = positionY
)

internal fun FlowScreen.toEntity(): FlowScreenEntity = FlowScreenEntity(
    flowScreenId = flowScreenId,
    flowId = flowId,
    buildRevisionId = buildRevisionId,
    label = label,
    positionX = positionX,
    positionY = positionY
)

internal fun FlowEdgeEntity.toDomain(): FlowEdge = FlowEdge(
    flowEdgeId = flowEdgeId,
    flowId = flowId,
    sourceFlowScreenId = sourceFlowScreenId,
    targetFlowScreenId = targetFlowScreenId,
    nodeTransitionId = nodeTransitionId,
    label = label
)

internal fun FlowEdge.toEntity(): FlowEdgeEntity = FlowEdgeEntity(
    flowEdgeId = flowEdgeId,
    flowId = flowId,
    sourceFlowScreenId = sourceFlowScreenId,
    targetFlowScreenId = targetFlowScreenId,
    nodeTransitionId = nodeTransitionId,
    label = label
)

internal fun TemplateDocumentEntity.toDomain(): TemplateDocument = TemplateDocument(
    templateId = templateId,
    workspaceId = workspaceId,
    name = name,
    description = description,
    revisionNumber = revisionNumber,
    createdAtEpochMillis = createdAtEpochMillis,
    updatedAtEpochMillis = updatedAtEpochMillis
)

internal fun TemplateDocument.toEntity(): TemplateDocumentEntity = TemplateDocumentEntity(
    templateId = templateId,
    workspaceId = workspaceId,
    name = name,
    description = description,
    revisionNumber = revisionNumber,
    createdAtEpochMillis = createdAtEpochMillis,
    updatedAtEpochMillis = updatedAtEpochMillis
)

internal fun TemplateStepEntity.toDomain(): TemplateStep = TemplateStep(
    stepId = stepId,
    templateId = templateId,
    sequenceOrder = sequenceOrder,
    stepType = stepType,
    analysisMethod = analysisMethod,
    targetSelectorJson = targetSelectorJson,
    actionSpecJson = actionSpecJson,
    expectedResultJson = expectedResultJson,
    timeoutMillis = timeoutMillis,
    retryPolicyJson = retryPolicyJson,
    onFailureAction = onFailureAction
)

internal fun TemplateStep.toEntity(): TemplateStepEntity = TemplateStepEntity(
    stepId = stepId,
    templateId = templateId,
    sequenceOrder = sequenceOrder,
    stepType = stepType,
    analysisMethod = analysisMethod,
    targetSelectorJson = targetSelectorJson,
    actionSpecJson = actionSpecJson,
    expectedResultJson = expectedResultJson,
    timeoutMillis = timeoutMillis,
    retryPolicyJson = retryPolicyJson,
    onFailureAction = onFailureAction
)

internal fun ExecutionSessionEntity.toDomain(): ExecutionSession = ExecutionSession(
    sessionId = sessionId,
    workspaceId = workspaceId,
    mode = safeEnumValueOf(mode, SessionMode.OFFLINE),
    status = safeEnumValueOf(status, SessionStatus.IDLE),
    flowId = flowId,
    templateId = templateId,
    targetPackageName = targetPackageName,
    checkpointJson = checkpointJson,
    startedAtEpochMillis = startedAtEpochMillis,
    updatedAtEpochMillis = updatedAtEpochMillis,
    finishedAtEpochMillis = finishedAtEpochMillis
)

internal fun ExecutionSession.toEntity(): ExecutionSessionEntity = ExecutionSessionEntity(
    sessionId = sessionId,
    workspaceId = workspaceId,
    mode = mode.name,
    status = status.name,
    flowId = flowId,
    templateId = templateId,
    targetPackageName = targetPackageName,
    checkpointJson = checkpointJson,
    startedAtEpochMillis = startedAtEpochMillis,
    updatedAtEpochMillis = updatedAtEpochMillis,
    finishedAtEpochMillis = finishedAtEpochMillis
)

internal fun ActionRecordEntity.toDomain(): ActionRecord {
    val bLeft = beforeLeft
    val bTop = beforeTop
    val bRight = beforeRight
    val bBottom = beforeBottom
    val aLeft = afterLeft
    val aTop = afterTop
    val aRight = afterRight
    val aBottom = afterBottom
    return ActionRecord(
        actionId = actionId,
        sequence = sequence,
        workspaceId = workspaceId,
        buildId = buildId,
        flowId = flowId,
        sessionId = sessionId,
        nodeId = nodeId,
        actionType = actionType,
        actionSpecJson = actionSpecJson,
        beforeSnapshotId = beforeSnapshotId,
        afterSnapshotId = afterSnapshotId,
        beforeBounds = if (bLeft != null && bTop != null && bRight != null && bBottom != null) {
            NodeBounds(bLeft, bTop, bRight, bBottom)
        } else null,
        afterBounds = if (aLeft != null && aTop != null && aRight != null && aBottom != null) {
            NodeBounds(aLeft, aTop, aRight, aBottom)
        } else null,
        overlayGeometryJson = overlayGeometryJson,
        analysisMethod = analysisMethod,
        metadataJson = metadataJson,
        resultSummary = resultSummary,
        status = safeEnumValueOf(status, ActionStatus.PENDING),
        schemaVersion = schemaVersion,
        timestampEpochMillis = timestampEpochMillis
    )
}

internal fun ActionRecord.toEntity(): ActionRecordEntity = ActionRecordEntity(
    actionId = actionId,
    sequence = sequence,
    workspaceId = workspaceId,
    buildId = buildId,
    flowId = flowId,
    sessionId = sessionId,
    nodeId = nodeId,
    actionType = actionType,
    actionSpecJson = actionSpecJson,
    beforeSnapshotId = beforeSnapshotId,
    afterSnapshotId = afterSnapshotId,
    beforeLeft = beforeBounds?.left,
    beforeTop = beforeBounds?.top,
    beforeRight = beforeBounds?.right,
    beforeBottom = beforeBounds?.bottom,
    afterLeft = afterBounds?.left,
    afterTop = afterBounds?.top,
    afterRight = afterBounds?.right,
    afterBottom = afterBounds?.bottom,
    overlayGeometryJson = overlayGeometryJson,
    analysisMethod = analysisMethod,
    metadataJson = metadataJson,
    resultSummary = resultSummary,
    status = status.name,
    schemaVersion = schemaVersion,
    timestampEpochMillis = timestampEpochMillis
)

internal fun StoredPreferences.toDomain(): AppSettings = AppSettings(
    activeWorkspaceId = activeWorkspaceId,
    selectedTargetPackage = selectedTargetPackage,
    defaultAnalysisMethod = defaultAnalysisMethod,
    preserveImmutableSnapshots = preserveImmutableSnapshots
)
