package com.bosz.drawui.feature.vault

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.bosz.drawui.core.common.AppResult
import com.bosz.drawui.core.domain.ObserveWorkspaceOverviewUseCase
import com.bosz.drawui.core.domain.SetSelectedTargetPackageUseCase
import com.bosz.drawui.core.model.InstalledAppInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TargetAppPickerUiState(
    val selectedPackage: String? = null,
    val query: String = "",
    val manualPackageInput: String = "",
    val installedApps: List<InstalledAppInfo> = emptyList(),
    val filteredApps: List<InstalledAppInfo> = emptyList(),
    val isLoadingApps: Boolean = true,
    val isSaving: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null
)

private data class PickerLocalState(
    val query: String = "",
    val manualPackageInput: String = "",
    val installedApps: List<InstalledAppInfo> = emptyList(),
    val isLoadingApps: Boolean = true,
    val isSaving: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null
)

class TargetAppPickerViewModel(
    observeWorkspaceOverview: ObserveWorkspaceOverviewUseCase,
    private val setSelectedTargetPackage: SetSelectedTargetPackageUseCase,
    private val loadInstalledApps: suspend () -> List<InstalledAppInfo>
) : ViewModel() {

    private val localState = MutableStateFlow(PickerLocalState())

    val uiState: StateFlow<TargetAppPickerUiState> =
        combine(
            observeWorkspaceOverview(),
            localState
        ) { overview, local ->
            val selected = overview?.settings?.selectedTargetPackage
                ?: overview?.workspace?.targetPackageName
            val q = local.query.trim()
            val filtered = if (q.isEmpty()) {
                local.installedApps
            } else {
                local.installedApps.filter { app ->
                    app.label.contains(q, ignoreCase = true) ||
                        app.packageName.contains(q, ignoreCase = true)
                }
            }
            TargetAppPickerUiState(
                selectedPackage = selected,
                query = local.query,
                manualPackageInput = local.manualPackageInput,
                installedApps = local.installedApps,
                filteredApps = filtered,
                isLoadingApps = local.isLoadingApps,
                isSaving = local.isSaving,
                statusMessage = local.statusMessage,
                errorMessage = local.errorMessage
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = TargetAppPickerUiState()
        )

    init {
        refreshInstalledApps()
    }

    fun refreshInstalledApps() {
        viewModelScope.launch {
            localState.update { it.copy(isLoadingApps = true, errorMessage = null) }
            try {
                val apps = loadInstalledApps()
                localState.update {
                    it.copy(
                        installedApps = apps,
                        isLoadingApps = false
                    )
                }
            } catch (t: Throwable) {
                localState.update {
                    it.copy(
                        isLoadingApps = false,
                        errorMessage = "Could not load installed apps: ${t.message ?: "unknown error"}"
                    )
                }
            }
        }
    }

    fun onQueryChange(value: String) {
        localState.update { it.copy(query = value, errorMessage = null) }
    }

    fun onManualPackageChange(value: String) {
        localState.update { it.copy(manualPackageInput = value, errorMessage = null) }
    }

    fun selectPackage(packageName: String, onSaved: () -> Unit) {
        persistSelection(packageName = packageName, onSaved = onSaved)
    }

    fun saveManualPackage(onSaved: () -> Unit) {
        val raw = localState.value.manualPackageInput.trim()
        if (raw.isEmpty()) {
            localState.update { it.copy(errorMessage = "Enter a package name such as com.example.app") }
            return
        }
        persistSelection(packageName = raw, onSaved = onSaved)
    }

    fun clearSelection() {
        persistSelection(packageName = null, onSaved = {})
    }

    private fun persistSelection(packageName: String?, onSaved: () -> Unit) {
        viewModelScope.launch {
            localState.update { it.copy(isSaving = true, errorMessage = null, statusMessage = null) }
            when (val result = setSelectedTargetPackage(packageName)) {
                is AppResult.Success -> {
                    val saved = result.value
                    localState.update {
                        it.copy(
                            isSaving = false,
                            manualPackageInput = saved ?: "",
                            statusMessage = if (saved == null) {
                                "Target package cleared"
                            } else {
                                "Saved target: $saved"
                            }
                        )
                    }
                    onSaved()
                }
                is AppResult.Failure -> {
                    localState.update {
                        it.copy(
                            isSaving = false,
                            errorMessage = result.error.message
                        )
                    }
                }
            }
        }
    }

    companion object {
        fun factory(
            observeWorkspaceOverview: ObserveWorkspaceOverviewUseCase,
            setSelectedTargetPackage: SetSelectedTargetPackageUseCase,
            loadInstalledApps: suspend () -> List<InstalledAppInfo>
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(TargetAppPickerViewModel::class.java)) {
                    return TargetAppPickerViewModel(
                        observeWorkspaceOverview = observeWorkspaceOverview,
                        setSelectedTargetPackage = setSelectedTargetPackage,
                        loadInstalledApps = loadInstalledApps
                    ) as T
                }
                throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
            }
        }
    }
}
