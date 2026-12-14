package com.bosz.drawui.feature.home

enum class HomeWorkspaceKind {
    BUILD,
    FLOW,
    TEMPLATE
}

data class HomeWorkspaceItem(
    val kind: HomeWorkspaceKind,
    val title: String,
    val description: String,
    val badge: String
)

data class HomeUiState(
    val eyebrow: String = "LOCAL-FIRST / ON-DEVICE",
    val title: String = "Your workspace",
    val description: String =
        "Inspect screens, connect flows, and reuse defined steps.",
    val isStorageReady: Boolean = false,
    val activeWorkspaceName: String = "Initializing workspace...",
    val selectedTargetPackage: String? = null,
    val workspaces: List<HomeWorkspaceItem> = defaultWorkspaceItems()
) {
    companion object {
        fun defaultWorkspaceItems(
            buildCount: Int? = null,
            flowCount: Int? = null,
            templateCount: Int? = null
        ): List<HomeWorkspaceItem> = listOf(
            HomeWorkspaceItem(
                kind = HomeWorkspaceKind.BUILD,
                title = "Build",
                description = "Create screen documents and map interface nodes.",
                badge = if (buildCount == null) "SCREEN" else "SCREEN · $buildCount"
            ),
            HomeWorkspaceItem(
                kind = HomeWorkspaceKind.FLOW,
                title = "Flow",
                description = "Connect screens with explicitly selected transitions.",
                badge = if (flowCount == null) "GRAPH" else "GRAPH · $flowCount"
            ),
            HomeWorkspaceItem(
                kind = HomeWorkspaceKind.TEMPLATE,
                title = "Template",
                description = "Reuse defined steps without mutating the source.",
                badge = if (templateCount == null) "REUSE" else "REUSE · $templateCount"
            )
        )
    }
}
