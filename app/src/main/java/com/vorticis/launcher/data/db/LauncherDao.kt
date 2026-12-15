package com.vorticis.launcher.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface LauncherDao {

    @Query("SELECT * FROM app_overrides")
    fun observeAppOverrides(): Flow<List<AppOverrideEntity>>

    @Query("SELECT * FROM app_overrides")
    suspend fun getAllAppOverrides(): List<AppOverrideEntity>

    @Query("SELECT * FROM app_overrides WHERE componentKey = :componentKey LIMIT 1")
    suspend fun getAppOverride(componentKey: String): AppOverrideEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAppOverride(entity: AppOverrideEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAllAppOverrides(entities: List<AppOverrideEntity>)

    @Query("DELETE FROM app_overrides")
    suspend fun clearAllAppOverrides()

    @Query("SELECT * FROM folders ORDER BY customOrder ASC, name ASC")
    fun observeFolders(): Flow<List<FolderEntity>>

    @Query("SELECT * FROM folders ORDER BY customOrder ASC, name ASC")
    suspend fun getAllFolders(): List<FolderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFolder(folder: FolderEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAllFolders(folders: List<FolderEntity>)

    @Query("DELETE FROM folders WHERE id = :folderId")
    suspend fun deleteFolderById(folderId: Long)

    @Query("UPDATE app_overrides SET folderId = NULL WHERE folderId = :folderId")
    suspend fun detachAppsFromFolder(folderId: Long)

    @Transaction
    suspend fun removeFolderAndDetachApps(folderId: Long) {
        detachAppsFromFolder(folderId)
        deleteFolderById(folderId)
    }

    @Query("DELETE FROM folders")
    suspend fun clearAllFolders()

    @Query("SELECT * FROM home_widgets ORDER BY sortOrder ASC")
    fun observeWidgets(): Flow<List<HomeWidgetEntity>>

    @Query("SELECT * FROM home_widgets ORDER BY sortOrder ASC")
    suspend fun getAllWidgets(): List<HomeWidgetEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWidget(widget: HomeWidgetEntity)

    @Query("DELETE FROM home_widgets WHERE appWidgetId = :appWidgetId")
    suspend fun deleteWidget(appWidgetId: Int)

    @Query("DELETE FROM home_widgets")
    suspend fun clearAllWidgets()

    @Transaction
    suspend fun replaceBackupData(
        folders: List<FolderEntity>,
        overrides: List<AppOverrideEntity>
    ) {
        clearAllAppOverrides()
        clearAllFolders()
        upsertAllFolders(folders)
        upsertAllAppOverrides(overrides)
    }
}
