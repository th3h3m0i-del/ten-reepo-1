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
    val workspaces: List<HomeWorkspaceItem> = listOf(
        HomeWorkspaceItem(
            kind = HomeWorkspaceKind.BUILD,
            title = "Build",
            description = "Create screen documents and map interface nodes.",
            badge = "SCREEN"
        ),
        HomeWorkspaceItem(
            kind = HomeWorkspaceKind.FLOW,
            title = "Flow",
            description = "Connect screens with explicitly selected transitions.",
            badge = "GRAPH"
        ),
        HomeWorkspaceItem(
            kind = HomeWorkspaceKind.TEMPLATE,
            title = "Template",
            description = "Reuse defined steps without mutating the source.",
            badge = "REUSE"
        )
    )
)
