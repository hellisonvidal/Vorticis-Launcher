package com.vorticis.launcher.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.vorticis.launcher.BuildConfig
import com.vorticis.launcher.model.AllAppsScrollStyle
import com.vorticis.launcher.model.AppItem
import com.vorticis.launcher.model.DockStyle
import com.vorticis.launcher.model.FolderPreviewStyle
import com.vorticis.launcher.model.GestureAction
import com.vorticis.launcher.model.HomeDisplayMode
import com.vorticis.launcher.model.IconPackInfo
import com.vorticis.launcher.model.IconShapeStyle
import com.vorticis.launcher.model.LabelLineMode
import com.vorticis.launcher.model.LauncherPreferences
import com.vorticis.launcher.model.LauncherSorter
import com.vorticis.launcher.model.RefreshRateProfile
import com.vorticis.launcher.model.SortMode
import com.vorticis.launcher.system.SamsungSystemHelper
import com.vorticis.launcher.ui.components.AnimatedAppIconTile
import com.vorticis.launcher.update.RemoteReleaseInfo
import com.vorticis.launcher.update.UpdateUiState
import java.util.Locale
import kotlin.math.roundToInt

enum class SettingsSubPage(val titlePt: String, val searchKeywords: String) {
    HOME_AND_DRAWER(
        "Tela Inicial & Gaveta",
        "modo gaveta tela inicial ordem alfabetica personalizada relogio busca rolagem paginas"
    ),
    GRID_ICONS_LABELS(
        "Grade, Ícones & Tipografia",
        "grade linhas colunas tamanho icones fonte nomes linha unica duas linhas squircle icon pack"
    ),
    FOLDERS_DOCK_WIDGETS(
        "Pastas, Dock & Widgets",
        "pastas estilo dock inferior widgets bateria calendario notas"
    ),
    WALLPAPERS_AND_FLUIDITY(
        "Wallpapers Animados & Fluidez",
        "papel de parede animado live wallpaper 60hz 120hz vsync paralaxe contraste amoled aurora espiral"
    ),
    GESTURES_AND_QUICK_PANEL(
        "Gestos & Painel Samsung",
        "gestos deslizar cima baixo duplo toque notificacoes painel rapido acessos rapidos samsung apagar tela"
    ),
    PRIVACY_AND_HIDDEN(
        "Privacidade & Apps Ocultos",
        "ocultar aplicativos ocultos bloquear tela inicial cadeado seguranca"
    ),
    UPDATES_AND_BACKUP(
        "Atualização, Backup & Sistema",
        "atualizar versao update github apk instalar backup restaurar json assistente configuracao inicial"
    )
}

/**
 * Central de Configurações Moderna do Vorticis Launcher (v1.2.0):
 * - Arquitetura limpa em 2 níveis (Hub categorizado estilo One UI 7 + Sub-páginas focadas com transição 60Hz)
 * - Busca instantânea de configurações
 * - Prévia interativa ao vivo de ícones e rótulos
 * - Atualizador interno completo com verificação SHA-256 e assinatura
 */
