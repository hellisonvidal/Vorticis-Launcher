package com.vorticis.launcher

import android.app.Activity
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Intent
import android.os.Bundle
import android.view.HapticFeedbackConstants
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vorticis.launcher.model.AppItem
import com.vorticis.launcher.model.FolderItem
import com.vorticis.launcher.model.GestureAction
import com.vorticis.launcher.model.LauncherSorter
import com.vorticis.launcher.model.SortMode
import com.vorticis.launcher.system.SamsungSystemHelper
import com.vorticis.launcher.ui.LauncherViewModel
import com.vorticis.launcher.ui.components.AppActionBottomSheet
import com.vorticis.launcher.ui.components.AppDrawerOverlay
import com.vorticis.launcher.ui.components.ExpandedFolderModal
import com.vorticis.launcher.ui.components.FolderEditorDialog
import com.vorticis.launcher.ui.components.QuickSearchDialog
import com.vorticis.launcher.ui.components.SamsungSquircleShape
import com.vorticis.launcher.ui.components.WallpaperGalleryDialog
import com.vorticis.launcher.ui.components.WidgetPickerDialog
import com.vorticis.launcher.ui.home.HomeScreenContent
import com.vorticis.launcher.ui.onboarding.OnboardingWizardScreen
import com.vorticis.launcher.ui.settings.LauncherSettingsDialog
import com.vorticis.launcher.ui.settings.SettingsSubPage
import com.vorticis.launcher.ui.theme.VorticisLauncherTheme
import com.vorticis.launcher.update.UpdateUiState
import kotlinx.coroutines.flow.MutableStateFlow

class LauncherActivity : ComponentActivity() {

    private val vorticisApp: VorticisApp
        get() = application as VorticisApp

    private val viewModel: LauncherViewModel by viewModels {
        LauncherViewModel.Factory(vorticisApp)
    }

    private lateinit var appWidgetManager: AppWidgetManager
    private lateinit var appWidgetHost: AppWidgetHost

    private var pendingWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID
    private var pendingWidgetProvider: AppWidgetProviderInfo? = null

    private val externalOpenSettingsRequest = MutableStateFlow(false)

