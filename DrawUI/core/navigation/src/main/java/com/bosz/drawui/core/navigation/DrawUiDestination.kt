package com.bosz.drawui.core.navigation

import androidx.navigation3.runtime.NavKey

sealed interface DrawUiDestination : NavKey {
    val storageKey: String

    data object Home : DrawUiDestination {
        override val storageKey: String = "home"
    }

    data object TargetAppPicker : DrawUiDestination {
        override val storageKey: String = "target-app-picker"
    }

    data object BuildVault : DrawUiDestination {
        override val storageKey: String = "build-vault"
    }

    data object Flow : DrawUiDestination {
        override val storageKey: String = "flow"
    }

    data object Template : DrawUiDestination {
        override val storageKey: String = "template"
    }

    data object AndroidPermissions : DrawUiDestination {
        override val storageKey: String = "android-permissions"
    }

    companion object {
        fun fromStorageKey(value: String): DrawUiDestination =
            when (value) {
                "home" -> Home
                "target-app-picker" -> TargetAppPicker
                "build-vault" -> BuildVault
                "flow" -> Flow
                "template" -> Template
                "android-permissions" -> AndroidPermissions
                else -> Home
            }
    }
}
