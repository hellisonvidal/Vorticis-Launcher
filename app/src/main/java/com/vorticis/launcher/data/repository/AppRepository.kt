package com.vorticis.launcher.data.repository

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherActivityInfo
import android.content.pm.LauncherApps
import android.graphics.Bitmap
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.UserHandle
import android.provider.Settings
import android.util.LruCache
import com.vorticis.launcher.data.db.AppOverrideEntity
import com.vorticis.launcher.data.db.FolderEntity
import com.vorticis.launcher.data.db.HomeWidgetEntity
import com.vorticis.launcher.data.db.LauncherDao
import com.vorticis.launcher.data.iconpack.IconPackManager
import com.vorticis.launcher.model.AnimatedIconEffect
import com.vorticis.launcher.model.AppItem
import com.vorticis.launcher.model.FolderItem
import com.vorticis.launcher.model.LauncherSorter
import com.vorticis.launcher.model.SortMode
import com.vorticis.launcher.model.WidgetEntry
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Repositório central de aplicativos otimizado para fluidez a 120Hz:
 * - Mantém cache em memória dos ícones renderizados (evitando decodificação repetida na UI thread)
 * - Escuta eventos do sistema Android/Samsung em tempo real via LauncherApps.Callback
 * - Pré-popula o Dock inicial com apps nativos Samsung Galaxy (Telefone, Mensagens, Navegador, Câmera, Galeria)
 */