@Composable
fun LauncherSettingsDialog(
    preferences: LauncherPreferences,
    hiddenApps: List<AppItem>,
    installedIconPacks: List<IconPackInfo>,
    isDefaultLauncher: Boolean,
    isLiveWallpaperActive: Boolean,
    activeLiveWallpaperLabel: String?,
    updateState: UpdateUiState,
    canInstallPackages: Boolean,
    initialSubPage: SettingsSubPage? = null,
    onDismiss: () -> Unit,
    onUpdatePreferences: ((LauncherPreferences) -> LauncherPreferences) -> Unit,
    onRequestSetDefaultLauncher: () -> Unit,
    onRequestAddQuickSettingsTile: () -> Unit,
    onReopenOnboardingWizard: () -> Unit,
    onOpenWallpaperGallery: () -> Unit,
    onOpenSystemLiveWallpaperPicker: () -> Unit,
    onOpenStandardWallpaperPicker: () -> Unit,
    onOpenCreateFolder: () -> Unit,
    onOpenAddWidget: () -> Unit,
    onToggleWidgetEditMode: () -> Unit,
    onUnhideApp: (AppItem) -> Unit,
    onLaunchHiddenApp: (AppItem) -> Unit,
    onExportBackupClick: () -> Unit,
    onImportBackupClick: () -> Unit,
    onCheckForUpdates: () -> Unit,
    onDownloadUpdate: (RemoteReleaseInfo) -> Unit,
    onInstallUpdate: (useFallback: Boolean) -> Unit,
    onOpenInstallPermission: () -> Unit,
    onOpenSamsungSecuritySettings: () -> Unit
) {
    val context = LocalContext.current
    val deviceSummary = remember { SamsungSystemHelper.getDeviceSummary(context) }

    var activeSubPage by remember { mutableStateOf(initialSubPage) }
    var searchQuery by remember { mutableStateOf("") }

    val hasUpdateBadge = updateState is UpdateUiState.UpdateAvailable ||
        updateState is UpdateUiState.ReadyToInstall

    Dialog(
        onDismissRequest = {
            if (activeSubPage != null) activeSubPage = null else onDismiss()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BackHandler(enabled = activeSubPage != null) {
            activeSubPage = null
        }

        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Color(0xFF080D1A)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                // Barra Superior Fixa Moderna
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (activeSubPage != null) {
                        IconButton(
                            onClick = { activeSubPage = null },
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF111827))
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Voltar",
                                tint = Color.White
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                    } else {
                        Spacer(modifier = Modifier.width(6.dp))
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = activeSubPage?.titlePt ?: "Ajustes Vorticis",
                            style = MaterialTheme.typography.titleLarge.copy(
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (activeSubPage == null)
                                "v${BuildConfig.VERSION_NAME} • $deviceSummary"
                            else
                                "Toque em voltar para o menu principal",
                            color = if (activeSubPage == null) Color(0xFF60A5FA) else Color(0xFF64748B),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF111827))
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Fechar",
                            tint = Color(0xFFCBD5E1)
                        )
                    }
                }

                // Navegação fluida 60Hz entre Hub Categorizado e Sub-Página
                AnimatedContent(
                    targetState = activeSubPage,
                    transitionSpec = {
                        if (targetState != null) {
                            (slideInHorizontally(tween(180, easing = FastOutSlowInEasing)) { it / 4 } +
                                fadeIn(tween(150))) togetherWith
                                (slideOutHorizontally(tween(160, easing = FastOutSlowInEasing)) { -it / 5 } +
                                    fadeOut(tween(120)))
                        } else {
                            (slideInHorizontally(tween(180, easing = FastOutSlowInEasing)) { -it / 4 } +
                                fadeIn(tween(150))) togetherWith
                                (slideOutHorizontally(tween(160, easing = FastOutSlowInEasing)) { it / 5 } +
                                    fadeOut(tween(120)))
                        }
                    },
                    label = "settingsSubPageNav",
                    modifier = Modifier.fillMaxSize()
                ) { page ->
                    if (page == null) {
                        SettingsMainHub(
                            preferences = preferences,
                            hiddenAppsCount = hiddenApps.size,
                            isDefaultLauncher = isDefaultLauncher,
                            hasUpdateBadge = hasUpdateBadge,
                            updateState = updateState,
                            searchQuery = searchQuery,
                            onSearchQueryChange = { searchQuery = it },
                            onOpenSubPage = { activeSubPage = it },
                            onRequestSetDefaultLauncher = onRequestSetDefaultLauncher,
                            onRequestAddQuickSettingsTile = onRequestAddQuickSettingsTile
                        )
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            when (page) {
                                SettingsSubPage.HOME_AND_DRAWER -> SubPageHomeAndDrawer(
                                    preferences = preferences,
                                    onUpdatePreferences = onUpdatePreferences
                                )
                                SettingsSubPage.GRID_ICONS_LABELS -> SubPageGridIconsLabels(
                                    preferences = preferences,
                                    installedIconPacks = installedIconPacks,
                                    onUpdatePreferences = onUpdatePreferences
                                )
                                SettingsSubPage.FOLDERS_DOCK_WIDGETS -> SubPageFoldersDockWidgets(
                                    preferences = preferences,
                                    onUpdatePreferences = onUpdatePreferences,
                                    onOpenCreateFolder = {
                                        onDismiss()
                                        onOpenCreateFolder()
                                    },
                                    onOpenAddWidget = {
                                        onDismiss()
                                        onOpenAddWidget()
                                    },
                                    onToggleWidgetEditMode = {
                                        onToggleWidgetEditMode()
                                        onDismiss()
                                    }
                                )
                                SettingsSubPage.WALLPAPERS_AND_FLUIDITY -> SubPageWallpapersAndFluidity(
                                    preferences = preferences,
                                    isLiveWallpaperActive = isLiveWallpaperActive,
                                    activeLiveWallpaperLabel = activeLiveWallpaperLabel,
                                    onUpdatePreferences = onUpdatePreferences,
                                    onOpenWallpaperGallery = {
                                        onDismiss()
                                        onOpenWallpaperGallery()
                                    },
                                    onOpenSystemLiveWallpaperPicker = onOpenSystemLiveWallpaperPicker,
                                    onOpenStandardWallpaperPicker = onOpenStandardWallpaperPicker
                                )
                                SettingsSubPage.GESTURES_AND_QUICK_PANEL -> SubPageGesturesAndQuickPanel(
                                    preferences = preferences,
                                    onUpdatePreferences = onUpdatePreferences,
                                    onRequestAddQuickSettingsTile = onRequestAddQuickSettingsTile
                                )
                                SettingsSubPage.PRIVACY_AND_HIDDEN -> SubPagePrivacyAndHidden(
                                    preferences = preferences,
                                    hiddenApps = hiddenApps,
                                    onUpdatePreferences = onUpdatePreferences,
                                    onUnhideApp = onUnhideApp,
                                    onLaunchHiddenApp = { app ->
                                        onDismiss()
                                        onLaunchHiddenApp(app)
                                    }
                                )
                                SettingsSubPage.UPDATES_AND_BACKUP -> SubPageUpdatesAndBackup(
                                    updateState = updateState,
                                    canInstallPackages = canInstallPackages,
                                    onCheckForUpdates = onCheckForUpdates,
                                    onDownloadUpdate = onDownloadUpdate,
                                    onInstallUpdate = onInstallUpdate,
                                    onOpenInstallPermission = onOpenInstallPermission,
                                    onOpenSamsungSecuritySettings = onOpenSamsungSecuritySettings,
                                    onExportBackupClick = onExportBackupClick,
                                    onImportBackupClick = onImportBackupClick,
                                    onReopenOnboardingWizard = {
                                        onDismiss()
                                        onReopenOnboardingWizard()
                                    }
                                )
                            }
                            Spacer(modifier = Modifier.height(24.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsMainHub(
    preferences: LauncherPreferences,
    hiddenAppsCount: Int,
    isDefaultLauncher: Boolean,
    hasUpdateBadge: Boolean,
    updateState: UpdateUiState,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onOpenSubPage: (SettingsSubPage) -> Unit,
    onRequestSetDefaultLauncher: () -> Unit,
    onRequestAddQuickSettingsTile: () -> Unit
) {
    val normQuery = remember(searchQuery) { LauncherSorter.normalizeForSearch(searchQuery) }
    fun matches(page: SettingsSubPage): Boolean {
        if (normQuery.isBlank()) return true
        return LauncherSorter.normalizeForSearch(page.titlePt).contains(normQuery) ||
            page.searchKeywords.contains(normQuery)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Barra de Busca Instantânea de Ajustes
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            placeholder = {
                Text(
                    "Buscar ajuste (grade, 60Hz, atualizar, pastas...)",
                    color = Color(0xFF64748B),
                    fontSize = 13.5.sp
                )
            },
            leadingIcon = {
                Icon(Icons.Rounded.Search, contentDescription = null, tint = Color(0xFF3B82F6))
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchQueryChange("") }) {
                        Icon(Icons.Rounded.Clear, contentDescription = "Limpar", tint = Color(0xFF94A3B8))
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(20.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                focusedContainerColor = Color(0xFF111827),
                unfocusedContainerColor = Color(0xFF111827),
                focusedBorderColor = Color(0xFF3B82F6),
                unfocusedBorderColor = Color.White.copy(alpha = 0.08f)
            ),
            modifier = Modifier.fillMaxWidth()
        )

        // Hero Card: Status, Atalhos Rápidos Samsung & Aviso de Nova Atualização
        if (normQuery.isBlank()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(
                                Color(0xFF172554),
                                Color(0xFF111827)
                            )
                        )
                    )
                    .border(
                        width = 1.dp,
                        color = if (hasUpdateBadge) Color(0xFFF97316) else Color(0xFF3B82F6).copy(alpha = 0.35f),
                        shape = RoundedCornerShape(24.dp)
                    )
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (hasUpdateBadge) "Nova Atualização Disponível!"
                            else "Vorticis Launcher Ativo",
                            color = if (hasUpdateBadge) Color(0xFFFDBA74) else Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.5.sp
                        )
                        Text(
                            text = when (updateState) {
                                is UpdateUiState.UpdateAvailable -> "Versão ${updateState.release.tagName} pronta para baixar dentro do app"
                                is UpdateUiState.ReadyToInstall -> "Versão ${updateState.release.tagName} verificada e pronta para instalar!"
                                else -> "${preferences.refreshRateProfile.titlePt} • ${preferences.activeWallpaperPreset.titlePt}"
                            },
                            color = Color(0xFFCBD5E1),
                            fontSize = 12.sp
                        )
                    }

                    FilledTonalButton(
                        onClick = { onOpenSubPage(SettingsSubPage.UPDATES_AND_BACKUP) }
                    ) {
                        Icon(Icons.Rounded.SystemUpdate, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (hasUpdateBadge) "Atualizar" else "Versão", fontSize = 12.sp)
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = onRequestAddQuickSettingsTile,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.DashboardCustomize, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("+ Painel Samsung", fontSize = 11.5.sp)
                    }
                    if (!isDefaultLauncher) {
                        Button(
                            onClick = onRequestSetDefaultLauncher,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF97316)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                "Definir Padrão",
                                color = Color(0xFF1C0900),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }
        }

        // GRUPO 1: LAYOUT & ORGANIZAÇÃO
        val showG1 = matches(SettingsSubPage.HOME_AND_DRAWER) ||
            matches(SettingsSubPage.GRID_ICONS_LABELS) ||
            matches(SettingsSubPage.FOLDERS_DOCK_WIDGETS)

        if (showG1) {
            SettingsGroupLabel("Layout & Interface")
            ModernSettingsGroupCard {
                var added = false
                if (matches(SettingsSubPage.HOME_AND_DRAWER)) {
                    SettingsHubCategoryRow(
                        icon = Icons.Rounded.Home,
                        accentColor = Color(0xFF3B82F6),
                        title = SettingsSubPage.HOME_AND_DRAWER.titlePt,
                        summary = "${preferences.homeDisplayMode.titlePt} • ${preferences.sortMode.titlePt}",
                        onClick = { onOpenSubPage(SettingsSubPage.HOME_AND_DRAWER) }
                    )
                    added = true
                }
                if (matches(SettingsSubPage.GRID_ICONS_LABELS)) {
                    if (added) SettingsRowDivider()
                    SettingsHubCategoryRow(
                        icon = Icons.Rounded.GridView,
                        accentColor = Color(0xFFF97316),
                        title = SettingsSubPage.GRID_ICONS_LABELS.titlePt,
                        summary = "Grade ${preferences.homeColumns}×${preferences.homeRows} • ${preferences.labelLineMode.titlePt}",
                        onClick = { onOpenSubPage(SettingsSubPage.GRID_ICONS_LABELS) }
                    )
                    added = true
                }
                if (matches(SettingsSubPage.FOLDERS_DOCK_WIDGETS)) {
                    if (added) SettingsRowDivider()
                    SettingsHubCategoryRow(
                        icon = Icons.Rounded.Widgets,
                        accentColor = Color(0xFF8B5CF6),
                        title = SettingsSubPage.FOLDERS_DOCK_WIDGETS.titlePt,
                        summary = "Pastas ${preferences.folderPreviewStyle.titlePt} • ${preferences.enabledBuiltInWidgets.size} widgets Vorticis",
                        onClick = { onOpenSubPage(SettingsSubPage.FOLDERS_DOCK_WIDGETS) }
                    )
                }
            }
        }

        // GRUPO 2: VISUAL, FLUIDEZ & GESTOS
        val showG2 = matches(SettingsSubPage.WALLPAPERS_AND_FLUIDITY) ||
            matches(SettingsSubPage.GESTURES_AND_QUICK_PANEL)

        if (showG2) {
            SettingsGroupLabel("Visual, Fluidez & Gestos")
            ModernSettingsGroupCard {
                var added = false
                if (matches(SettingsSubPage.WALLPAPERS_AND_FLUIDITY)) {
                    SettingsHubCategoryRow(
                        icon = Icons.Rounded.Wallpaper,
                        accentColor = Color(0xFF06B6D4),
                        title = SettingsSubPage.WALLPAPERS_AND_FLUIDITY.titlePt,
                        summary = "${preferences.activeWallpaperPreset.titlePt} • ${preferences.refreshRateProfile.titlePt}",
                        onClick = { onOpenSubPage(SettingsSubPage.WALLPAPERS_AND_FLUIDITY) }
                    )
                    added = true
                }
                if (matches(SettingsSubPage.GESTURES_AND_QUICK_PANEL)) {
                    if (added) SettingsRowDivider()
                    SettingsHubCategoryRow(
                        icon = Icons.Rounded.Gesture,
                        accentColor = Color(0xFF10B981),
                        title = SettingsSubPage.GESTURES_AND_QUICK_PANEL.titlePt,
                        summary = "Baixo: ${preferences.swipeDownAction.titlePt}",
                        onClick = { onOpenSubPage(SettingsSubPage.GESTURES_AND_QUICK_PANEL) }
                    )
                }
            }
        }

        // GRUPO 3: PRIVACIDADE, ATUALIZAÇÃO & BACKUP
        val showG3 = matches(SettingsSubPage.PRIVACY_AND_HIDDEN) ||
            matches(SettingsSubPage.UPDATES_AND_BACKUP)

        if (showG3) {
            SettingsGroupLabel("Sistema, Segurança & Atualizações")
            ModernSettingsGroupCard {
                var added = false
                if (matches(SettingsSubPage.PRIVACY_AND_HIDDEN)) {
                    SettingsHubCategoryRow(
                        icon = Icons.Rounded.Security,
                        accentColor = Color(0xFFF59E0B),
                        title = SettingsSubPage.PRIVACY_AND_HIDDEN.titlePt,
                        summary = "${if (preferences.desktopLocked) "Tela bloqueada" else "Tela editável"} • $hiddenAppsCount apps ocultos",
                        onClick = { onOpenSubPage(SettingsSubPage.PRIVACY_AND_HIDDEN) }
                    )
                    added = true
                }
                if (matches(SettingsSubPage.UPDATES_AND_BACKUP)) {
                    if (added) SettingsRowDivider()
                    SettingsHubCategoryRow(
                        icon = Icons.Rounded.SystemUpdate,
                        accentColor = Color(0xFFEC4899),
                        title = SettingsSubPage.UPDATES_AND_BACKUP.titlePt,
                        summary = "Atualizar pelo app (v${BuildConfig.VERSION_NAME}) • Backup & Assistente",
                        badgeText = if (hasUpdateBadge) "ATUALIZAR" else null,
                        onClick = { onOpenSubPage(SettingsSubPage.UPDATES_AND_BACKUP) }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

// ============================================================================
// SUB-PÁGINA 1: TELA INICIAL & GAVETA
// ============================================================================
@Composable
private fun SubPageHomeAndDrawer(
    preferences: LauncherPreferences,
    onUpdatePreferences: ((LauncherPreferences) -> LauncherPreferences) -> Unit
) {
    SettingsGroupLabel("Modo Principal de Exibição")
    ModernSettingsGroupCard {
        HomeDisplayMode.entries.forEachIndexed { idx, mode ->
            if (idx > 0) SettingsRowDivider()
            ModernOptionRadioRow(
                title = mode.titlePt,
                subtitle = mode.subtitlePt,
                selected = preferences.homeDisplayMode == mode,
                onClick = { onUpdatePreferences { it.copy(homeDisplayMode = mode) } }
            )
        }
    }

    if (preferences.homeDisplayMode == HomeDisplayMode.HOME_ONLY_ALL_APPS) {
        SettingsGroupLabel("Navegação na Tela Inicial")
        ModernSettingsGroupCard {
            AllAppsScrollStyle.entries.forEachIndexed { idx, style ->
                if (idx > 0) SettingsRowDivider()
                ModernOptionRadioRow(
                    title = style.titlePt,
                    selected = preferences.allAppsScrollStyle == style,
                    onClick = { onUpdatePreferences { it.copy(allAppsScrollStyle = style) } }
                )
            }
        }
    }

    SettingsGroupLabel("Ordenação Automática ou Personalizada")
    ModernSettingsGroupCard {
        SortMode.entries.forEachIndexed { idx, mode ->
            if (idx > 0) SettingsRowDivider()
            ModernOptionRadioRow(
                title = mode.titlePt,
                selected = preferences.sortMode == mode,
                onClick = {
                    onUpdatePreferences { it.copy(sortMode = mode, drawerSortMode = mode) }
                }
            )
        }
    }

    SettingsGroupLabel("Elementos do Topo")
    ModernSettingsGroupCard {
        ModernSwitchTile(
            title = "Barra de Pesquisa Rápida",
            subtitle = "Exibe busca universal acima da grade de aplicativos",
            checked = preferences.showHomeSearchBar,
            onCheckedChange = { v -> onUpdatePreferences { it.copy(showHomeSearchBar = v) } }
        )
        SettingsRowDivider()
        ModernSwitchTile(
            title = "Cabeçalho Clássico de Relógio",
            subtitle = "Opcional caso você já utilize o Widget Relógio & Bateria Vorticis",
            checked = preferences.showHomeClockHeader,
            onCheckedChange = { v -> onUpdatePreferences { it.copy(showHomeClockHeader = v) } }
        )
    }
}

// ============================================================================
// SUB-PÁGINA 2: GRADE, ÍCONES & TIPOGRAFIA (COM PRÉVIA INTERATIVA AO VIVO!)
// ============================================================================
@Composable
private fun SubPageGridIconsLabels(
    preferences: LauncherPreferences,
    installedIconPacks: List<IconPackInfo>,
    onUpdatePreferences: ((LauncherPreferences) -> LauncherPreferences) -> Unit
) {
    SettingsGroupLabel("Prévia Interativa ao Vivo")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(Color(0xFF0F172A), Color(0xFF172554), Color(0xFF1E1B4B))
                )
            )
            .border(1.dp, Color(0xFFF97316).copy(alpha = 0.35f), RoundedCornerShape(24.dp))
            .padding(vertical = 14.dp, horizontal = 12.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.Top
    ) {
        val previewSamples = remember {
            listOf(
                AppItem(
                    componentKey = "com.sec.android.app.clockpackage/.Clock",
                    packageName = "com.sec.android.app.clockpackage",
                    activityName = "Clock",
                    originalLabel = "Relógio Samsung"
                ),
                AppItem(
                    componentKey = "com.samsung.android.calendar/.Calendar",
                    packageName = "com.samsung.android.calendar",
                    activityName = "Calendar",
                    originalLabel = "Calendário One UI"
                ),
                AppItem(
                    componentKey = "com.vorticis.suite/.Main",
                    packageName = "com.vorticis.suite",
                    activityName = "Main",
                    originalLabel = "Vorticis Suíte Empresarial"
                )
            )
        }
        val previewIconDp = (54f * preferences.iconScale).dp

        previewSamples.forEach { sample ->
            Box(modifier = Modifier.weight(1f)) {
                AnimatedAppIconTile(
                    app = sample,
                    iconSizeDp = previewIconDp,
                    iconShapeStyle = preferences.iconShapeStyle,
                    showLabel = preferences.showHomeLabels,
                    labelLineMode = preferences.labelLineMode,
                    labelFontSizeSp = preferences.labelFontSizeSp,
                    enableDynamicClockCalendar = preferences.enableDynamicClockCalendar,
                    enableAnimatedIcons = preferences.enableAnimatedIcons,
                    enableTouchPhysics = preferences.enableIconTouchPhysics,
                    onClick = {},
                    onLongClick = {}
                )
            }
        }
    }

    SettingsGroupLabel("Nomes & Tipografia")
    ModernSettingsGroupCard {
        LabelLineMode.entries.forEachIndexed { idx, mode ->
            if (idx > 0) SettingsRowDivider()
            ModernOptionRadioRow(
                title = mode.titlePt,
                subtitle = if (mode == LabelLineMode.TWO_LINES_CENTERED)
                    "Exibe nomes compostos em até 2 linhas centralizadas"
                else
                    "Trunca nomes longos em 1 única linha centralizada",
                selected = preferences.labelLineMode == mode,
                onClick = { onUpdatePreferences { it.copy(labelLineMode = mode) } }
            )
        }
        SettingsRowDivider()
        ModernSliderTile(
            title = "Tamanho da Fonte",
            valueLabel = "${preferences.labelFontSizeSp.roundToInt()} sp",
            value = preferences.labelFontSizeSp,
            valueRange = 10f..16f,
            steps = 5,
            onValueChange = { v ->
                onUpdatePreferences { it.copy(labelFontSizeSp = v.roundToInt().toFloat()) }
            }
        )
        SettingsRowDivider()
        ModernSwitchTile(
            title = "Exibir Nomes na Tela Inicial",
            checked = preferences.showHomeLabels,
            onCheckedChange = { v -> onUpdatePreferences { it.copy(showHomeLabels = v) } }
        )
        SettingsRowDivider()
        ModernSwitchTile(
            title = "Exibir Nomes na Gaveta de Apps",
            checked = preferences.showDrawerLabels,
            onCheckedChange = { v -> onUpdatePreferences { it.copy(showDrawerLabels = v) } }
        )
    }

    SettingsGroupLabel("Dimensões da Grade")
    ModernSettingsGroupCard {
        ModernStepperTile(
            title = "Colunas na Tela Inicial",
            subtitle = "Quantidade horizontal de apps por linha",
            value = preferences.homeColumns,
            range = 3..7,
            onValueChange = { v -> onUpdatePreferences { it.copy(homeColumns = v) } }
        )
        SettingsRowDivider()
        ModernStepperTile(
            title = "Linhas por Página",
            subtitle = "Quantidade vertical de linhas por página",
            value = preferences.homeRows,
            range = 4..8,
            onValueChange = { v -> onUpdatePreferences { it.copy(homeRows = v) } }
        )
        SettingsRowDivider()
        ModernStepperTile(
            title = "Colunas na Gaveta",
            value = preferences.drawerColumns,
            range = 3..6,
            onValueChange = { v -> onUpdatePreferences { it.copy(drawerColumns = v) } }
        )
        SettingsRowDivider()
        ModernSliderTile(
            title = "Escala dos Ícones",
            valueLabel = "${(preferences.iconScale * 100).roundToInt()}%",
            value = preferences.iconScale,
            valueRange = 0.75f..1.35f,
            steps = 11,
            onValueChange = { v -> onUpdatePreferences { it.copy(iconScale = v) } }
        )
    }

    SettingsGroupLabel("Formato, Ícones Dinâmicos & Animações")
    ModernSettingsGroupCard {
        IconShapeStyle.entries.forEachIndexed { idx, shape ->
            if (idx > 0) SettingsRowDivider()
            ModernOptionRadioRow(
                title = shape.titlePt,
                selected = preferences.iconShapeStyle == shape,
                onClick = { onUpdatePreferences { it.copy(iconShapeStyle = shape) } }
            )
        }
        SettingsRowDivider()
        ModernSwitchTile(
            title = "Relógio & Calendário Dinâmicos",
            subtitle = "Atualiza ponteiros e dia do mês em tempo real",
            checked = preferences.enableDynamicClockCalendar,
            onCheckedChange = { v -> onUpdatePreferences { it.copy(enableDynamicClockCalendar = v) } }
        )
        SettingsRowDivider()
        ModernSwitchTile(
            title = "Ícones Animados (Vetorial / Lottie / GIF)",
            subtitle = "Segure o dedo sobre qualquer app para escolher sua animação",
            checked = preferences.enableAnimatedIcons,
            onCheckedChange = { v -> onUpdatePreferences { it.copy(enableAnimatedIcons = v) } }
        )
        SettingsRowDivider()
        ModernSwitchTile(
            title = "Resposta Física ao Toque",
            checked = preferences.enableIconTouchPhysics,
            onCheckedChange = { v -> onUpdatePreferences { it.copy(enableIconTouchPhysics = v) } }
        )
    }

    SettingsGroupLabel("Pacotes de Ícones (Icon Packs)")
    ModernSettingsGroupCard {
        ModernOptionRadioRow(
            title = "Ícones Padrão do Sistema",
            selected = preferences.activeIconPackPackage.isBlank(),
            onClick = { onUpdatePreferences { it.copy(activeIconPackPackage = "") } }
        )
        installedIconPacks.forEach { pack ->
            SettingsRowDivider()
            ModernOptionRadioRow(
                title = pack.label,
                subtitle = pack.packageName,
                selected = preferences.activeIconPackPackage == pack.packageName,
                onClick = { onUpdatePreferences { it.copy(activeIconPackPackage = pack.packageName) } }
            )
        }
    }
}

// ============================================================================
// SUB-PÁGINA 3: PASTAS, DOCK & WIDGETS
// ============================================================================
@Composable
private fun SubPageFoldersDockWidgets(
    preferences: LauncherPreferences,
    onUpdatePreferences: ((LauncherPreferences) -> LauncherPreferences) -> Unit,
    onOpenCreateFolder: () -> Unit,
    onOpenAddWidget: () -> Unit,
    onToggleWidgetEditMode: () -> Unit
) {
    SettingsGroupLabel("Ações Rápidas de Organização")
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        FilledTonalButton(
            onClick = onOpenCreateFolder,
            enabled = !preferences.desktopLocked,
            modifier = Modifier.weight(1f)
        ) {
            Icon(Icons.Rounded.CreateNewFolder, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Nova Pasta")
        }
        FilledTonalButton(
            onClick = onOpenAddWidget,
            enabled = !preferences.desktopLocked,
            modifier = Modifier.weight(1f)
        ) {
            Icon(Icons.Rounded.Widgets, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Central Widgets")
        }
    }
    OutlinedButton(
        onClick = onToggleWidgetEditMode,
        enabled = !preferences.desktopLocked,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text("Exibir / Ocultar Botões de Redimensionar Widgets na Home")
    }

    SettingsGroupLabel("Estilo Visual das Pastas")
    ModernSettingsGroupCard {
        FolderPreviewStyle.entries.forEachIndexed { idx, style ->
            if (idx > 0) SettingsRowDivider()
            ModernOptionRadioRow(
                title = style.titlePt,
                selected = preferences.folderPreviewStyle == style,
                onClick = { onUpdatePreferences { it.copy(folderPreviewStyle = style) } }
            )
        }
    }

    SettingsGroupLabel("Dock Inferior")
    ModernSettingsGroupCard {
        ModernSwitchTile(
            title = "Exibir Dock Inferior",
            subtitle = "Barra fixa de favoritos na parte inferior da tela",
            checked = preferences.showDock,
            onCheckedChange = { v -> onUpdatePreferences { it.copy(showDock = v) } }
        )
        if (preferences.showDock) {
            SettingsRowDivider()
            ModernStepperTile(
                title = "Quantidade de Ícones no Dock",
                value = preferences.dockSlotCount,
                range = 3..7,
                onValueChange = { v -> onUpdatePreferences { it.copy(dockSlotCount = v) } }
            )
            SettingsRowDivider()
            ModernSwitchTile(
                title = "Mostrar Nomes no Dock",
                checked = preferences.showDockLabels,
                onCheckedChange = { v -> onUpdatePreferences { it.copy(showDockLabels = v) } }
            )
            DockStyle.entries.forEach { style ->
                SettingsRowDivider()
                ModernOptionRadioRow(
                    title = style.titlePt,
                    selected = preferences.dockStyle == style,
                    onClick = { onUpdatePreferences { it.copy(dockStyle = style) } }
                )
            }
        }
    }
}

// ============================================================================
// SUB-PÁGINA 4: WALLPAPERS ANIMADOS & FLUIDEZ 60HZ VSYNC
// ============================================================================
@Composable
private fun SubPageWallpapersAndFluidity(
    preferences: LauncherPreferences,
    isLiveWallpaperActive: Boolean,
    activeLiveWallpaperLabel: String?,
    onUpdatePreferences: ((LauncherPreferences) -> LauncherPreferences) -> Unit,
    onOpenWallpaperGallery: () -> Unit,
    onOpenSystemLiveWallpaperPicker: () -> Unit,
    onOpenStandardWallpaperPicker: () -> Unit
) {
    SettingsGroupLabel("Galeria de Wallpapers Animados")
    ModernSettingsGroupCard {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Tema Ativo: ${preferences.activeWallpaperPreset.titlePt}",
                color = Color(0xFFF97316),
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp
            )
            if (isLiveWallpaperActive) {
                Text(
                    text = "Live Wallpaper do Sistema: ${activeLiveWallpaperLabel ?: "Ativo"}",
                    color = Color(0xFF34D399),
                    fontSize = 12.sp
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Button(
                onClick = onOpenWallpaperGallery,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1D4ED8)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color.White)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Abrir Galeria Vorticis (6 Temas Animados)", color = Color.White, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = onOpenSystemLiveWallpaperPicker, modifier = Modifier.weight(1f)) {
                    Text("Live do Sistema", fontSize = 12.sp)
                }
                OutlinedButton(onClick = onOpenStandardWallpaperPicker, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.Palette, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Galeria Fotos", fontSize = 12.sp)
                }
            }
        }
        SettingsRowDivider()
        ModernSwitchTile(
            title = "Paralaxe Suave entre Páginas",
            checked = preferences.wallpaperParallax,
            onCheckedChange = { v -> onUpdatePreferences { it.copy(wallpaperParallax = v) } }
        )
        SettingsRowDivider()
        ModernSliderTile(
            title = "Escurecimento / Contraste AMOLED",
            valueLabel = "${(preferences.wallpaperDimAlpha * 100).roundToInt()}%",
            value = preferences.wallpaperDimAlpha,
            valueRange = 0f..0.70f,
            steps = 13,
            onValueChange = { v -> onUpdatePreferences { it.copy(wallpaperDimAlpha = v) } }
        )
    }

    SettingsGroupLabel("Cadência de Quadros & Fluidez (60Hz / 120Hz)")
    ModernSettingsGroupCard {
        RefreshRateProfile.entries.forEachIndexed { idx, profile ->
            if (idx > 0) SettingsRowDivider()
            ModernOptionRadioRow(
                title = profile.titlePt,
                subtitle = profile.subtitlePt,
                selected = preferences.refreshRateProfile == profile,
                onClick = {
                    onUpdatePreferences {
                        it.copy(
                            refreshRateProfile = profile,
                            highRefreshRate120Hz = profile == RefreshRateProfile.ADAPTIVE_120HZ
                        )
                    }
                }
            )
        }
    }
}

// ============================================================================
// SUB-PÁGINA 5: GESTOS & PAINEL RÁPIDO SAMSUNG
// ============================================================================
@Composable
private fun SubPageGesturesAndQuickPanel(
    preferences: LauncherPreferences,
    onUpdatePreferences: ((LauncherPreferences) -> LauncherPreferences) -> Unit,
    onRequestAddQuickSettingsTile: () -> Unit
) {
    SettingsGroupLabel("Área Expansível Samsung (Quick Panel)")
    ModernSettingsGroupCard {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Botão \"Config. Vorticis\" nos Acessos Rápidos",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 14.5.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Adicione um botão oficial na grade de botões rápidos da Samsung (ao lado do Wi-Fi e Lanterna) para abrir as configurações do Vorticis de qualquer lugar.",
                color = Color(0xFF94A3B8),
                fontSize = 12.sp
            )
            Spacer(modifier = Modifier.height(10.dp))
            FilledTonalButton(
                onClick = onRequestAddQuickSettingsTile,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.DashboardCustomize, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Adicionar aos Acessos Rápidos Samsung")
            }
        }
    }

    SettingsGroupLabel("Gestos estilo Nova Launcher")
    ModernSettingsGroupCard {
        ModernGestureDropdownTile(
            title = "Deslizar para Cima",
            subtitle = "Gesto vertical subindo na Tela Inicial",
            current = preferences.swipeUpAction,
            onSelect = { act -> onUpdatePreferences { it.copy(swipeUpAction = act) } }
        )
        SettingsRowDivider()
        ModernGestureDropdownTile(
            title = "Deslizar para Baixo",
            subtitle = "Ideal para abrir notificações sem esticar o dedo até o topo",
            current = preferences.swipeDownAction,
            onSelect = { act -> onUpdatePreferences { it.copy(swipeDownAction = act) } }
        )
        SettingsRowDivider()
        ModernGestureDropdownTile(
            title = "Duplo Toque na Tela Inicial",
            subtitle = "Toque rápido duas vezes em uma área livre",
            current = preferences.doubleTapAction,
            onSelect = { act -> onUpdatePreferences { it.copy(doubleTapAction = act) } }
        )
    }
}