    private val bindWidgetLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val widgetId = pendingWidgetId
        val provider = pendingWidgetProvider
        if (result.resultCode == Activity.RESULT_OK &&
            widgetId != AppWidgetManager.INVALID_APPWIDGET_ID &&
            provider != null
        ) {
            finalizeWidgetBinding(widgetId, provider)
        } else if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            appWidgetHost.deleteAppWidgetId(widgetId)
        }
        pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
        pendingWidgetProvider = null
    }

    private val defaultHomeRoleLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {}

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        appWidgetManager = AppWidgetManager.getInstance(applicationContext)
        appWidgetHost = AppWidgetHost(applicationContext, APP_WIDGET_HOST_ID)

        checkSettingsIntent(intent)

        // Verifica silenciosamente em segundo plano se há atualização nova publicada no GitHub
        vorticisApp.updateManager.checkForUpdates(silentIfUpToDate = true)

        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {}
            }
        )

        setContent {
            VorticisLauncherTheme {
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()
                val updateState by vorticisApp.updateManager.updateState.collectAsStateWithLifecycle()
                val shouldOpenSettingsExternal by externalOpenSettingsRequest.collectAsStateWithLifecycle()
                val view = LocalView.current

                LaunchedEffect(uiState.preferences.refreshRateProfile) {
                    SamsungSystemHelper.applyRefreshRateProfile(
                        activity = this@LauncherActivity,
                        profile = uiState.preferences.refreshRateProfile
                    )
                }

                LaunchedEffect(Unit) {
                    viewModel.toastEvents.collect { msg ->
                        Toast.makeText(this@LauncherActivity, msg, Toast.LENGTH_SHORT).show()
                    }
                }

                var isDrawerOpen by remember { mutableStateOf(false) }
                var isQuickSearchOpen by remember { mutableStateOf(false) }
                var isSettingsOpen by remember { mutableStateOf(false) }
                var initialSettingsSubPage by remember { mutableStateOf<SettingsSubPage?>(null) }
                var isWallpaperGalleryOpen by remember { mutableStateOf(false) }
                var isHomeContextSheetOpen by remember { mutableStateOf(false) }
                var isWidgetPickerOpen by remember { mutableStateOf(false) }
                var widgetEditMode by remember { mutableStateOf(false) }
                var isAmoledSleepActive by remember { mutableStateOf(false) }

                LaunchedEffect(shouldOpenSettingsExternal) {
                    if (shouldOpenSettingsExternal) {
                        initialSettingsSubPage = null
                        isSettingsOpen = true
                        externalOpenSettingsRequest.value = false
                    }
                }

                LaunchedEffect(isAmoledSleepActive) {
                    SamsungSystemHelper.setAmoledSleepOverlay(
                        activity = this@LauncherActivity,
                        active = isAmoledSleepActive
                    )
                }

                var selectedAppForAction by remember { mutableStateOf<AppItem?>(null) }
                var openFolderId by remember { mutableStateOf<Long?>(null) }
                var folderEditorTarget by remember { mutableStateOf<FolderEditorRequest?>(null) }
                var dockSlotPickerTarget by remember { mutableIntStateOf(-1) }

                val exportBackupLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.CreateDocument("application/json")
                ) { uri ->
                    if (uri != null) viewModel.exportBackup(uri)
                }

                val importBackupLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.OpenDocument()
                ) { uri ->
                    if (uri != null) viewModel.importBackup(uri)
                }

                fun requestAddSamsungQuickTile() {
                    SamsungSystemHelper.requestAddQuickSettingsTile(this@LauncherActivity) { msg ->
                        Toast.makeText(this@LauncherActivity, msg, Toast.LENGTH_LONG).show()
                    }
                }

                fun requestSetDefaultHome() {
                    runCatching {
                        defaultHomeRoleLauncher.launch(
                            SamsungSystemHelper.createDefaultHomeRoleIntent(this@LauncherActivity)
                        )
                    }
                }

                if (!uiState.isPreferencesLoaded) {
                    Box(modifier = Modifier.fillMaxSize())
                    return@VorticisLauncherTheme
                }

                if (!uiState.preferences.hasCompletedOnboarding) {
                    OnboardingWizardScreen(
                        preferences = uiState.preferences,
                        isDefaultLauncher = SamsungSystemHelper.isDefaultHomeLauncher(this@LauncherActivity),
                        onUpdatePreferences = { transform -> viewModel.updatePreferences(transform) },
                        onRequestAddQuickTile = { requestAddSamsungQuickTile() },
                        onRequestSetDefaultLauncher = { requestSetDefaultHome() },
                        onFinishOnboarding = {
                            viewModel.updatePreferences { it.copy(hasCompletedOnboarding = true) }
                        }
                    )
                    return@VorticisLauncherTheme
                }

                fun openSettings(subPage: SettingsSubPage? = null) {
                    initialSettingsSubPage = subPage
                    isSettingsOpen = true
                }

                fun performGesture(action: GestureAction) {
                    when (action) {
                        GestureAction.OPEN_APP_DRAWER -> isDrawerOpen = true
                        GestureAction.QUICK_SEARCH -> isQuickSearchOpen = true
                        GestureAction.EXPAND_NOTIFICATIONS -> {
                            SamsungSystemHelper.expandNotificationsPanel(this@LauncherActivity)
                        }
                        GestureAction.EXPAND_QUICK_SETTINGS -> {
                            SamsungSystemHelper.expandQuickSettingsPanel(this@LauncherActivity)
                        }
                        GestureAction.LOCK_SCREEN -> {
                            isAmoledSleepActive = true
                        }
                        GestureAction.OPEN_LAUNCHER_SETTINGS -> openSettings(null)
                        GestureAction.OPEN_WALLPAPER_PICKER -> isWallpaperGalleryOpen = true
                        GestureAction.NONE -> Unit
                    }
                }

                val baseIconDp = (54f * uiState.preferences.iconScale.coerceIn(0.75f, 1.35f)).dp

                Box(modifier = Modifier.fillMaxSize()) {
                    HomeScreenContent(
                        homeEntries = uiState.homeEntries,
                        visibleApps = uiState.visibleApps,
                        dockSlots = uiState.dockSlots,
                        widgets = uiState.widgets,
                        preferences = uiState.preferences,
                        iconSizeDp = baseIconDp,
                        appWidgetHost = appWidgetHost,
                        appWidgetManager = appWidgetManager,
                        widgetEditMode = widgetEditMode,
                        onAppClick = { app -> viewModel.launchApp(app) },
                        onAppLongClick = { app ->
                            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                            selectedAppForAction = app
                        },
                        onFolderClick = { folder -> openFolderId = folder.id },
                        onFolderLongClick = { folder ->
                            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                            if (!uiState.preferences.desktopLocked) {
                                folderEditorTarget = FolderEditorRequest(existingFolder = folder)
                            } else {
                                openFolderId = folder.id
                            }
                        },
                        onEmptyDockSlotClick = { slotIdx -> dockSlotPickerTarget = slotIdx },
                        onOpenSearch = { isQuickSearchOpen = true },
                        onOpenWallpaperGallery = { isWallpaperGalleryOpen = true },
                        onOpenLauncherSettings = { openSettings(null) },
                        onBackgroundLongPress = {
                            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                            isHomeContextSheetOpen = true
                        },
                        onSwipeUpGesture = { performGesture(uiState.preferences.swipeUpAction) },
                        onSwipeDownGesture = { performGesture(uiState.preferences.swipeDownAction) },
                        onDoubleTapGesture = { performGesture(uiState.preferences.doubleTapAction) },
                        onWallpaperParallaxChange = { token, offset, pageCount ->
                            vorticisApp.wallpaperController.updateParallaxOffset(token, offset, pageCount)
                        },
                        onWallpaperTap = { token, x, y ->
                            vorticisApp.wallpaperController.sendTapToWallpaper(token, x, y)
                        },
                        onRemoveBuiltInWidget = { wType ->
                            viewModel.updatePreferences { prefs ->
                                prefs.copy(enabledBuiltInWidgets = prefs.enabledBuiltInWidgets - wType)
                            }
                        },
                        onSaveQuickNote = { newText ->
                            viewModel.updatePreferences { it.copy(quickNoteText = newText) }
                        },
                        onResizeWidget = { id, delta -> viewModel.resizeWidget(id, delta) },
                        onRemoveWidget = { id ->
                            appWidgetHost.deleteAppWidgetId(id)
                            viewModel.removeWidget(id)
                        }
                    )

                    AnimatedVisibility(
                        visible = isDrawerOpen,
                        enter = slideInVertically(
                            animationSpec = tween(175, easing = FastOutSlowInEasing),
                            initialOffsetY = { it / 3 }
                        ) + fadeIn(tween(150)),
                        exit = slideOutVertically(
                            animationSpec = tween(155, easing = FastOutSlowInEasing),
                            targetOffsetY = { it / 3 }
                        ) + fadeOut(tween(130))
                    ) {
                        AppDrawerOverlay(
                            visibleApps = uiState.visibleApps,
                            preferences = uiState.preferences,
                            iconSizeDp = baseIconDp,
                            onClose = { isDrawerOpen = false },
                            onAppClick = { app -> viewModel.launchApp(app) },
                            onAppLongClick = { app ->
                                view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                selectedAppForAction = app
                            },
                            onChangeDrawerSort = { mode ->
                                viewModel.updatePreferences { it.copy(drawerSortMode = mode) }
                            },
                            onOpenSettings = {
                                isDrawerOpen = false
                                openSettings(null)
                            }
                        )
                    }
                }

                if (isWallpaperGalleryOpen) {
                    WallpaperGalleryDialog(
                        currentPreset = uiState.preferences.activeWallpaperPreset,
                        currentSpeed = uiState.preferences.wallpaperSpeed,
                        onDismiss = { isWallpaperGalleryOpen = false },
                        onSelectPreset = { preset ->
                            viewModel.updatePreferences { it.copy(activeWallpaperPreset = preset) }
                        },
                        onSelectSpeed = { spd ->
                            viewModel.updatePreferences { it.copy(wallpaperSpeed = spd) }
                        },
                        onApplyToSystemLockAndHome = {
                            isWallpaperGalleryOpen = false
                            vorticisApp.wallpaperController.openVorticisLiveWallpaperPreview()
                        },
                        onOpenSystemLiveWallpapers = {
                            isWallpaperGalleryOpen = false
                            vorticisApp.wallpaperController.openSystemLiveWallpaperChooser()
                        },
                        onOpenGalleryPicker = {
                            isWallpaperGalleryOpen = false
                            viewModel.updatePreferences {
                                it.copy(activeWallpaperPreset = com.vorticis.launcher.model.LiveWallpaperPreset.SYSTEM_WALLPAPER)
                            }
                            vorticisApp.wallpaperController.openStandardWallpaperPicker()
                        }
                    )
                }

                if (isQuickSearchOpen) {
                    QuickSearchDialog(
                        visibleApps = uiState.visibleApps,
                        preferences = uiState.preferences,
                        iconSizeDp = baseIconDp,
                        onDismiss = { isQuickSearchOpen = false },
                        onAppClick = { app -> viewModel.launchApp(app) },
                        onAppLongClick = { app -> selectedAppForAction = app }
                    )
                }

                val activeOpenFolder = remember(openFolderId, uiState.folders) {
                    openFolderId?.let { id -> uiState.folders.firstOrNull { it.id == id } }
                }
                if (activeOpenFolder != null) {
                    ExpandedFolderModal(
                        folder = activeOpenFolder,
                        preferences = uiState.preferences,
                        iconSizeDp = baseIconDp,
                        onDismiss = { openFolderId = null },
                        onAppClick = { app -> viewModel.launchApp(app) },
                        onAppLongClick = { app -> selectedAppForAction = app },
                        onEditFolderClick = {
                            openFolderId = null
                            folderEditorTarget = FolderEditorRequest(existingFolder = activeOpenFolder)
                        },
                        onDeleteFolderClick = {
                            val id = activeOpenFolder.id
                            openFolderId = null
                            viewModel.deleteFolder(id)
                        }
                    )
                }

                val activeFolderRequest = folderEditorTarget
                if (activeFolderRequest != null) {
                    FolderEditorDialog(
                        existingFolder = activeFolderRequest.existingFolder,
                        allVisibleApps = uiState.visibleApps,
                        preselectedAppKeys = activeFolderRequest.preselectedAppKeys,
                        onDismiss = { folderEditorTarget = null },
                        onSave = { name, colorArgb, selectedKeys ->
                            val existing = activeFolderRequest.existingFolder
                            if (existing == null) {
                                viewModel.createFolder(name, colorArgb, selectedKeys)
                            } else {
                                viewModel.updateFolder(existing.id, name, colorArgb, selectedKeys)
                            }
                            folderEditorTarget = null
                        }
                    )
                }

                val targetApp = selectedAppForAction
                if (targetApp != null) {
                    AppActionBottomSheet(
                        app = targetApp,
                        folders = uiState.folders,
                        preferences = uiState.preferences,
                        onDismiss = { selectedAppForAction = null },
                        onSaveCustomization = { customLabel, effect, customUri ->
                            viewModel.saveAppCustomization(
                                componentKey = targetApp.componentKey,
                                customLabel = customLabel,
                                effect = effect,
                                customAnimatedUri = customUri
                            )
                        },
                        onToggleLabelLineMode = { lineMode ->
                            viewModel.updatePreferences { it.copy(labelLineMode = lineMode) }
                        },
                        onMoveToFolder = { folderId ->
                            viewModel.moveAppToFolder(targetApp.componentKey, folderId)
                        },
                        onCreateNewFolderWithApp = {
                            folderEditorTarget = FolderEditorRequest(
                                existingFolder = null,
                                preselectedAppKeys = setOf(targetApp.componentKey)
                            )
                        },
                        onTogglePinHome = { pinned ->
                            viewModel.setPinnedToHome(targetApp.componentKey, pinned)
                        },
                        onAssignDockSlot = { slot ->
                            viewModel.assignDockSlot(targetApp.componentKey, slot)
                        },
                        onMoveOrderEarlier = {
                            viewModel.shiftHomeEntryOrder("app:${targetApp.componentKey}", -1)
                        },
                        onMoveOrderLater = {
                            viewModel.shiftHomeEntryOrder("app:${targetApp.componentKey}", +1)
                        },
                        onHideApp = {
                            viewModel.setAppHidden(targetApp.componentKey, true)
                        },
                        onOpenAppInfo = {
                            selectedAppForAction = null
                            viewModel.openAppInfo(targetApp.packageName)
                        },
                        onUninstallApp = {
                            viewModel.requestUninstall(targetApp.packageName)
                        }
                    )
                }

                if (isHomeContextSheetOpen) {
                    val hasUpdateAvailable = updateState is UpdateUiState.UpdateAvailable ||
                        updateState is UpdateUiState.ReadyToInstall
                    HomeQuickMenuBottomSheet(
                        isDesktopLocked = uiState.preferences.desktopLocked,
                        hasUpdateAvailable = hasUpdateAvailable,
                        onDismiss = { isHomeContextSheetOpen = false },
                        onOpenWallpaperGallery = {
                            isHomeContextSheetOpen = false
                            isWallpaperGalleryOpen = true
                        },
                        onAddQuickPanelTile = {
                            isHomeContextSheetOpen = false
                            requestAddSamsungQuickTile()
                        },
                        onCreateFolder = {
                            isHomeContextSheetOpen = false
                            folderEditorTarget = FolderEditorRequest(existingFolder = null)
                        },
                        onAddWidget = {
                            isHomeContextSheetOpen = false
                            isWidgetPickerOpen = true
                        },
                        onOpenQuickSearch = {
                            isHomeContextSheetOpen = false
                            isQuickSearchOpen = true
                        },
                        onOpenUpdater = {
                            isHomeContextSheetOpen = false
                            openSettings(SettingsSubPage.UPDATES_AND_BACKUP)
                        },
                        onToggleLock = {
                            val nextLock = !uiState.preferences.desktopLocked
                            viewModel.updatePreferences { it.copy(desktopLocked = nextLock) }
                        },
                        onOpenSettings = {
                            isHomeContextSheetOpen = false
                            openSettings(null)
                        }
                    )
                }

                if (dockSlotPickerTarget >= 0) {
                    DockAppPickerDialog(
                        slotIndex = dockSlotPickerTarget,
                        visibleApps = uiState.visibleApps,
                        onDismiss = { dockSlotPickerTarget = -1 },
                        onSelectApp = { chosen ->
                            viewModel.assignDockSlot(chosen.componentKey, dockSlotPickerTarget)
                            dockSlotPickerTarget = -1
                        }
                    )
                }

                if (isWidgetPickerOpen) {
                    WidgetPickerDialog(
                        appWidgetManager = appWidgetManager,
                        enabledBuiltInWidgets = uiState.preferences.enabledBuiltInWidgets,
                        onToggleBuiltInWidget = { wType, enable ->
                            viewModel.updatePreferences { prefs ->
                                val next = prefs.enabledBuiltInWidgets.toMutableList()
                                if (enable) {
                                    if (!next.contains(wType)) next.add(wType)
                                } else {
                                    next.remove(wType)
                                }
                                prefs.copy(enabledBuiltInWidgets = next)
                            }
                        },
                        onDismiss = { isWidgetPickerOpen = false },
                        onSelectProvider = { providerInfo ->
                            requestBindAppWidget(providerInfo)
                        }
                    )
                }

                if (isSettingsOpen) {
                    LauncherSettingsDialog(
                        preferences = uiState.preferences,
                        hiddenApps = uiState.hiddenApps,
                        installedIconPacks = uiState.installedIconPacks,
                        isDefaultLauncher = SamsungSystemHelper.isDefaultHomeLauncher(this@LauncherActivity),
                        isLiveWallpaperActive = vorticisApp.wallpaperController.isLiveWallpaperActive,
                        activeLiveWallpaperLabel = vorticisApp.wallpaperController.activeLiveWallpaperLabel,
                        updateState = updateState,
                        canInstallPackages = vorticisApp.updateManager.canRequestPackageInstalls(),
                        initialSubPage = initialSettingsSubPage,
                        onDismiss = { isSettingsOpen = false },
                        onUpdatePreferences = { transform -> viewModel.updatePreferences(transform) },
                        onRequestSetDefaultLauncher = { requestSetDefaultHome() },
                        onRequestAddQuickSettingsTile = { requestAddSamsungQuickTile() },
                        onReopenOnboardingWizard = {
                            viewModel.updatePreferences { it.copy(hasCompletedOnboarding = false) }
                        },
                        onOpenWallpaperGallery = { isWallpaperGalleryOpen = true },
                        onOpenSystemLiveWallpaperPicker = {
                            vorticisApp.wallpaperController.openSystemLiveWallpaperChooser()
                        },
                        onOpenStandardWallpaperPicker = {
                            vorticisApp.wallpaperController.openStandardWallpaperPicker()
                        },
                        onOpenCreateFolder = {
                            folderEditorTarget = FolderEditorRequest(existingFolder = null)
                        },
                        onOpenAddWidget = { isWidgetPickerOpen = true },
                        onToggleWidgetEditMode = { widgetEditMode = !widgetEditMode },
                        onUnhideApp = { appItem ->
                            viewModel.setAppHidden(appItem.componentKey, false)
                        },
                        onLaunchHiddenApp = { appItem -> viewModel.launchApp(appItem) },
                        onExportBackupClick = {
                            exportBackupLauncher.launch("vorticis-launcher-backup.json")
                        },
                        onImportBackupClick = {
                            importBackupLauncher.launch(arrayOf("application/json", "*/*"))
                        },
                        onCheckForUpdates = {
                            vorticisApp.updateManager.checkForUpdates(silentIfUpToDate = false)
                        },
                        onDownloadUpdate = { release ->
                            vorticisApp.updateManager.downloadUpdate(release)
                        },
                        onInstallUpdate = { useFallback ->
                            vorticisApp.updateManager.installReadyUpdate(useSystemViewFallback = useFallback)
                        },
                        onOpenInstallPermission = {
                            vorticisApp.updateManager.openInstallUnknownAppsPermissionSettings()
                        },
                        onOpenSamsungSecuritySettings = {
                            vorticisApp.updateManager.openSamsungSecuritySettings()
                        }
                    )
                }

                if (isAmoledSleepActive) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black)
                            .pointerInput(Unit) {
                                detectTapGestures(
                                    onDoubleTap = { isAmoledSleepActive = false },
                                    onLongPress = { isAmoledSleepActive = false }
                                )
                            }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        checkSettingsIntent(intent)
    }

    private fun checkSettingsIntent(intent: Intent?) {
        if (intent == null) return
        val wantsSettings = intent.getBooleanExtra(EXTRA_OPEN_SETTINGS, false) ||
            intent.action == ACTION_OPEN_VORTICIS_SETTINGS ||
            intent.action == "android.service.quicksettings.action.QS_TILE_PREFERENCES"
        if (wantsSettings) {
            externalOpenSettingsRequest.value = true
            intent.removeExtra(EXTRA_OPEN_SETTINGS)
        }
    }

    override fun onStart() {
        super.onStart()
        runCatching { appWidgetHost.startListening() }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshIconPacksAndApps()
        vorticisApp.updateManager.onActivityResumed()
    }

    override fun onStop() {
        super.onStop()
        runCatching { appWidgetHost.stopListening() }
    }

    private fun requestBindAppWidget(providerInfo: AppWidgetProviderInfo) {
        val appWidgetId = appWidgetHost.allocateAppWidgetId()
        val boundImmediately = runCatching {
            appWidgetManager.bindAppWidgetIdIfAllowed(appWidgetId, providerInfo.provider)
        }.getOrDefault(false)

        if (boundImmediately) {
            finalizeWidgetBinding(appWidgetId, providerInfo)
        } else {
            pendingWidgetId = appWidgetId
            pendingWidgetProvider = providerInfo
            val intent = Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, providerInfo.provider)
            }
            bindWidgetLauncher.launch(intent)
        }
    }

    private fun finalizeWidgetBinding(appWidgetId: Int, providerInfo: AppWidgetProviderInfo) {
        val label = providerInfo.loadLabel(packageManager) ?: providerInfo.provider.shortClassName
        val minHeightDp = (providerInfo.minHeight / resources.displayMetrics.density).toInt()
            .coerceIn(110, 260)
        viewModel.saveBoundWidget(
            appWidgetId = appWidgetId,
            providerPackage = providerInfo.provider.packageName,
            providerClass = providerInfo.provider.className,
            label = label,
            defaultHeightDp = minHeightDp
        )
    }

    companion object {
        private const val APP_WIDGET_HOST_ID = 2048
        const val EXTRA_OPEN_SETTINGS = "com.vorticis.launcher.EXTRA_OPEN_SETTINGS"
        const val ACTION_OPEN_VORTICIS_SETTINGS = "com.vorticis.launcher.ACTION_OPEN_SETTINGS"
    }
}

