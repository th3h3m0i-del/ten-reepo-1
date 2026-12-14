package com.bosz.drawui.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.bosz.drawui.core.domain.ObserveWorkspaceOverviewUseCase
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

class HomeViewModel(
    observeWorkspaceOverview: ObserveWorkspaceOverviewUseCase
) : ViewModel() {

    val uiState: StateFlow<HomeUiState> =
        observeWorkspaceOverview()
            .map { overview ->
                if (overview == null) {
                    HomeUiState()
                } else {
                    HomeUiState(
                        isStorageReady = true,
                        activeWorkspaceName = overview.workspace.name,
                        selectedTargetPackage = overview.settings.selectedTargetPackage
                            ?: overview.workspace.targetPackageName,
                        workspaces = HomeUiState.defaultWorkspaceItems(
                            buildCount = overview.counts.buildCount,
                            flowCount = overview.counts.flowCount,
                            templateCount = overview.counts.templateCount
                        )
                    )
                }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000L),
                initialValue = HomeUiState()
            )

    companion object {
        fun factory(
            observeWorkspaceOverview: ObserveWorkspaceOverviewUseCase
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(HomeViewModel::class.java)) {
                    return HomeViewModel(observeWorkspaceOverview) as T
                }
                throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
            }
        }
    }
}
