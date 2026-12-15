package com.vorticis.launcher

import android.app.Application
import com.vorticis.launcher.data.backup.BackupManager
import com.vorticis.launcher.data.db.LauncherDatabase
import com.vorticis.launcher.data.iconpack.IconPackManager
import com.vorticis.launcher.data.prefs.LauncherPreferencesRepository
import com.vorticis.launcher.data.repository.AppRepository
import com.vorticis.launcher.update.AppUpdateManager
import com.vorticis.launcher.wallpaper.WallpaperController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class VorticisApp : Application() {

    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val database by lazy { LauncherDatabase.getInstance(this) }
    val preferencesRepository by lazy { LauncherPreferencesRepository(this) }
    val iconPackManager by lazy { IconPackManager(this) }
    val wallpaperController by lazy { WallpaperController(this) }
    val updateManager by lazy { AppUpdateManager(this, applicationScope) }

    val appRepository by lazy {
        AppRepository(
            context = this,
            dao = database.launcherDao(),
            iconPackManager = iconPackManager,
            externalScope = applicationScope
        )
    }

    val backupManager by lazy {
        BackupManager(
            context = this,
            dao = database.launcherDao(),
            prefsRepo = preferencesRepository
        )
    }
}
