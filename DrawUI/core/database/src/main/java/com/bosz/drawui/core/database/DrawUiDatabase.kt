package com.bosz.drawui.core.database

import android.content.Context
import androidx.room3.Database
import androidx.room3.Room
import androidx.room3.RoomDatabase
import androidx.room3.withReadTransaction
import androidx.room3.withWriteTransaction
import androidx.sqlite.driver.AndroidSQLiteDriver
import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.Dispatchers

@Database(
    entities = [
        WorkspaceEntity::class,
        AssetMetadataEntity::class,
        ScreenSnapshotEntity::class,
        BuildDocumentEntity::class,
        BuildRevisionEntity::class,
        UiNodeEntity::class,
        NodeTransitionEntity::class,
        FlowDocumentEntity::class,
        FlowScreenEntity::class,
        FlowEdgeEntity::class,
        TemplateDocumentEntity::class,
        TemplateStepEntity::class,
        ExecutionSessionEntity::class,
        ActionRecordEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class DrawUiDatabase : RoomDatabase() {
    abstract fun workspaceDao(): WorkspaceDao
    abstract fun assetDao(): AssetDao
    abstract fun buildDao(): BuildDao
    abstract fun flowDao(): FlowDao
    abstract fun templateDao(): TemplateDao
    abstract fun sessionDao(): SessionDao
    abstract fun actionRecordDao(): ActionRecordDao

    suspend fun <R> inWriteTransaction(block: suspend () -> R): R =
        withWriteTransaction {
            block()
        }

    suspend fun <R> inReadTransaction(block: suspend () -> R): R =
        withReadTransaction {
            block()
        }

    companion object {
        const val DEFAULT_DB_NAME: String = "drawui_next.db"

        fun createPersistent(
            context: Context,
            name: String = DEFAULT_DB_NAME,
            queryContext: CoroutineContext = Dispatchers.IO
        ): DrawUiDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                DrawUiDatabase::class.java,
                name
            )
                .setDriver(AndroidSQLiteDriver())
                .setQueryCoroutineContext(queryContext)
                .build()

        fun createInMemory(
            context: Context,
            queryContext: CoroutineContext = Dispatchers.IO
        ): DrawUiDatabase =
            Room.inMemoryDatabaseBuilder(
                context.applicationContext,
                DrawUiDatabase::class.java
            )
                .setDriver(AndroidSQLiteDriver())
                .setQueryCoroutineContext(queryContext)
                .build()
    }
}
