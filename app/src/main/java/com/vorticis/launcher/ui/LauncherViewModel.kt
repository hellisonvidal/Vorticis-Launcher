package com.vorticis.launcher.ui

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.vorticis.launcher.VorticisApp
import com.vorticis.launcher.model.AnimatedIconEffect
import com.vorticis.launcher.model.AppItem
import com.vorticis.launcher.model.FolderItem
import com.vorticis.launcher.model.HomeDisplayMode
import com.vorticis.launcher.model.HomeGridEntry
import com.vorticis.launcher.model.IconPackInfo
import com.vorticis.launcher.model.LauncherPreferences
import com.vorticis.launcher.model.LauncherSorter
import com.vorticis.launcher.model.SortMode
import com.vorticis.launcher.model.WidgetEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class LauncherUiState(
    val preferences: LauncherPreferences = LauncherPreferences(),
    val visibleApps: List<AppItem> = emptyList(),
    val hiddenApps: List<AppItem> = emptyList(),
    val folders: List<FolderItem> = emptyList(),
    val homeEntries: List<HomeGridEntry> = emptyList(),
    val dockSlots: List<AppItem?> = List(5) { null },
    val widgets: List<WidgetEntry> = emptyList(),
    val installedIconPacks: List<IconPackInfo> = emptyList(),
    val isPreferencesLoaded: Boolean = false,
    val isLoading: Boolean = true
)

class LauncherViewModel(private val app: VorticisApp) : ViewModel() {

    private val appRepo = app.appRepository
    private val prefsRepo = app.preferencesRepository
    private val iconPackManager = app.iconPackManager
    private val backupManager = app.backupManager

    private val installedIconPacksFlow = MutableStateFlow<List<IconPackInfo>>(emptyList())
    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastEvents = _toastEvents.asSharedFlow()

