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

    data class BuildEditor(
        val buildId: String
    ) : DrawUiDestination {
        override val storageKey: String
            get() = "$BUILD_EDITOR_PREFIX$buildId"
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
        private const val BUILD_EDITOR_PREFIX: String = "build-editor:"

        fun fromStorageKey(value: String): DrawUiDestination {
            if (value.startsWith(BUILD_EDITOR_PREFIX)) {
                val id = value.removePrefix(BUILD_EDITOR_PREFIX).trim()
                return if (id.isNotEmpty()) BuildEditor(id) else Home
            }
            return when (value) {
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
}