class AppRepository(
    private val context: Context,
    private val dao: LauncherDao,
    private val iconPackManager: IconPackManager,
    private val externalScope: CoroutineScope
) {
    private val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as LauncherApps
    private val packageManager = context.packageManager

    private data class RawSystemApp(
        val componentKey: String,
        val packageName: String,
        val activityName: String,
        val originalLabel: String,
        val firstInstallTime: Long,
        val isSystemApp: Boolean,
        val iconBitmap: Bitmap?
    )

    private val iconCache = object : LruCache<String, Bitmap>(240) {}
    private val rawInstalledApps = MutableStateFlow<List<RawSystemApp>>(emptyList())

    @Volatile
    private var currentIconPack: String = ""

    @Volatile
    private var initialSetupChecked: Boolean = false

    private val launcherCallback = object : LauncherApps.Callback() {
        override fun onPackageRemoved(packageName: String?, user: UserHandle?) {
            triggerRefresh(clearPackageCache = packageName)
        }

        override fun onPackageAdded(packageName: String?, user: UserHandle?) {
            triggerRefresh(clearPackageCache = packageName)
        }

        override fun onPackageChanged(packageName: String?, user: UserHandle?) {
            triggerRefresh(clearPackageCache = packageName)
        }

        override fun onPackagesAvailable(
            packageNames: Array<out String>?,
            user: UserHandle?,
            replacing: Boolean
        ) {
            triggerRefresh()
        }

        override fun onPackagesUnavailable(
            packageNames: Array<out String>?,
            user: UserHandle?,
            replacing: Boolean
        ) {
            triggerRefresh()
        }
    }

    init {
        launcherApps.registerCallback(launcherCallback, Handler(Looper.getMainLooper()))
    }

    fun unregister() {
        runCatching { launcherApps.unregisterCallback(launcherCallback) }
    }

    private fun triggerRefresh(clearPackageCache: String? = null) {
        externalScope.launch(Dispatchers.IO) {
            if (clearPackageCache != null) {
                evictPackageFromCache(clearPackageCache)
            }
            refreshInstalledApps(currentIconPack)
        }
    }

    private fun evictPackageFromCache(packageName: String) {
        val snapshot = iconCache.snapshot().keys
        for (key in snapshot) {
            if (key.contains("$packageName/")) {
                iconCache.remove(key)
            }
        }
    }

    suspend fun refreshInstalledApps(activeIconPackPackage: String = currentIconPack) =
        withContext(Dispatchers.IO) {
            if (currentIconPack != activeIconPackPackage) {
                currentIconPack = activeIconPackPackage
                iconCache.evictAll()
                iconPackManager.loadIconPack(activeIconPackPackage)
            }

            val userHandle = Process.myUserHandle()
            val activityList: List<LauncherActivityInfo> = runCatching {
                launcherApps.getActivityList(null, userHandle)
            }.getOrDefault(emptyList())

            val densityDpi = context.resources.displayMetrics.densityDpi
            val parsed = ArrayList<RawSystemApp>(activityList.size)

            for (info in activityList) {
                val component = info.componentName ?: continue
                // Oculta a própria activity do launcher na grade para não poluir a tela inicial
                if (component.packageName == context.packageName) continue

                val componentKey = "${component.packageName}/${component.className}"
                val cacheKey = "$currentIconPack|$componentKey"
                val bitmap = iconCache.get(cacheKey) ?: run {
                    val customFromPack = iconPackManager.resolveCustomIconBitmap(componentKey, 160)
                    val loaded = customFromPack ?: runCatching {
                        IconPackManager.drawableToBitmap(info.getBadgedIcon(densityDpi), 160)
                    }.getOrNull()
                    if (loaded != null) {
                        runCatching { loaded.prepareToDraw() }
                        iconCache.put(cacheKey, loaded)
                    }
                    loaded
                }

                val appInfo = info.applicationInfo
                val installTime = runCatching {
                    packageManager.getPackageInfo(component.packageName, 0).firstInstallTime
                }.getOrDefault(0L)
                val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0

                parsed.add(
                    RawSystemApp(
                        componentKey = componentKey,
                        packageName = component.packageName,
                        activityName = component.className,
                        originalLabel = info.label?.toString() ?: component.packageName,
                        firstInstallTime = installTime,
                        isSystemApp = isSystem,
                        iconBitmap = bitmap
                    )
                )
            }

            rawInstalledApps.value = parsed

            if (!initialSetupChecked && parsed.isNotEmpty()) {
                initialSetupChecked = true
                seedInitialSamsungDefaultsIfEmpty(parsed)
            }
        }

    /**
     * Na primeira execução, pré-configura o Dock e favoritos da Home priorizando apps nativos Samsung One UI.
     */
    private suspend fun seedInitialSamsungDefaultsIfEmpty(apps: List<RawSystemApp>) {
        val existingOverrides = dao.getAllAppOverrides()
        if (existingOverrides.isNotEmpty()) return

        val dockSlots = listOf(
            // Slot 0: Telefone (Samsung Dialer / Google Dialer)
            listOf("com.samsung.android.dialer", "com.google.android.dialer", "com.android.dialer"),
            // Slot 1: Mensagens (Samsung Messages / Google Messages)
            listOf("com.samsung.android.messaging", "com.google.android.apps.messaging", "com.android.messaging"),
            // Slot 2: Navegador (Samsung Internet / Chrome)
            listOf("com.sec.android.app.sbrowser", "com.android.chrome"),
            // Slot 3: Galeria / Play Store (Samsung Gallery / Google Photos / Play Store)
            listOf("com.sec.android.gallery3d", "com.google.android.apps.photos", "com.android.vending"),
            // Slot 4: Câmera (Samsung Camera / Google Camera)
            listOf("com.sec.android.app.camera", "com.android.camera", "com.google.android.GoogleCamera")
        )

        val toInsert = mutableListOf<AppOverrideEntity>()
        val usedKeys = mutableSetOf<String>()

        dockSlots.forEachIndexed { slotIndex, candidates ->
            val match = candidates.firstNotNullOfOrNull { pkg ->
                apps.firstOrNull { it.packageName == pkg && it.componentKey !in usedKeys }
            }
            if (match != null) {
                usedKeys.add(match.componentKey)
                toInsert.add(
                    AppOverrideEntity(
                        componentKey = match.componentKey,
                        dockPosition = slotIndex,
                        isPinnedToHome = false,
                        customOrder = slotIndex
                    )
                )
            }
        }

        // Pré-seleciona favoritos úteis para o modo "Com Gaveta" (Relógio, Calendário, Configurações, Play Store, Meus Arquivos Samsung)
        val homeFavoritePackages = listOf(
            "com.sec.android.app.clockpackage",
            "com.google.android.deskclock",
            "com.samsung.android.calendar",
            "com.google.android.calendar",
            "com.android.vending",
            "com.sec.android.app.myfiles",
            "com.samsung.android.app.notes",
            "com.android.settings"
        )
        var favOrder = 10
        for (pkg in homeFavoritePackages) {
            val match = apps.firstOrNull { it.packageName == pkg && it.componentKey !in usedKeys }
            if (match != null) {
                usedKeys.add(match.componentKey)
                toInsert.add(
                    AppOverrideEntity(
                        componentKey = match.componentKey,
                        isPinnedToHome = true,
                        customOrder = favOrder++
                    )
                )
            }
        }

        if (toInsert.isNotEmpty()) {
            dao.upsertAllAppOverrides(toInsert)
        }
    }

    val allAppsFlow: Flow<List<AppItem>> = combine(
        rawInstalledApps,
        dao.observeAppOverrides()
    ) { rawList, overrides ->
        val overrideMap = overrides.associateBy { it.componentKey }
        rawList.map { raw ->
            val ov = overrideMap[raw.componentKey]
            val effect = ov?.animatedEffectName?.let { name ->
                runCatching { AnimatedIconEffect.valueOf(name) }.getOrDefault(AnimatedIconEffect.NONE)
            } ?: AnimatedIconEffect.NONE

            AppItem(
                componentKey = raw.componentKey,
                packageName = raw.packageName,
                activityName = raw.activityName,
                originalLabel = raw.originalLabel,
                customLabel = ov?.customLabel,
                isHidden = ov?.isHidden ?: false,
                isPinnedToHome = ov?.isPinnedToHome ?: false,
                dockPosition = ov?.dockPosition,
                folderId = ov?.folderId,
                customOrder = ov?.customOrder ?: Int.MAX_VALUE,
                launchCount = ov?.launchCount ?: 0,
                firstInstallTime = raw.firstInstallTime,
                isSystemApp = raw.isSystemApp,
                animatedEffect = effect,
                customAnimatedUri = ov?.customAnimatedUri,
                iconBitmap = raw.iconBitmap
            )
        }
    }

    val foldersFlow: Flow<List<FolderItem>> = combine(
        dao.observeFolders(),
        allAppsFlow
    ) { folderEntities, apps ->
        val appsByFolder = apps.filter { !it.isHidden && it.folderId != null }
            .groupBy { it.folderId }
        folderEntities.map { entity ->
            FolderItem(
                id = entity.id,
                name = entity.name,
                colorArgb = entity.colorArgb,
                customOrder = entity.customOrder,
                apps = LauncherSorter.sortApps(
                    appsByFolder[entity.id].orEmpty(),
                    SortMode.ALPHABETICAL_ASC
                )
            )
        }
    }

    val widgetsFlow: Flow<List<WidgetEntry>> = dao.observeWidgets().map { list ->
        list.map {
            WidgetEntry(
                appWidgetId = it.appWidgetId,
                providerPackage = it.providerPackage,
                providerClass = it.providerClass,
                label = it.label,
                heightDp = it.heightDp,
                sortOrder = it.sortOrder
            )
        }
    }

    fun launchApp(app: AppItem): Boolean {
        val component = ComponentName(app.packageName, app.activityName)
        val launched = runCatching {
            launcherApps.startMainActivity(component, Process.myUserHandle(), null, null)
            true
        }.getOrElse {
            runCatching {
                val fallback = Intent(Intent.ACTION_MAIN).apply {
                    addCategory(Intent.CATEGORY_LAUNCHER)
                    setComponent(component)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
                }
                context.startActivity(fallback)
                true
            }.getOrDefault(false)
        }

        if (launched) {
            externalScope.launch(Dispatchers.IO) {
                incrementLaunchCount(app.componentKey)
            }
        }
        return launched
    }

    fun openAppInfo(packageName: String) {
        runCatching {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun requestUninstall(packageName: String) {
        runCatching {
            val intent = Intent(Intent.ACTION_DELETE).apply {
                data = Uri.fromParts("package", packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    private suspend fun getOrCreateOverride(componentKey: String): AppOverrideEntity {
        return dao.getAppOverride(componentKey) ?: AppOverrideEntity(componentKey = componentKey)
    }

    private suspend fun incrementLaunchCount(componentKey: String) {
        val current = getOrCreateOverride(componentKey)
        dao.upsertAppOverride(current.copy(launchCount = current.launchCount + 1))
    }

    suspend fun updateAppCustomization(
        componentKey: String,
        customLabel: String?,
        animatedEffect: AnimatedIconEffect,
        customAnimatedUri: String?
    ) = withContext(Dispatchers.IO) {
        val current = getOrCreateOverride(componentKey)
        dao.upsertAppOverride(
            current.copy(
                customLabel = customLabel?.trim()?.takeIf { it.isNotEmpty() },
                animatedEffectName = animatedEffect.name,
                customAnimatedUri = customAnimatedUri?.takeIf { it.isNotBlank() }
            )
        )
    }

    suspend fun setAppHidden(componentKey: String, hidden: Boolean) = withContext(Dispatchers.IO) {
        val current = getOrCreateOverride(componentKey)
        dao.upsertAppOverride(
            current.copy(
                isHidden = hidden,
                dockPosition = if (hidden) null else current.dockPosition
            )
        )
    }

    suspend fun setPinnedToHome(componentKey: String, pinned: Boolean) = withContext(Dispatchers.IO) {
        val current = getOrCreateOverride(componentKey)
        dao.upsertAppOverride(current.copy(isPinnedToHome = pinned))
    }

    suspend fun setDockSlot(componentKey: String, slotIndex: Int?) = withContext(Dispatchers.IO) {
        if (slotIndex != null) {
            // Libera qualquer outro app que ocupava este mesmo slot
            val overrides = dao.getAllAppOverrides()
            overrides.filter { it.dockPosition == slotIndex && it.componentKey != componentKey }
                .forEach { dao.upsertAppOverride(it.copy(dockPosition = null)) }
        }
        val current = getOrCreateOverride(componentKey)
        dao.upsertAppOverride(
            current.copy(
                dockPosition = slotIndex,
                folderId = if (slotIndex != null) null else current.folderId
            )
        )
    }

    suspend fun moveAppToFolder(componentKey: String, folderId: Long?) = withContext(Dispatchers.IO) {
        val current = getOrCreateOverride(componentKey)
        dao.upsertAppOverride(
            current.copy(
                folderId = folderId,
                isPinnedToHome = if (folderId != null) true else current.isPinnedToHome,
                dockPosition = if (folderId != null) null else current.dockPosition
            )
        )
    }

    suspend fun createFolder(
        name: String,
        colorArgb: Long,
        initialComponentKeys: List<String>
    ): Long = withContext(Dispatchers.IO) {
        val existingCount = dao.getAllFolders().size
        val folderId = dao.upsertFolder(
            FolderEntity(
                name = name.trim().ifBlank { "Nova Pasta" },
                colorArgb = colorArgb,
                customOrder = existingCount
            )
        )
        initialComponentKeys.forEach { key ->
            val current = getOrCreateOverride(key)
            dao.upsertAppOverride(
                current.copy(
                    folderId = folderId,
                    isPinnedToHome = true,
                    dockPosition = null
                )
            )
        }
        folderId
    }

    suspend fun updateFolder(
        folderId: Long,
        name: String,
        colorArgb: Long,
        memberComponentKeys: Set<String>
    ) = withContext(Dispatchers.IO) {
        val existing = dao.getAllFolders().firstOrNull { it.id == folderId } ?: return@withContext
        dao.upsertFolder(
            existing.copy(
                name = name.trim().ifBlank { existing.name },
                colorArgb = colorArgb
            )
        )
        val allOverrides = dao.getAllAppOverrides().associateBy { it.componentKey }
        // Remove apps que saíram da pasta
        allOverrides.values.filter { it.folderId == folderId && it.componentKey !in memberComponentKeys }
            .forEach { dao.upsertAppOverride(it.copy(folderId = null)) }
        // Adiciona apps selecionados
        memberComponentKeys.forEach { key ->
            val current = allOverrides[key] ?: AppOverrideEntity(componentKey = key)
            dao.upsertAppOverride(
                current.copy(
                    folderId = folderId,
                    isPinnedToHome = true,
                    dockPosition = null
                )
            )
        }
    }

    suspend fun deleteFolder(folderId: Long) = withContext(Dispatchers.IO) {
        dao.removeFolderAndDetachApps(folderId)
    }

    /**
     * Reordena itens quando o usuário usa Ordem Personalizada (mover para trás ou para frente).
     */
    suspend fun saveCustomEntryOrder(orderedEntryKeys: List<String>) = withContext(Dispatchers.IO) {
        val foldersById = dao.getAllFolders().associateBy { it.id }
        orderedEntryKeys.forEachIndexed { index, entryKey ->
            when {
                entryKey.startsWith("app:") -> {
                    val compKey = entryKey.removePrefix("app:")
                    val current = getOrCreateOverride(compKey)
                    dao.upsertAppOverride(current.copy(customOrder = index))
                }
                entryKey.startsWith("folder:") -> {
                    val folderId = entryKey.removePrefix("folder:").toLongOrNull() ?: return@forEachIndexed
                    val folder = foldersById[folderId] ?: return@forEachIndexed
                    dao.upsertFolder(folder.copy(customOrder = index))
                }
            }
        }
    }

    suspend fun saveWidget(
        appWidgetId: Int,
        providerPackage: String,
        providerClass: String,
        label: String,
        heightDp: Int = 140
    ) = withContext(Dispatchers.IO) {
        val nextOrder = dao.getAllWidgets().size
        dao.upsertWidget(
            HomeWidgetEntity(
                appWidgetId = appWidgetId,
                providerPackage = providerPackage,
                providerClass = providerClass,
                label = label,
                heightDp = heightDp,
                sortOrder = nextOrder
            )
        )
    }

    suspend fun updateWidgetHeight(appWidgetId: Int, newHeightDp: Int) = withContext(Dispatchers.IO) {
        val existing = dao.getAllWidgets().firstOrNull { it.appWidgetId == appWidgetId } ?: return@withContext
        dao.upsertWidget(existing.copy(heightDp = newHeightDp.coerceIn(72, 460)))
    }

    suspend fun removeWidget(appWidgetId: Int) = withContext(Dispatchers.IO) {
        dao.deleteWidget(appWidgetId)
    }
}
