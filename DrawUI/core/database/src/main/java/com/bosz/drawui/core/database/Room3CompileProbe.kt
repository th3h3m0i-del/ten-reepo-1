package com.bosz.drawui.core.database

import androidx.room3.Dao
import androidx.room3.Database
import androidx.room3.Entity
import androidx.room3.PrimaryKey
import androidx.room3.Query
import androidx.room3.RoomDatabase
import androidx.sqlite.driver.AndroidSQLiteDriver

@Entity(tableName = "drawui_dependency_probe")
data class DrawUiProbeEntity(
    @PrimaryKey val id: Long,
    val label: String
)

@Dao
interface DrawUiProbeDao {
    @Query("SELECT * FROM drawui_dependency_probe")
    suspend fun loadAll(): List<DrawUiProbeEntity>
}

@Database(
    entities = [DrawUiProbeEntity::class],
    version = 1,
    exportSchema = false
)
abstract class DrawUiProbeDatabase : RoomDatabase() {
    abstract fun probeDao(): DrawUiProbeDao
}

fun createAndroidSQLiteDriverProbe(): AndroidSQLiteDriver =
    AndroidSQLiteDriver()
