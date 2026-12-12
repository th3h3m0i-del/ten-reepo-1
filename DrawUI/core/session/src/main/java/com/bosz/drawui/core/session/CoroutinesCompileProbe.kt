package com.bosz.drawui.core.session

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

fun createCoroutinesFlowProbe(): Flow<String> =
    flowOf("drawui-dependency-probe")