    val uiState: StateFlow<LauncherUiState> = combine(
        prefsRepo.preferencesFlow,
        appRepo.allAppsFlow,
        appRepo.foldersFlow,
        appRepo.widgetsFlow,
        installedIconPacksFlow
    ) { prefs, allApps, folders, widgets, iconPacks ->
        val visible = allApps.filter { !it.isHidden }
        val hidden = LauncherSorter.sortApps(
            allApps.filter { it.isHidden },
            SortMode.ALPHABETICAL_ASC
        )

        // Dock slots (0 .. dockSlotCount - 1)
        val slotCount = prefs.dockSlotCount.coerceIn(3, 7)
        val byDockPos = visible.filter { it.dockPosition != null }
            .associateBy { it.dockPosition }
        val dockSlots = List(slotCount) { idx -> byDockPos[idx] }
        val dockedKeys = dockSlots.filterNotNull().map { it.componentKey }.toSet()

        // Entradas da Tela Inicial conforme modo Com Gaveta vs Tudo na Tela Inicial
        val rawHomeApps = when (prefs.homeDisplayMode) {
            HomeDisplayMode.HOME_ONLY_ALL_APPS -> {
                visible.filter {
                    it.folderId == null &&
                        (!prefs.showDock || it.componentKey !in dockedKeys)
                }
            }
            HomeDisplayMode.WITH_DRAWER -> {
                visible.filter {
                    it.isPinnedToHome &&
                        it.folderId == null &&
                        (!prefs.showDock || it.componentKey !in dockedKeys)
                }
            }
        }

        val combinedEntries = ArrayList<HomeGridEntry>(rawHomeApps.size + folders.size)
        folders.forEach { folder ->
            combinedEntries.add(HomeGridEntry.FolderEntry(folder))
        }
        rawHomeApps.forEach { item ->
            combinedEntries.add(HomeGridEntry.AppEntry(item))
        }

        val sortedHomeEntries = LauncherSorter.sortHomeEntries(combinedEntries, prefs.sortMode)

        LauncherUiState(
            preferences = prefs,
            visibleApps = visible,
            hiddenApps = hidden,
            folders = folders,
            homeEntries = sortedHomeEntries,
            dockSlots = dockSlots,
            widgets = widgets,
            installedIconPacks = iconPacks,
            isPreferencesLoaded = true,
            isLoading = allApps.isEmpty()
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = LauncherUiState()
    )

    init {
        viewModelScope.launch(Dispatchers.IO) {
            val initialPrefs = prefsRepo.getSnapshot()
            appRepo.refreshInstalledApps(initialPrefs.activeIconPackPackage)
            installedIconPacksFlow.value = iconPackManager.getInstalledIconPacks()
        }

        // Recarrega ícones automaticamente sempre que o usuário trocar o Icon Pack ativo
        viewModelScope.launch(Dispatchers.IO) {
            prefsRepo.preferencesFlow
                .map { it.activeIconPackPackage }
                .distinctUntilChanged()
                .collect { packPkg ->
                    appRepo.refreshInstalledApps(packPkg)
                }
        }
    }

    fun refreshIconPacksAndApps() {
        viewModelScope.launch(Dispatchers.IO) {
            val pack = prefsRepo.getSnapshot().activeIconPackPackage
            appRepo.refreshInstalledApps(pack)
            installedIconPacksFlow.value = iconPackManager.getInstalledIconPacks()
        }
    }

    fun updatePreferences(transform: (LauncherPreferences) -> LauncherPreferences) {
        viewModelScope.launch {
            prefsRepo.update(transform)
        }
    }

    fun launchApp(appItem: AppItem) {
        val ok = appRepo.launchApp(appItem)
        if (!ok) {
            _toastEvents.tryEmit("Não foi possível abrir ${appItem.displayLabel}")
        }
    }

    fun openAppInfo(packageName: String) = appRepo.openAppInfo(packageName)

    fun requestUninstall(packageName: String) = appRepo.requestUninstall(packageName)

    fun saveAppCustomization(
        componentKey: String,
        customLabel: String?,
        effect: AnimatedIconEffect,
        customAnimatedUri: String?
    ) {
        viewModelScope.launch {
            appRepo.updateAppCustomization(
                componentKey = componentKey,
                customLabel = customLabel,
                animatedEffect = effect,
                customAnimatedUri = customAnimatedUri
            )
            _toastEvents.tryEmit("Personalização salva")
        }
    }

    fun setAppHidden(componentKey: String, hidden: Boolean) {
        viewModelScope.launch {
            appRepo.setAppHidden(componentKey, hidden)
            _toastEvents.tryEmit(
                if (hidden) "Aplicativo ocultado" else "Aplicativo reexibido"
            )
        }
    }

    fun setPinnedToHome(componentKey: String, pinned: Boolean) {
        viewModelScope.launch {
            appRepo.setPinnedToHome(componentKey, pinned)
        }
    }

    fun assignDockSlot(componentKey: String, slotIndex: Int?) {
        viewModelScope.launch {
            appRepo.setDockSlot(componentKey, slotIndex)
        }
    }

    fun moveAppToFolder(componentKey: String, folderId: Long?) {
        viewModelScope.launch {
            appRepo.moveAppToFolder(componentKey, folderId)
        }
    }

    fun createFolder(name: String, colorArgb: Long, selectedKeys: Set<String>) {
        viewModelScope.launch {
            appRepo.createFolder(name, colorArgb, selectedKeys.toList())
            _toastEvents.tryEmit("Pasta \"$name\" criada")
        }
    }

    fun updateFolder(folderId: Long, name: String, colorArgb: Long, selectedKeys: Set<String>) {
        viewModelScope.launch {
            appRepo.updateFolder(folderId, name, colorArgb, selectedKeys)
            _toastEvents.tryEmit("Pasta \"$name\" atualizada")
        }
    }

    fun deleteFolder(folderId: Long) {
        viewModelScope.launch {
            appRepo.deleteFolder(folderId)
            _toastEvents.tryEmit("Pasta desfeita (apps mantidos)")
        }
    }

    /**
     * Move um item uma posição antes ou depois e ativa automaticamente a Ordem Personalizada.
     */
    fun shiftHomeEntryOrder(entryKey: String, delta: Int) {
        viewModelScope.launch {
            val currentKeys = uiState.value.homeEntries.map { it.entryKey }.toMutableList()
            val index = currentKeys.indexOf(entryKey)
            if (index == -1) return@launch
            val targetIndex = (index + delta).coerceIn(0, currentKeys.lastIndex)
            if (targetIndex == index) return@launch

            val item = currentKeys.removeAt(index)
            currentKeys.add(targetIndex, item)

            appRepo.saveCustomEntryOrder(currentKeys)
            if (uiState.value.preferences.sortMode != SortMode.CUSTOM) {
                prefsRepo.update { it.copy(sortMode = SortMode.CUSTOM) }
                _toastEvents.tryEmit("Modo alterado para Ordem Personalizada")
            }
        }
    }

    fun saveBoundWidget(
        appWidgetId: Int,
        providerPackage: String,
        providerClass: String,
        label: String,
        defaultHeightDp: Int
    ) {
        viewModelScope.launch {
            appRepo.saveWidget(
                appWidgetId = appWidgetId,
                providerPackage = providerPackage,
                providerClass = providerClass,
                label = label,
                heightDp = defaultHeightDp.coerceIn(90, 360)
            )
            _toastEvents.tryEmit("Widget adicionado à Tela Inicial")
        }
    }

    fun resizeWidget(appWidgetId: Int, deltaDp: Int) {
        viewModelScope.launch {
            val current = uiState.value.widgets.firstOrNull { it.appWidgetId == appWidgetId } ?: return@launch
            appRepo.updateWidgetHeight(appWidgetId, current.heightDp + deltaDp)
        }
    }

    fun removeWidget(appWidgetId: Int) {
        viewModelScope.launch {
            appRepo.removeWidget(appWidgetId)
        }
    }

    fun exportBackup(uri: Uri) {
        viewModelScope.launch {
            backupManager.exportToUri(uri)
                .onSuccess { _toastEvents.tryEmit("Backup do Vorticis exportado com sucesso!") }
                .onFailure { _toastEvents.tryEmit("Falha ao exportar backup: ${it.message}") }
        }
    }

    fun importBackup(uri: Uri) {
        viewModelScope.launch {
            backupManager.importFromUri(uri)
                .onSuccess {
                    refreshIconPacksAndApps()
                    _toastEvents.tryEmit("Configurações e pastas restauradas com sucesso!")
                }
                .onFailure {
                    _toastEvents.tryEmit("Arquivo de backup inválido: ${it.message}")
                }
        }
    }

    class Factory(private val app: VorticisApp) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return LauncherViewModel(app) as T
        }
    }
}
