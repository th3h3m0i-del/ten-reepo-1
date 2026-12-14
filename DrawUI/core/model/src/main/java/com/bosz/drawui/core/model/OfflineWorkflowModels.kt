package com.bosz.drawui.core.model

data class InstalledAppInfo(
    val packageName: String,
    val label: String
)

data class BuildDetail(
    val build: BuildDocument,
    val latestRevision: BuildRevision?,
    val snapshot: ScreenSnapshot?,
    val asset: AssetMetadata?,
    val nodes: List<UiNode>,
    val transitions: List<NodeTransition>,
    val activeRevision: BuildRevision? = latestRevision,
    val revisions: List<BuildRevision> = listOfNotNull(latestRevision)
)

data class SavedBuildRevisionResult(
    val revision: BuildRevision,
    val nodes: List<UiNode>,
    val transitions: List<NodeTransition>
)
