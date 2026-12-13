package com.bosz.drawui.feature.home

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class HomeViewModel : ViewModel() {
    private val mutableUiState = MutableStateFlow(HomeUiState())

    val uiState: StateFlow<HomeUiState> =
        mutableUiState.asStateFlow()
}