private data class FolderEditorRequest(
    val existingFolder: FolderItem?,
    val preselectedAppKeys: Set<String> = emptySet()
)

/**
 * Menu rápido moderno em grade Bento 2×3 ao segurar o toque na Tela Inicial.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeQuickMenuBottomSheet(
    isDesktopLocked: Boolean,
    hasUpdateAvailable: Boolean,
    onDismiss: () -> Unit,
    onOpenWallpaperGallery: () -> Unit,
    onAddQuickPanelTile: () -> Unit,
    onCreateFolder: () -> Unit,
    onAddWidget: () -> Unit,
    onOpenQuickSearch: () -> Unit,
    onOpenUpdater: () -> Unit,
    onToggleLock: () -> Unit,
    onOpenSettings: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF080D1A),
        contentColor = Color.White
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Vorticis Launcher",
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold
                        )
                    )
                    Text(
                        text = "v${BuildConfig.VERSION_NAME} • Acesso Rápido",
                        color = Color(0xFF64748B),
                        fontSize = 11.5.sp
                    )
                }

                // Pílula direta de Atualização Interna
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (hasUpdateAvailable) Color(0xFFF97316) else Color(0xFF111827)
                        )
                        .border(
                            1.dp,
                            if (hasUpdateAvailable) Color(0xFFFDBA74) else Color.White.copy(alpha = 0.08f),
                            RoundedCornerShape(14.dp)
                        )
                        .clickable(onClick = onOpenUpdater)
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SystemUpdate,
                        contentDescription = null,
                        tint = if (hasUpdateAvailable) Color(0xFF1A0700) else Color(0xFF60A5FA),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (hasUpdateAvailable) "Atualizar!" else "Atualizações",
                        color = if (hasUpdateAvailable) Color(0xFF1A0700) else Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Grade Bento 2x3
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                BentoQuickTile(
                    icon = Icons.Rounded.AutoAwesome,
                    title = "Wallpapers",
                    subtitle = "6 Temas VSYNC",
                    accent = Color(0xFFF97316),
                    onClick = onOpenWallpaperGallery,
                    modifier = Modifier.weight(1f)
                )
                BentoQuickTile(
                    icon = Icons.Rounded.Widgets,
                    title = "Widgets",
                    subtitle = "Vorticis & Sistema",
                    accent = Color(0xFF8B5CF6),
                    enabled = !isDesktopLocked,
                    onClick = onAddWidget,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                BentoQuickTile(
                    icon = Icons.Rounded.CreateNewFolder,
                    title = "Nova Pasta",
                    subtitle = "Agrupar Apps",
                    accent = Color(0xFF10B981),
                    enabled = !isDesktopLocked,
                    onClick = onCreateFolder,
                    modifier = Modifier.weight(1f)
                )
                BentoQuickTile(
                    icon = Icons.Rounded.Search,
                    title = "Busca",
                    subtitle = "Apps & Web",
                    accent = Color(0xFF06B6D4),
                    onClick = onOpenQuickSearch,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                BentoQuickTile(
                    icon = Icons.Rounded.DashboardCustomize,
                    title = "Painel Samsung",
                    subtitle = "+ Botão Rápido",
                    accent = Color(0xFF3B82F6),
                    onClick = onAddQuickPanelTile,
                    modifier = Modifier.weight(1f)
                )
                BentoQuickTile(
                    icon = Icons.Rounded.Tune,
                    title = "Ajustes",
                    subtitle = "Menu Completo",
                    accent = Color(0xFFF59E0B),
                    onClick = onOpenSettings,
                    modifier = Modifier.weight(1f)
                )
            }

            // Barra inferior compacta de Bloqueio da Tela Inicial
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFF111827))
                    .border(1.dp, Color.White.copy(alpha = 0.07f), RoundedCornerShape(18.dp))
                    .clickable(onClick = onToggleLock)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (isDesktopLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                    contentDescription = null,
                    tint = if (isDesktopLocked) Color(0xFFF87171) else Color(0xFF94A3B8),
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Bloquear Tela Inicial",
                        color = Color.White,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = if (isDesktopLocked) "Edições bloqueadas" else "Toque para proteger o layout",
                        color = Color(0xFF64748B),
                        fontSize = 11.sp
                    )
                }
                Switch(checked = isDesktopLocked, onCheckedChange = { onToggleLock() })
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
private fun BentoQuickTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xFF111827).copy(alpha = if (enabled) 1f else 0.45f))
            .border(1.dp, Color.White.copy(alpha = 0.07f), RoundedCornerShape(20.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(SamsungSquircleShape)
                .background(accent.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 13.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                color = Color(0xFF94A3B8),
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DockAppPickerDialog(
    slotIndex: Int,
    visibleApps: List<AppItem>,
    onDismiss: () -> Unit,
    onSelectApp: (AppItem) -> Unit
) {
    var filter by remember { mutableStateOf("") }
    val sorted = remember(visibleApps, filter) {
        val base = LauncherSorter.sortApps(visibleApps, SortMode.ALPHABETICAL_ASC)
        if (filter.isBlank()) base
        else {
            val q = LauncherSorter.normalizeForSearch(filter)
            base.filter { LauncherSorter.normalizeForSearch(it.displayLabel).contains(q) }
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFF080D1A),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 520.dp)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(
                    text = "Escolher App para Dock ${slotIndex + 1}",
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = filter,
                    onValueChange = { filter = it },
                    placeholder = { Text("Filtrar aplicativos...") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(sorted, key = { it.componentKey }) { app ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF111827))
                                .clickable { onSelectApp(app) }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = app.displayLabel,
                                color = Color.White,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}
