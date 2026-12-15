package com.vorticis.launcher.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "app_overrides")
data class AppOverrideEntity(
    @PrimaryKey val componentKey: String,
    val customLabel: String? = null,
    val isHidden: Boolean = false,
    val isPinnedToHome: Boolean = false,
    val dockPosition: Int? = null,
    val folderId: Long? = null,
    val customOrder: Int = Int.MAX_VALUE,
    val launchCount: Int = 0,
    val animatedEffectName: String = "NONE",
    val customAnimatedUri: String? = null
)

@Serializable
@Entity(tableName = "folders")
data class FolderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val colorArgb: Long = 0xFF1E293B,
    val customOrder: Int = 0
)

@Serializable
@Entity(tableName = "home_widgets")
data class HomeWidgetEntity(
    @PrimaryKey val appWidgetId: Int,
    val providerPackage: String,
    val providerClass: String,
    val label: String,
    val heightDp: Int = 140,
    val sortOrder: Int = 0
)