@Composable
private fun ModernGestureDropdownTile(
    title: String,
    subtitle: String,
    current: GestureAction,
    onSelect: (GestureAction) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expanded = true }
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = Color.White, fontSize = 14.5.sp, fontWeight = FontWeight.Medium)
            Text(subtitle, color = Color(0xFF94A3B8), fontSize = 11.5.sp)
        }
        Spacer(modifier = Modifier.width(8.dp))
        Box {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF1E293B))
                    .border(1.dp, Color(0xFF3B82F6).copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(
                    text = current.titlePt,
                    color = Color(0xFF60A5FA),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                GestureAction.entries.forEach { action ->
                    DropdownMenuItem(
                        text = { Text(action.titlePt) },
                        onClick = {
                            expanded = false
                            onSelect(action)
                        }
                    )
                }
            }
        }
    }
}

// ============================================================================
// SUB-PÁGINA 6: PRIVACIDADE & APLICATIVOS OCULTOS
// ============================================================================
@Composable
private fun SubPagePrivacyAndHidden(
    preferences: LauncherPreferences,
    hiddenApps: List<AppItem>,
    onUpdatePreferences: ((LauncherPreferences) -> LauncherPreferences) -> Unit,
    onUnhideApp: (AppItem) -> Unit,
    onLaunchHiddenApp: (AppItem) -> Unit
) {
    SettingsGroupLabel("Proteção de Layout")
    ModernSettingsGroupCard {
        ModernSwitchTile(
            title = "Bloquear Tela Inicial",
            subtitle = "Impede alterações acidentais em nomes, pastas, posições e widgets",
            checked = preferences.desktopLocked,
            onCheckedChange = { v -> onUpdatePreferences { it.copy(desktopLocked = v) } }
        )
    }

    SettingsGroupLabel("Aplicativos Ocultos (${hiddenApps.size})")
    ModernSettingsGroupCard {
        if (hiddenApps.isEmpty()) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(
                    text = "Nenhum aplicativo oculto",
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Para ocultar qualquer app da grade e da gaveta, segure o toque sobre ele e toque em \"Ocultar\".",
                    color = Color(0xFF94A3B8),
                    fontSize = 12.sp
                )
            }
        } else {
            hiddenApps.forEachIndexed { idx, app ->
                if (idx > 0) SettingsRowDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onLaunchHiddenApp(app) }
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(app.displayLabel, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        Text("Toque no nome para abrir • ${app.packageName}", color = Color(0xFF94A3B8), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    OutlinedButton(onClick = { onUnhideApp(app) }) {
                        Text("Reexibir", fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

// ============================================================================
// SUB-PÁGINA 7: ATUALIZAÇÃO INTERNA DO APP, BACKUP & ASSISTENTE INICIAL
// ============================================================================
@Composable
private fun SubPageUpdatesAndBackup(
    updateState: UpdateUiState,
    canInstallPackages: Boolean,
    onCheckForUpdates: () -> Unit,
    onDownloadUpdate: (RemoteReleaseInfo) -> Unit,
    onInstallUpdate: (useFallback: Boolean) -> Unit,
    onOpenInstallPermission: () -> Unit,
    onOpenSamsungSecuritySettings: () -> Unit,
    onExportBackupClick: () -> Unit,
    onImportBackupClick: () -> Unit,
    onReopenOnboardingWizard: () -> Unit
) {
    SettingsGroupLabel("Atualização Direta do Vorticis Launcher")
    ModernSettingsGroupCard {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF1D4ED8).copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.SystemUpdate, contentDescription = null, tint = Color(0xFF60A5FA))
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Versão Instalada: v${BuildConfig.VERSION_NAME}",
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp
                    )
                    Text(
                        text = if (canInstallPackages)
                            "✓ Permissão de atualização direta concedida"
                        else
                            "Permissão de instalação direta será solicitada ao atualizar",
                        color = if (canInstallPackages) Color(0xFF34D399) else Color(0xFFFBBF24),
                        fontSize = 11.5.sp
                    )
                }
            }

            if (!canInstallPackages) {
                OutlinedButton(
                    onClick = onOpenInstallPermission,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Autorizar Atualizações Internas pelo Vorticis", fontSize = 12.5.sp)
                }
            }

            when (updateState) {
                is UpdateUiState.Idle -> {
                    FilledTonalButton(
                        onClick = onCheckForUpdates,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Verificar Nova Versão no GitHub")
                    }
                }

                is UpdateUiState.Checking -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("Consultando lançamentos oficiais...", color = Color(0xFFCBD5E1), fontSize = 13.sp)
                    }
                }

                is UpdateUiState.UpToDate -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF064E3B).copy(alpha = 0.4f))
                            .padding(12.dp)
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Color(0xFF34D399))
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Você já está na versão mais recente (v${updateState.currentVersion})!",
                            color = Color(0xFFD1FAE5),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    OutlinedButton(onClick = onCheckForUpdates, modifier = Modifier.fillMaxWidth()) {
                        Text("Verificar Novamente")
                    }
                }

                is UpdateUiState.ReleaseBuilding -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF1E293B))
                            .padding(12.dp)
                    ) {
                        Text(
                            text = "Versão ${updateState.tagName} em compilação no GitHub!",
                            color = Color(0xFFFDBA74),
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "O GitHub Actions está anexando o APK desta nova versão (leva ~2 minutos). Toque em Verificar Novamente em instantes.",
                            color = Color(0xFFCBD5E1),
                            fontSize = 12.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        FilledTonalButton(onClick = onCheckForUpdates, modifier = Modifier.fillMaxWidth()) {
                            Text("Verificar Novamente")
                        }
                    }
                }

                is UpdateUiState.UpdateAvailable -> {
                    val rel = updateState.release
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF1E293B))
                            .border(1.dp, Color(0xFFF97316).copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Nova Versão Disponível: ${rel.tagName}",
                            color = Color(0xFFF97316),
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp
                        )
                        if (rel.notes.isNotBlank()) {
                            Text(
                                text = rel.notes.take(420),
                                color = Color(0xFFCBD5E1),
                                fontSize = 12.sp,
                                lineHeight = 17.sp
                            )
                        }
                        Button(
                            onClick = { onDownloadUpdate(rel) },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF97316)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, tint = Color(0xFF1A0700))
                            Spacer(modifier = Modifier.width(8.dp))
                            val sizeMb = String.format(Locale.US, "%.1f", rel.apkSizeBytes / (1024f * 1024f))
                            Text(
                                text = "Baixar e Verificar Atualização ($sizeMb MB)",
                                color = Color(0xFF1A0700),
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }

                is UpdateUiState.Downloading -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF1E293B))
                            .padding(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Baixando ${updateState.release.tagName}...",
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.5.sp
                            )
                            Text(
                                text = "${(updateState.progress * 100).roundToInt()}%",
                                color = Color(0xFFF97316),
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { updateState.progress },
                            color = Color(0xFFF97316),
                            trackColor = Color.White.copy(alpha = 0.14f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = String.format(
                                Locale.US,
                                "%.2f MB de %.2f MB • Validando SHA-256...",
                                updateState.downloadedMb,
                                updateState.totalMb
                            ),
                            color = Color(0xFF94A3B8),
                            fontSize = 11.5.sp
                        )
                    }
                }

                is UpdateUiState.ReadyToInstall -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF064E3B).copy(alpha = 0.35f))
                            .border(1.dp, Color(0xFF34D399).copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "APK ${updateState.release.tagName} Verificado e Pronto!",
                            color = Color(0xFF34D399),
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.5.sp
                        )
                        Text(
                            text = buildString {
                                append("✓ Pacote íntegro")
                                if (updateState.sha256Verified) append(" • ✓ Hash SHA-256 autêntico")
                                if (updateState.signatureVerified) append(" • ✓ Assinatura compatível")
                            },
                            color = Color(0xFFD1FAE5),
                            fontSize = 12.sp
                        )
                        Button(
                            onClick = { onInstallUpdate(false) },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (updateState.needsInstallPermission)
                                    "1. Autorizar & Instalar Agora"
                                else
                                    "Instalar Atualização Agora",
                                color = Color(0xFF022C22),
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        OutlinedButton(
                            onClick = { onInstallUpdate(true) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Usar Instalador Padrão do Sistema (Alternativo)", fontSize = 11.5.sp)
                        }
                    }
                }

                is UpdateUiState.Installing -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Preparando instalação segura da versão ${updateState.release.tagName}... Confirme na tela do Android.",
                            color = Color.White,
                            fontSize = 13.sp
                        )
                    }
                }

                is UpdateUiState.Error -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF450A0A).copy(alpha = 0.55f))
                            .border(1.dp, Color(0xFFF87171).copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = updateState.message,
                            color = Color(0xFFFECACA),
                            fontSize = 12.5.sp,
                            lineHeight = 17.sp
                        )
                        if (updateState.isSamsungAutoBlockerHint) {
                            FilledTonalButton(
                                onClick = onOpenSamsungSecuritySettings,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Abrir Segurança e Privacidade (Bloqueador Automático)", fontSize = 12.sp)
                            }
                        }
                        if (!updateState.readyApkPath.isNullOrBlank()) {
                            Button(
                                onClick = { onInstallUpdate(false) },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF97316)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Tentar Instalar Novamente (Sem Rebaixar)", color = Color(0xFF1A0700), fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { onInstallUpdate(true) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Usar Instalador Alternativo do Sistema", fontSize = 12.sp)
                            }
                        } else {
                            OutlinedButton(onClick = onCheckForUpdates, modifier = Modifier.fillMaxWidth()) {
                                Text("Tentar Verificar Novamente")
                            }
                        }
                    }
                }
            }
        }
    }

    SettingsGroupLabel("Backup & Restauração (JSON)")
    ModernSettingsGroupCard {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Salve ou restaure todas as suas pastas, nomes personalizados, posições, ícones animados e ajustes.",
                color = Color(0xFF94A3B8),
                fontSize = 12.sp
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                FilledTonalButton(onClick = onExportBackupClick, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Exportar")
                }
                OutlinedButton(onClick = onImportBackupClick, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Restaurar")
                }
            }
        }
    }

    SettingsGroupLabel("Configuração Guiada")
    ModernSettingsGroupCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onReopenOnboardingWizard)
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Reabrir Assistente de Configuração Inicial", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.5.sp)
                Text("Refazer o passo a passo guiado de pós-instalação", color = Color(0xFF94A3B8), fontSize = 12.sp)
            }
        }
    }
}
