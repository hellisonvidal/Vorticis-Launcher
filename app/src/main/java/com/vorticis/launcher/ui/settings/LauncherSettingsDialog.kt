package com.vorticis.launcher.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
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
import com.vorticis.launcher.model.RefreshRateProfile
import com.vorticis.launcher.model.SortMode
import com.vorticis.launcher.system.SamsungSystemHelper
import kotlin.math.roundToInt

/**
 * Central de Configurações do Vorticis Launcher inspirada no Nova Launcher e otimizada para Samsung One UI.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LauncherSettingsDialog(
    preferences: LauncherPreferences,
    hiddenApps: List<AppItem>,
    installedIconPacks: List<IconPackInfo>,
    isDefaultLauncher: Boolean,
    isLiveWallpaperActive: Boolean,
    activeLiveWallpaperLabel: String?,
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
    onImportBackupClick: () -> Unit
) {
    val context = LocalContext.current
    val deviceSummary = remember { SamsungSystemHelper.getDeviceSummary(context) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Color(0xFF070C1A)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                // Barra Superior
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Configurações Vorticis",
                            style = MaterialTheme.typography.headlineSmall.copy(
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold
                            )
                        )
                        Text(
                            text = deviceSummary,
                            color = Color(0xFF38E8FF),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Fechar",
                            tint = Color.White
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Banner Definir Launcher Padrão & Botão nos Acessos Rápidos Samsung
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color(0xFF1E3A8A).copy(alpha = 0.45f))
                            .border(1.dp, Color(0xFFF97316).copy(alpha = 0.45f), RoundedCornerShape(20.dp))
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Integração Rápida Samsung One UI",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        Text(
                            text = "Adicione o botão \"Config. Vorticis\" na área expansível de Acessos Rápidos da Samsung para abrir estes ajustes de qualquer tela.",
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 12.sp
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            FilledTonalButton(
                                onClick = onRequestAddQuickSettingsTile,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("+ Acessos Rápidos", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            if (!isDefaultLauncher) {
                                Button(
                                    onClick = onRequestSetDefaultLauncher,
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF97316)),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Definir Padrão", color = Color(0xFF1A0800), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    // 1. Modo da Tela Inicial & Organização Automática
                    SettingsSectionCard(
                        icon = Icons.Rounded.Home,
                        title = "Modo da Tela Inicial & Ordenação"
                    ) {
                        Text(
                            text = "Estilo de Exibição",
                            color = Color(0xFFCBD5E1),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(6.dp))

                        HomeDisplayMode.entries.forEach { mode ->
                            val selected = preferences.homeDisplayMode == mode
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        if (selected) Color(0xFF0E4A7B).copy(alpha = 0.65f)
                                        else Color(0xFF1E293B).copy(alpha = 0.55f)
                                    )
                                    .border(
                                        width = 1.dp,
                                        color = if (selected) Color(0xFF38E8FF) else Color.Transparent,
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .clickable {
                                        onUpdatePreferences { it.copy(homeDisplayMode = mode) }
                                    }
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = mode.titlePt,
                                        color = Color.White,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.sp
                                    )
                                    Text(
                                        text = mode.subtitlePt,
                                        color = Color(0xFFCBD5E1),
                                        fontSize = 11.5.sp
                                    )
                                }
                            }
                        }

                        if (preferences.homeDisplayMode == HomeDisplayMode.HOME_ONLY_ALL_APPS) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Navegação no modo Tudo na Tela Inicial",
                                color = Color(0xFFCBD5E1),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                AllAppsScrollStyle.entries.forEach { style ->
                                    FilterChip(
                                        selected = preferences.allAppsScrollStyle == style,
                                        onClick = {
                                            onUpdatePreferences { it.copy(allAppsScrollStyle = style) }
                                        },
                                        label = { Text(style.titlePt, fontSize = 12.sp) }
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Organização da Tela Inicial",
                            color = Color(0xFFCBD5E1),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            SortMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = preferences.sortMode == mode,
                                    onClick = {
                                        onUpdatePreferences { it.copy(sortMode = mode) }
                                    },
                                    label = { Text(mode.titlePt, fontSize = 12.sp) }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        SettingsSwitchRow(
                            title = "Exibir Relógio e Data no Topo",
                            checked = preferences.showHomeClockHeader,
                            onCheckedChange = { v -> onUpdatePreferences { it.copy(showHomeClockHeader = v) } }
                        )
                        SettingsSwitchRow(
                            title = "Exibir Barra de Pesquisa na Tela Inicial",
                            checked = preferences.showHomeSearchBar,
                            onCheckedChange = { v -> onUpdatePreferences { it.copy(showHomeSearchBar = v) } }
                        )
                    }

                    // 2. Nomes dos Apps (1 ou 2 Linhas Centralizadas) & Grade
                    SettingsSectionCard(
                        icon = Icons.Rounded.GridView,
                        title = "Grade, Tamanho & Nomes dos Apps"
                    ) {
                        Text(
                            text = "Formato dos Nomes dos Aplicativos",
                            color = Color(0xFFCBD5E1),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            LabelLineMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = preferences.labelLineMode == mode,
                                    onClick = {
                                        onUpdatePreferences { it.copy(labelLineMode = mode) }
                                    },
                                    label = { Text(mode.titlePt, fontSize = 12.sp) }
                                )
                            }
                        }
                        Text(
                            text = "Dica: Segure o toque sobre qualquer aplicativo para editar seu nome individualmente.",
                            color = Color(0xFF94A3B8),
                            fontSize = 11.5.sp,
                            modifier = Modifier.padding(top = 4.dp)
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        SettingsSliderRow(
                            label = "Colunas da Tela Inicial: ${preferences.homeColumns}",
                            value = preferences.homeColumns.toFloat(),
                            valueRange = 3f..7f,
                            steps = 3,
                            onValueChange = { v ->
                                onUpdatePreferences { it.copy(homeColumns = v.roundToInt()) }
                            }
                        )
                        SettingsSliderRow(
                            label = "Linhas por Página: ${preferences.homeRows}",
                            value = preferences.homeRows.toFloat(),
                            valueRange = 4f..8f,
                            steps = 3,
                            onValueChange = { v ->
                                onUpdatePreferences { it.copy(homeRows = v.roundToInt()) }
                            }
                        )
                        SettingsSliderRow(
                            label = "Colunas da Gaveta: ${preferences.drawerColumns}",
                            value = preferences.drawerColumns.toFloat(),
                            valueRange = 3f..6f,
                            steps = 2,
                            onValueChange = { v ->
                                onUpdatePreferences { it.copy(drawerColumns = v.roundToInt()) }
                            }
                        )
                        SettingsSliderRow(
                            label = "Tamanho dos Ícones: ${(preferences.iconScale * 100).roundToInt()}%",
                            value = preferences.iconScale,
                            valueRange = 0.75f..1.35f,
                            steps = 11,
                            onValueChange = { v ->
                                onUpdatePreferences { it.copy(iconScale = v) }
                            }
                        )
                        SettingsSliderRow(
                            label = "Tamanho da Fonte: ${preferences.labelFontSizeSp.roundToInt()} sp",
                            value = preferences.labelFontSizeSp,
                            valueRange = 10f..16f,
                            steps = 5,
                            onValueChange = { v ->
                                onUpdatePreferences { it.copy(labelFontSizeSp = v.roundToInt().toFloat()) }
                            }
                        )

                        SettingsSwitchRow(
                            title = "Mostrar Nomes na Tela Inicial",
                            checked = preferences.showHomeLabels,
                            onCheckedChange = { v -> onUpdatePreferences { it.copy(showHomeLabels = v) } }
                        )
                        SettingsSwitchRow(
                            title = "Mostrar Nomes na Gaveta de Apps",
                            checked = preferences.showDrawerLabels,
                            onCheckedChange = { v -> onUpdatePreferences { it.copy(showDrawerLabels = v) } }
                        )
                    }

                    // 3. Aparência, Formato Samsung Squircle, Ícones Animados & Icon Packs
                    SettingsSectionCard(
                        icon = Icons.Rounded.Palette,
                        title = "Ícones Animados, Formatos & Icon Packs"
                    ) {
                        SettingsSwitchRow(
                            title = "Relógio e Calendário Dinâmicos em Tempo Real",
                            subtitle = "Atualiza ponteiros e dia do mês ao vivo",
                            checked = preferences.enableDynamicClockCalendar,
                            onCheckedChange = { v ->
                                onUpdatePreferences { it.copy(enableDynamicClockCalendar = v) }
                            }
                        )
                        SettingsSwitchRow(
                            title = "Habilitar Ícones Animados (Vetorial / Lottie / GIF)",
                            subtitle = "Segure o toque em um app → Editar Nome & Ícone Animado",
                            checked = preferences.enableAnimatedIcons,
                            onCheckedChange = { v ->
                                onUpdatePreferences { it.copy(enableAnimatedIcons = v) }
                            }
                        )
                        SettingsSwitchRow(
                            title = "Física de Toque Fluida (Mola 120Hz)",
                            checked = preferences.enableIconTouchPhysics,
                            onCheckedChange = { v ->
                                onUpdatePreferences { it.copy(enableIconTouchPhysics = v) }
                            }
                        )

                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Formato dos Ícones",
                            color = Color(0xFFCBD5E1),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            IconShapeStyle.entries.forEach { shape ->
                                FilterChip(
                                    selected = preferences.iconShapeStyle == shape,
                                    onClick = {
                                        onUpdatePreferences { it.copy(iconShapeStyle = shape) }
                                    },
                                    label = { Text(shape.titlePt, fontSize = 12.sp) }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Pacote de Ícones (Icon Packs Compatíveis com Nova)",
                            color = Color(0xFFCBD5E1),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(
                                selected = preferences.activeIconPackPackage.isBlank(),
                                onClick = {
                                    onUpdatePreferences { it.copy(activeIconPackPackage = "") }
                                },
                                label = { Text("Padrão do Sistema") }
                            )
                            installedIconPacks.forEach { pack ->
                                FilterChip(
                                    selected = preferences.activeIconPackPackage == pack.packageName,
                                    onClick = {
                                        onUpdatePreferences { it.copy(activeIconPackPackage = pack.packageName) }
                                    },
                                    label = { Text(pack.label) }
                                )
                            }
                        }
                        if (installedIconPacks.isEmpty()) {
                            Text(
                                text = "Nenhum Icon Pack externo detectado. Instale qualquer Icon Pack da Play Store compatível com Nova Launcher para vê-lo aqui.",
                                color = Color(0xFF94A3B8),
                                fontSize = 11.5.sp,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                    }

                    // 4. Papéis de Parede Animados & Fluidez 60Hz / 120Hz VSYNC
                    SettingsSectionCard(
                        icon = Icons.Rounded.Wallpaper,
                        title = "Wallpapers Animados & Fluidez 60Hz VSYNC"
                    ) {
                        Text(
                            text = "Tema Ativo: ${preferences.activeWallpaperPreset.titlePt}",
                            color = Color(0xFFF97316),
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (isLiveWallpaperActive) {
                            Text(
                                text = "Live Wallpaper do Sistema: ${activeLiveWallpaperLabel ?: "Em execução"}",
                                color = Color(0xFF34D399),
                                fontSize = 11.5.sp
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))

                        FilledTonalButton(
                            onClick = {
                                onDismiss()
                                onOpenWallpaperGallery()
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Abrir Galeria de 6 Wallpapers Animados")
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedButton(
                                onClick = onOpenSystemLiveWallpaperPicker,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Live Wallpapers", fontSize = 12.sp)
                            }
                            OutlinedButton(
                                onClick = onOpenStandardWallpaperPicker,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Galeria / Padrão", fontSize = 12.sp)
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Perfil de Fluidez & Taxa de Quadros",
                            color = Color(0xFFCBD5E1),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        RefreshRateProfile.entries.forEach { profile ->
                            val selected = preferences.refreshRateProfile == profile
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 3.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (selected) Color(0xFF1D4ED8).copy(alpha = 0.5f)
                                        else Color(0xFF1E293B)
                                    )
                                    .border(
                                        1.dp,
                                        if (selected) Color(0xFFF97316) else Color.Transparent,
                                        RoundedCornerShape(12.dp)
                                    )
                                    .clickable {
                                        onUpdatePreferences {
                                            it.copy(
                                                refreshRateProfile = profile,
                                                highRefreshRate120Hz = profile == RefreshRateProfile.ADAPTIVE_120HZ
                                            )
                                        }
                                    }
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(profile.titlePt, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                    Text(profile.subtitlePt, color = Color(0xFF94A3B8), fontSize = 11.sp)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        SettingsSwitchRow(
                            title = "Efeito de Paralaxe ao Deslizar Páginas",
                            checked = preferences.wallpaperParallax,
                            onCheckedChange = { v ->
                                onUpdatePreferences { it.copy(wallpaperParallax = v) }
                            }
                        )
                        SettingsSliderRow(
                            label = "Contraste / Escurecimento sobre o Papel de Parede: ${(preferences.wallpaperDimAlpha * 100).roundToInt()}%",
                            value = preferences.wallpaperDimAlpha,
                            valueRange = 0f..0.70f,
                            steps = 13,
                            onValueChange = { v ->
                                onUpdatePreferences { it.copy(wallpaperDimAlpha = v) }
                            }
                        )
                    }

                    // 5. Pastas, Dock & Widgets
                    SettingsSectionCard(
                        icon = Icons.Rounded.Widgets,
                        title = "Pastas, Dock & Widgets"
                    ) {
                        Text(
                            text = "Estilo Visual das Pastas (Nova Style)",
                            color = Color(0xFFCBD5E1),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FolderPreviewStyle.entries.forEach { style ->
                                FilterChip(
                                    selected = preferences.folderPreviewStyle == style,
                                    onClick = {
                                        onUpdatePreferences { it.copy(folderPreviewStyle = style) }
                                    },
                                    label = { Text(style.titlePt, fontSize = 12.sp) }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            FilledTonalButton(
                                onClick = {
                                    onDismiss()
                                    onOpenCreateFolder()
                                },
                                enabled = !preferences.desktopLocked,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.CreateNewFolder, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Nova Pasta", fontSize = 12.sp)
                            }
                            FilledTonalButton(
                                onClick = {
                                    onDismiss()
                                    onOpenAddWidget()
                                },
                                enabled = !preferences.desktopLocked,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Widgets, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Novo Widget", fontSize = 12.sp)
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedButton(
                            onClick = {
                                onToggleWidgetEditMode()
                                onDismiss()
                            },
                            enabled = !preferences.desktopLocked,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Alternar Controles de Redimensionamento de Widgets")
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                        Spacer(modifier = Modifier.height(8.dp))

                        SettingsSwitchRow(
                            title = "Exibir Dock Inferior",
                            checked = preferences.showDock,
                            onCheckedChange = { v -> onUpdatePreferences { it.copy(showDock = v) } }
                        )
                        if (preferences.showDock) {
                            SettingsSliderRow(
                                label = "Ícones no Dock: ${preferences.dockSlotCount}",
                                value = preferences.dockSlotCount.toFloat(),
                                valueRange = 3f..7f,
                                steps = 3,
                                onValueChange = { v ->
                                    onUpdatePreferences { it.copy(dockSlotCount = v.roundToInt()) }
                                }
                            )
                            SettingsSwitchRow(
                                title = "Mostrar Nomes no Dock",
                                checked = preferences.showDockLabels,
                                onCheckedChange = { v -> onUpdatePreferences { it.copy(showDockLabels = v) } }
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                DockStyle.entries.forEach { style ->
                                    FilterChip(
                                        selected = preferences.dockStyle == style,
                                        onClick = {
                                            onUpdatePreferences { it.copy(dockStyle = style) }
                                        },
                                        label = { Text(style.titlePt, fontSize = 12.sp) }
                                    )
                                }
                            }
                        }
                    }

                    // 6. Gestos Estilo Nova Launcher
                    SettingsSectionCard(
                        icon = Icons.Rounded.Gesture,
                        title = "Gestos na Tela Inicial (Nova Launcher)"
                    ) {
                        GestureSelectorRow(
                            gestureLabel = "Deslizar para Cima",
                            currentAction = preferences.swipeUpAction,
                            onSelect = { action ->
                                onUpdatePreferences { it.copy(swipeUpAction = action) }
                            }
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        GestureSelectorRow(
                            gestureLabel = "Deslizar para Baixo",
                            currentAction = preferences.swipeDownAction,
                            onSelect = { action ->
                                onUpdatePreferences { it.copy(swipeDownAction = action) }
                            }
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        GestureSelectorRow(
                            gestureLabel = "Duplo Toque na Tela",
                            currentAction = preferences.doubleTapAction,
                            onSelect = { action ->
                                onUpdatePreferences { it.copy(doubleTapAction = action) }
                            }
                        )

                        val usesAmoledSleep = preferences.doubleTapAction == GestureAction.LOCK_SCREEN ||
                            preferences.swipeUpAction == GestureAction.LOCK_SCREEN ||
                            preferences.swipeDownAction == GestureAction.LOCK_SCREEN

                        if (usesAmoledSleep) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Modo Descanso AMOLED: apaga 100% dos pixels e reduz o brilho ao mínimo instantaneamente sem exigir permissões restritas (toque duas vezes para despertar).",
                                color = Color(0xFF94A3B8),
                                fontSize = 11.5.sp
                            )
                        }
                    }

                    // 7. Aplicativos Ocultos
                    SettingsSectionCard(
                        icon = Icons.Rounded.Visibility,
                        title = "Aplicativos Ocultos (${hiddenApps.size})"
                    ) {
                        if (hiddenApps.isEmpty()) {
                            Text(
                                text = "Nenhum aplicativo oculto no momento. Segure o toque em um app e escolha \"Ocultar Aplicativo\".",
                                color = Color(0xFF94A3B8),
                                fontSize = 12.5.sp
                            )
                        } else {
                            hiddenApps.forEach { app ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0xFF1E293B))
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = app.displayLabel,
                                        color = Color.White,
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable {
                                                onDismiss()
                                                onLaunchHiddenApp(app)
                                            }
                                    )
                                    OutlinedButton(onClick = { onUnhideApp(app) }) {
                                        Text("Reexibir", fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }

                    // 8. Bloqueio da Área de Trabalho & Backup / Restauração
                    SettingsSectionCard(
                        icon = Icons.Rounded.Lock,
                        title = "Bloqueio & Backup / Restauração"
                    ) {
                        SettingsSwitchRow(
                            title = "Bloquear Tela Inicial (Evitar Mudanças Acidentais)",
                            subtitle = "Impede renomear, mover ou remover pastas, apps e widgets",
                            checked = preferences.desktopLocked,
                            onCheckedChange = { v ->
                                onUpdatePreferences { it.copy(desktopLocked = v) }
                            }
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            FilledTonalButton(
                                onClick = onExportBackupClick,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Fazer Backup", fontSize = 12.sp)
                            }
                            OutlinedButton(
                                onClick = onImportBackupClick,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Restaurar", fontSize = 12.sp)
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = {
                                onDismiss()
                                onReopenOnboardingWizard()
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Reabrir Assistente de Configuração Inicial", fontSize = 12.5.sp)
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionCard(
    icon: ImageVector,
    title: String,
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Color(0xFF0F172A))
            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(22.dp))
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color(0xFF38E8FF),
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = title,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        content()
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, color = Color.White, fontSize = 14.sp)
            if (subtitle != null) {
                Text(text = subtitle, color = Color(0xFF94A3B8), fontSize = 11.5.sp)
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SettingsSliderRow(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            color = Color(0xFFE2E8F0),
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium
        )
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = steps
        )
    }
}

@Composable
private fun GestureSelectorRow(
    gestureLabel: String,
    currentAction: GestureAction,
    onSelect: (GestureAction) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF1E293B))
            .clickable { expanded = true }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = gestureLabel,
            color = Color.White,
            fontWeight = FontWeight.Medium,
            fontSize = 14.sp
        )
        Box {
            Text(
                text = currentAction.titlePt,
                color = Color(0xFF38E8FF),
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold
            )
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
