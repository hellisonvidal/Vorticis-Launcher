package com.vorticis.launcher.ui.home

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.os.SystemClock
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vorticis.launcher.model.AllAppsScrollStyle
import com.vorticis.launcher.model.AppItem
import com.vorticis.launcher.model.BuiltInWidgetType
import com.vorticis.launcher.model.FolderItem
import com.vorticis.launcher.model.HomeDisplayMode
import com.vorticis.launcher.model.HomeGridEntry
import com.vorticis.launcher.model.LauncherPreferences
import com.vorticis.launcher.model.LiveWallpaperPreset
import com.vorticis.launcher.model.WidgetEntry
import com.vorticis.launcher.ui.components.AnimatedAppIconTile
import com.vorticis.launcher.ui.components.BuiltInWidgetsColumn
import com.vorticis.launcher.ui.components.DockBar
import com.vorticis.launcher.ui.components.FolderGridTile
import com.vorticis.launcher.ui.components.HomeTopHeader
import com.vorticis.launcher.ui.components.PinnedWidgetsColumn
import com.vorticis.launcher.ui.components.VorticisAnimatedWallpaperLayer
import com.vorticis.launcher.wallpaper.VorticisWallpaperRenderer
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

/**
 * Tela Inicial principal otimizada para fluidez a 60Hz VSYNC:
 * - Pager com snap rápido (threshold 20% + mola sem rebote residual)
 * - Camada integrada com os 6 Papéis de Parede Animados Vorticis + suporte a Live Wallpapers do sistema
 * - Suporte aos 5 Widgets integrados Vorticis + Widgets externos Android
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreenContent(
    homeEntries: List<HomeGridEntry>,
    visibleApps: List<AppItem>,
    dockSlots: List<AppItem?>,
    widgets: List<WidgetEntry>,
    preferences: LauncherPreferences,
    iconSizeDp: Dp,
    appWidgetHost: AppWidgetHost,
    appWidgetManager: AppWidgetManager,
    widgetEditMode: Boolean,
    onAppClick: (AppItem) -> Unit,
    onAppLongClick: (AppItem) -> Unit,
    onFolderClick: (FolderItem) -> Unit,
    onFolderLongClick: (FolderItem) -> Unit,
    onEmptyDockSlotClick: (Int) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenWallpaperGallery: () -> Unit,
    onOpenLauncherSettings: () -> Unit,
    onBackgroundLongPress: () -> Unit,
    onSwipeUpGesture: () -> Unit,
    onSwipeDownGesture: () -> Unit,
    onDoubleTapGesture: () -> Unit,
    onWallpaperParallaxChange: (windowToken: android.os.IBinder?, normalizedOffset: Float, pageCount: Int) -> Unit,
    onWallpaperTap: (windowToken: android.os.IBinder?, x: Int, y: Int) -> Unit,
    onRemoveBuiltInWidget: (BuiltInWidgetType) -> Unit,
    onSaveQuickNote: (String) -> Unit,
    onResizeWidget: (appWidgetId: Int, deltaDp: Int) -> Unit,
    onRemoveWidget: (appWidgetId: Int) -> Unit
) {
    val hostView = LocalView.current
    val coroutineScope = rememberCoroutineScope()

    val useVerticalHomeGrid = preferences.homeDisplayMode == HomeDisplayMode.HOME_ONLY_ALL_APPS &&
        preferences.allAppsScrollStyle == AllAppsScrollStyle.VERTICAL_SCROLL

    val itemsPerPage = (preferences.homeColumns.coerceIn(3, 7) * preferences.homeRows.coerceIn(3, 9))
        .coerceAtLeast(6)

    val pages: List<List<HomeGridEntry>> = remember(homeEntries, itemsPerPage) {
        if (homeEntries.isEmpty()) listOf(emptyList())
        else homeEntries.chunked(itemsPerPage)
    }

    val pagerState = rememberPagerState(
        initialPage = 0,
        pageCount = { pages.size.coerceAtLeast(1) }
    )

    // Física de paginação afinada para 60Hz: transição limpa e decisiva sem arrasto lento
    val crispPagerFling = PagerDefaults.flingBehavior(
        state = pagerState,
        snapPositionalThreshold = 0.20f,
        snapAnimationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        )
    )

    val parallaxNormalized by remember(pagerState, pages.size, preferences.wallpaperParallax, useVerticalHomeGrid) {
        derivedStateOf {
            if (!preferences.wallpaperParallax || useVerticalHomeGrid || pages.size <= 1) {
                0.5f
            } else {
                val total = (pages.size - 1).coerceAtLeast(1)
                ((pagerState.currentPage + pagerState.currentPageOffsetFraction) / total.toFloat())
                    .coerceIn(0f, 1f)
            }
        }
    }

    val inAppRipples = remember { mutableStateListOf<VorticisWallpaperRenderer.TouchRipple>() }
    val startBaseMs = remember { SystemClock.uptimeMillis() }

    LaunchedEffect(pagerState, pages.size, preferences.wallpaperParallax, preferences.activeWallpaperPreset) {
        if (!preferences.wallpaperParallax || useVerticalHomeGrid) return@LaunchedEffect
        if (preferences.activeWallpaperPreset != LiveWallpaperPreset.SYSTEM_WALLPAPER) return@LaunchedEffect
        snapshotFlow { parallaxNormalized }
            .distinctUntilChanged()
            .collect { normalized ->
                onWallpaperParallaxChange(hostView.windowToken, normalized, pages.size)
            }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(preferences.desktopLocked, preferences.activeWallpaperPreset) {
                detectTapGestures(
                    onTap = { offset: Offset ->
                        if (preferences.activeWallpaperPreset != LiveWallpaperPreset.SYSTEM_WALLPAPER) {
                            val sec = (SystemClock.uptimeMillis() - startBaseMs) / 1000f
                            if (inAppRipples.size >= 5) inAppRipples.removeAt(0)
                            inAppRipples.add(VorticisWallpaperRenderer.TouchRipple(offset.x, offset.y, sec))
                        } else {
                            onWallpaperTap(hostView.windowToken, offset.x.toInt(), offset.y.toInt())
                        }
                    },
                    onDoubleTap = { onDoubleTapGesture() },
                    onLongPress = { onBackgroundLongPress() }
                )
            }
            .let { base ->
                if (!useVerticalHomeGrid) {
                    base.pointerInput(Unit) {
                        var totalDy = 0f
                        detectVerticalDragGestures(
                            onDragStart = { totalDy = 0f },
                            onVerticalDrag = { _, dragAmount -> totalDy += dragAmount },
                            onDragEnd = {
                                val thresholdPx = 68.dp.toPx()
                                if (totalDy < -thresholdPx) {
                                    onSwipeUpGesture()
                                } else if (totalDy > thresholdPx) {
                                    onSwipeDownGesture()
                                }
                            }
                        )
                    }
                } else {
                    base
                }
            }
    ) {
        // Camada de Wallpaper Animado integrado a 60Hz VSYNC (quando selecionado um dos 6 temas Vorticis)
        VorticisAnimatedWallpaperLayer(
            preset = preferences.activeWallpaperPreset,
            speed = preferences.wallpaperSpeed,
            parallaxOffset = parallaxNormalized,
            ripples = inAppRipples
        )

        // Camada de contraste AMOLED configurável
        if (preferences.wallpaperDimAlpha > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = preferences.wallpaperDimAlpha.coerceIn(0f, 0.75f)))
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            HomeTopHeader(
                showClock = preferences.showHomeClockHeader,
                showSearchBar = preferences.showHomeSearchBar,
                onSearchClick = onOpenSearch,
                onWallpaperQuickClick = onOpenWallpaperGallery,
                onSettingsQuickClick = onOpenLauncherSettings
            )

            // Widgets Nativos disponibilizados dentro do Vorticis Launcher (exibidos na primeira página ou modo vertical)
            val showWidgetsHere = useVerticalHomeGrid || pagerState.currentPage == 0
            if (showWidgetsHere) {
                BuiltInWidgetsColumn(
                    enabledWidgets = preferences.enabledBuiltInWidgets,
                    visibleApps = visibleApps,
                    quickNoteText = preferences.quickNoteText,
                    editMode = widgetEditMode,
                    desktopLocked = preferences.desktopLocked,
                    onRemoveBuiltInWidget = onRemoveBuiltInWidget,
                    onSaveQuickNote = onSaveQuickNote,
                    onAppClick = onAppClick,
                    onOpenWallpapers = onOpenWallpaperGallery,
                    onOpenSettings = onOpenLauncherSettings
                )

                PinnedWidgetsColumn(
                    widgets = widgets,
                    appWidgetHost = appWidgetHost,
                    appWidgetManager = appWidgetManager,
                    editControlsVisible = widgetEditMode && !preferences.desktopLocked,
                    onResizeWidget = onResizeWidget,
                    onRemoveWidget = onRemoveWidget
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                if (useVerticalHomeGrid) {
                    HomeEntriesGrid(
                        entries = homeEntries,
                        preferences = preferences,
                        iconSizeDp = iconSizeDp,
                        allowScroll = true,
                        onAppClick = onAppClick,
                        onAppLongClick = onAppLongClick,
                        onFolderClick = onFolderClick,
                        onFolderLongClick = onFolderLongClick
                    )
                } else {
                    Column(modifier = Modifier.fillMaxSize()) {
                        HorizontalPager(
                            state = pagerState,
                            flingBehavior = crispPagerFling,
                            beyondViewportPageCount = 1,
                            key = { pageIdx -> pageIdx },
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        ) { pageIndex ->
                            val pageItems = pages.getOrElse(pageIndex) { emptyList() }
                            if (pageItems.isEmpty()) {
                                EmptyHomePlaceholder(
                                    mode = preferences.homeDisplayMode,
                                    onOpenSettings = onOpenLauncherSettings
                                )
                            } else {
                                HomeEntriesGrid(
                                    entries = pageItems,
                                    preferences = preferences,
                                    iconSizeDp = iconSizeDp,
                                    allowScroll = false,
                                    onAppClick = onAppClick,
                                    onAppLongClick = onAppLongClick,
                                    onFolderClick = onFolderClick,
                                    onFolderLongClick = onFolderLongClick
                                )
                            }
                        }

                        if (pages.size > 1) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 5.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                for (i in pages.indices) {
                                    val selected = pagerState.currentPage == i
                                    Box(
                                        modifier = Modifier
                                            .padding(horizontal = 3.5.dp)
                                            .size(
                                                width = if (selected) 18.dp else 7.dp,
                                                height = 7.dp
                                            )
                                            .clip(CircleShape)
                                            .background(
                                                if (selected) Color(0xFFF97316)
                                                else Color.White.copy(alpha = 0.35f)
                                            )
                                            .clickable {
                                                coroutineScope.launch {
                                                    pagerState.animateScrollToPage(i)
                                                }
                                            }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (preferences.showDock) {
                DockBar(
                    dockSlots = dockSlots,
                    preferences = preferences,
                    iconSizeDp = iconSizeDp,
                    onAppClick = onAppClick,
                    onAppLongClick = onAppLongClick,
                    onEmptySlotClick = onEmptyDockSlotClick
                )
            }
        }
    }
}

@Composable
private fun HomeEntriesGrid(
    entries: List<HomeGridEntry>,
    preferences: LauncherPreferences,
    iconSizeDp: Dp,
    allowScroll: Boolean,
    onAppClick: (AppItem) -> Unit,
    onAppLongClick: (AppItem) -> Unit,
    onFolderClick: (FolderItem) -> Unit,
    onFolderLongClick: (FolderItem) -> Unit
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(preferences.homeColumns.coerceIn(3, 7)),
        userScrollEnabled = allowScroll,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(
            items = entries,
            key = { it.entryKey },
            contentType = { entry ->
                when (entry) {
                    is HomeGridEntry.AppEntry -> "app"
                    is HomeGridEntry.FolderEntry -> "folder"
                }
            }
        ) { entry ->
            when (entry) {
                is HomeGridEntry.AppEntry -> {
                    AnimatedAppIconTile(
                        app = entry.app,
                        iconSizeDp = iconSizeDp,
                        iconShapeStyle = preferences.iconShapeStyle,
                        showLabel = preferences.showHomeLabels,
                        labelLineMode = preferences.labelLineMode,
                        labelFontSizeSp = preferences.labelFontSizeSp,
                        enableDynamicClockCalendar = preferences.enableDynamicClockCalendar,
                        enableAnimatedIcons = preferences.enableAnimatedIcons,
                        enableTouchPhysics = preferences.enableIconTouchPhysics,
                        onClick = { onAppClick(entry.app) },
                        onLongClick = { onAppLongClick(entry.app) }
                    )
                }
                is HomeGridEntry.FolderEntry -> {
                    FolderGridTile(
                        folder = entry.folder,
                        iconSizeDp = iconSizeDp,
                        iconShapeStyle = preferences.iconShapeStyle,
                        previewStyle = preferences.folderPreviewStyle,
                        showLabel = preferences.showHomeLabels,
                        labelLineMode = preferences.labelLineMode,
                        labelFontSizeSp = preferences.labelFontSizeSp,
                        enableTouchPhysics = preferences.enableIconTouchPhysics,
                        onClick = { onFolderClick(entry.folder) },
                        onLongClick = { onFolderLongClick(entry.folder) }
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyHomePlaceholder(
    mode: HomeDisplayMode,
    onOpenSettings: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .clip(RoundedCornerShape(22.dp))
                .background(Color(0xFF0F172A).copy(alpha = 0.65f))
                .clickable(onClick = onOpenSettings)
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = if (mode == HomeDisplayMode.WITH_DRAWER)
                    "Deslize para cima para abrir a Gaveta e fixar seus favoritos"
                else
                    "Carregando aplicativos...",
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Segure o toque na tela inicial para personalizar",
                color = Color(0xFFF97316),
                fontSize = 12.sp
            )
        }
    }
}
