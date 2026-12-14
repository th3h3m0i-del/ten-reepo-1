package com.bosz.drawui.core.data

import android.content.Context
import com.bosz.drawui.core.common.AppClock
import com.bosz.drawui.core.common.DefaultDispatcherProvider
import com.bosz.drawui.core.common.DispatcherProvider
import com.bosz.drawui.core.common.IdGenerator
import com.bosz.drawui.core.common.SystemAppClock
import com.bosz.drawui.core.common.UuidIdGenerator
import com.bosz.drawui.core.database.DrawUiDatabase
import com.bosz.drawui.core.datastore.DrawUiPreferencesStore
import com.bosz.drawui.core.domain.AssetRepository
import com.bosz.drawui.core.domain.AuditWorkspaceStorageUseCase
import com.bosz.drawui.core.domain.GetBuildDetailUseCase
import com.bosz.drawui.core.domain.LoadSnapshotImageUseCase
import com.bosz.drawui.core.domain.ObserveActiveWorkspaceBuildsUseCase
import com.bosz.drawui.core.domain.SaveBuildRevisionUseCase
import com.bosz.drawui.core.domain.SetSelectedTargetPackageUseCase
import com.bosz.drawui.core.domain.BuildRepository
import com.bosz.drawui.core.domain.CreateBuildSnapshotUseCase
import com.bosz.drawui.core.domain.EnsureActiveWorkspaceUseCase
import com.bosz.drawui.core.domain.FlowRepository
import com.bosz.drawui.core.domain.ObserveWorkspaceOverviewUseCase
import com.bosz.drawui.core.domain.RecoverInterruptedSessionsUseCase
import com.bosz.drawui.core.domain.SessionRepository
import com.bosz.drawui.core.domain.SettingsRepository
import com.bosz.drawui.core.domain.TemplateRepository
import com.bosz.drawui.core.domain.WorkspaceRepository
import com.bosz.drawui.core.filesystem.LocalAssetFileStore

class DrawUiStorageContainer(
    val database: DrawUiDatabase,
    val preferencesStore: DrawUiPreferencesStore,
    val fileStore: LocalAssetFileStore,
    val idGenerator: IdGenerator = UuidIdGenerator(),
    val clock: AppClock = SystemAppClock(),
    val dispatchers: DispatcherProvider = DefaultDispatcherProvider()
) {
    val workspaceRepository: WorkspaceRepository =
        RoomWorkspaceRepository(database, fileStore)

    val assetRepository: AssetRepository =
        RoomAssetRepository(database, fileStore, idGenerator, clock)

    val buildRepository: BuildRepository =
        RoomBuildRepository(database, fileStore, idGenerator, clock)

    val flowRepository: FlowRepository =
        RoomFlowRepository(database)

    val templateRepository: TemplateRepository =
        RoomTemplateRepository(database)

    val sessionRepository: SessionRepository =
        RoomSessionRepository(database)

    val settingsRepository: SettingsRepository =
        DataStoreSettingsRepository(preferencesStore)

    val ensureActiveWorkspaceUseCase: EnsureActiveWorkspaceUseCase =
        EnsureActiveWorkspaceUseCase(
            workspaceRepository = workspaceRepository,
            settingsRepository = settingsRepository,
            idGenerator = idGenerator,
            clock = clock
        )

    val recoverInterruptedSessionsUseCase: RecoverInterruptedSessionsUseCase =
        RecoverInterruptedSessionsUseCase(
            sessionRepository = sessionRepository,
            clock = clock
        )

    val observeWorkspaceOverviewUseCase: ObserveWorkspaceOverviewUseCase =
        ObserveWorkspaceOverviewUseCase(
            workspaceRepository = workspaceRepository,
            settingsRepository = settingsRepository
        )

    val createBuildSnapshotUseCase: CreateBuildSnapshotUseCase =
        CreateBuildSnapshotUseCase(buildRepository)

    val auditWorkspaceStorageUseCase: AuditWorkspaceStorageUseCase =
        AuditWorkspaceStorageUseCase(assetRepository)

    val setSelectedTargetPackageUseCase: SetSelectedTargetPackageUseCase =
        SetSelectedTargetPackageUseCase(
            settingsRepository = settingsRepository,
            workspaceRepository = workspaceRepository,
            clock = clock
        )

    val observeActiveWorkspaceBuildsUseCase: ObserveActiveWorkspaceBuildsUseCase =
        ObserveActiveWorkspaceBuildsUseCase(
            settingsRepository = settingsRepository,
            buildRepository = buildRepository
        )

    val getBuildDetailUseCase: GetBuildDetailUseCase =
        GetBuildDetailUseCase(
            buildRepository = buildRepository,
            assetRepository = assetRepository
        )

    val loadSnapshotImageUseCase: LoadSnapshotImageUseCase =
        LoadSnapshotImageUseCase(assetRepository = assetRepository)

    val saveBuildRevisionUseCase: SaveBuildRevisionUseCase =
        SaveBuildRevisionUseCase(
            buildRepository = buildRepository,
            assetRepository = assetRepository,
            idGenerator = idGenerator,
            clock = clock
        )

    fun close() {
        database.close()
    }

    companion object {
        fun create(
            context: Context,
            dispatchers: DispatcherProvider = DefaultDispatcherProvider()
        ): DrawUiStorageContainer {
            val appContext = context.applicationContext
            val database = DrawUiDatabase.createPersistent(
                context = appContext,
                queryContext = dispatchers.io
            )
            val preferencesStore = DrawUiPreferencesStore.create(appContext)
            val fileStore = LocalAssetFileStore(
                rootFilesDir = appContext.filesDir,
                dispatchers = dispatchers
            )
            return DrawUiStorageContainer(
                database = database,
                preferencesStore = preferencesStore,
                fileStore = fileStore,
                dispatchers = dispatchers
            )
        }
    }
}
