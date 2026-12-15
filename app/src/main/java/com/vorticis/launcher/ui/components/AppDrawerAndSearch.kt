package com.vorticis.launcher.ui.components

import android.app.SearchManager
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SortByAlpha
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.vorticis.launcher.model.AppItem
import com.vorticis.launcher.model.LauncherPreferences
import com.vorticis.launcher.model.LauncherSorter
import com.vorticis.launcher.model.SortMode
import kotlinx.coroutines.launch

/**
 * Gaveta de Aplicativos de alta fluidez estilo Samsung One UI / Nova Launcher:
 * - Busca instantânea sem travamentos
 * - Barra lateral de salto rápido alfabético (A-Z)
 * - Seletor rápido de ordenação (A→Z, Z→A, Mais Usados, Recentes, Personalizada)
 */
@Composable
fun AppDrawerOverlay(
    visibleApps: List<AppItem>,
    preferences: LauncherPreferences,
    iconSizeDp: Dp,
    onClose: () -> Unit,
    onAppClick: (AppItem) -> Unit,
    onAppLongClick: (AppItem) -> Unit,
    onChangeDrawerSort: (SortMode) -> Unit,
    onOpenSettings: () -> Unit
) {
    BackHandler(onBack = onClose)

    var searchQuery by remember { mutableStateOf("") }
    var sortMenuExpanded by remember { mutableStateOf(false) }
    val gridState = rememberLazyGridState()
    val coroutineScope = rememberCoroutineScope()

    val sortedAndFilteredApps = remember(visibleApps, preferences.drawerSortMode, searchQuery) {
        val sorted = LauncherSorter.sortApps(visibleApps, preferences.drawerSortMode)
        if (searchQuery.isBlank()) {
            sorted
        } else {
            val q = LauncherSorter.normalizeForSearch(searchQuery)
            sorted.filter {
                LauncherSorter.normalizeForSearch(it.displayLabel).contains(q) ||
                    it.packageName.lowercase().contains(q)
            }
        }
    }

    val alphabetIndexMap = remember(sortedAndFilteredApps) {
        val map = LinkedHashMap<Char, Int>()
        sortedAndFilteredApps.forEachIndexed { index, app ->
            val firstChar = LauncherSorter.normalizeForSearch(app.displayLabel)
                .firstOrNull()
                ?.uppercaseChar()
                ?.let { if (it in 'A'..'Z') it else '#' }
                ?: '#'
            if (!map.containsKey(firstChar)) {
                map[firstChar] = index
            }
        }
        map
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF060B19).copy(alpha = 0.92f))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Barra de pesquisa e controles superiores
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            "Buscar em ${visibleApps.size} aplicativos...",
                            color = Color.White.copy(alpha = 0.6f),
                            fontSize = 14.sp
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = Color(0xFF38E8FF)
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(
                                    imageVector = Icons.Rounded.Clear,
                                    contentDescription = "Limpar",
                                    tint = Color.White.copy(alpha = 0.7f)
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedContainerColor = Color(0xFF1E293B).copy(alpha = 0.85f),
                        unfocusedContainerColor = Color(0xFF1E293B).copy(alpha = 0.65f),
                        focusedBorderColor = Color(0xFF38E8FF),
                        unfocusedBorderColor = Color.White.copy(alpha = 0.16f)
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                    keyboardActions = KeyboardActions(
                        onGo = {
                            sortedAndFilteredApps.firstOrNull()?.let { first ->
                                onClose()
                                onAppClick(first)
                            }
                        }
                    ),
                    modifier = Modifier.weight(1f)
                )

                Spacer(modifier = Modifier.width(8.dp))

                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF1E293B).copy(alpha = 0.7f))
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Fechar Gaveta",
                        tint = Color.White
                    )
                }
            }

            // Linha de filtros / ordenação rápida
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box {
                    AssistChip(
                        onClick = { sortMenuExpanded = true },
                        label = {
                            Text(
                                text = preferences.drawerSortMode.titlePt,
                                color = Color.White,
                                fontSize = 12.sp
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.SortByAlpha,
                                contentDescription = null,
                                tint = Color(0xFF38E8FF),
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = Color(0xFF1E293B).copy(alpha = 0.75f)
                        )
                    )

                    DropdownMenu(
                        expanded = sortMenuExpanded,
                        onDismissRequest = { sortMenuExpanded = false }
                    ) {
                        SortMode.entries.forEach { mode ->
                            DropdownMenuItem(
                                text = { Text(mode.titlePt) },
                                onClick = {
                                    sortMenuExpanded = false
                                    onChangeDrawerSort(mode)
                                }
                            )
                        }
                    }
                }

                AssistChip(
                    onClick = onOpenSettings,
                    label = {
                        Text(
                            text = "Ajustes",
                            color = Color.White,
                            fontSize = 12.sp
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = null,
                            tint = Color(0xFFA78BFA),
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = Color(0xFF1E293B).copy(alpha = 0.75f)
                    )
                )
            }

            // Grade principal + Índice lateral A-Z
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                LazyVerticalGrid(
                    state = gridState,
                    columns = GridCells.Fixed(preferences.drawerColumns.coerceIn(3, 6)),
                    contentPadding = PaddingValues(
                        start = 12.dp,
                        end = if (alphabetIndexMap.size > 4 && searchQuery.isBlank()) 32.dp else 12.dp,
                        top = 10.dp,
                        bottom = 28.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(
                        items = sortedAndFilteredApps,
                        key = { it.componentKey }
                    ) { app ->
                        AnimatedAppIconTile(
                            app = app,
                            iconSizeDp = iconSizeDp,
                            iconShapeStyle = preferences.iconShapeStyle,
                            showLabel = preferences.showDrawerLabels,
                            labelLineMode = preferences.labelLineMode,
                            labelFontSizeSp = preferences.labelFontSizeSp,
                            enableDynamicClockCalendar = preferences.enableDynamicClockCalendar,
                            enableAnimatedIcons = preferences.enableAnimatedIcons,
                            enableTouchPhysics = preferences.enableIconTouchPhysics,
                            onClick = {
                                onClose()
                                onAppClick(app)
                            },
                            onLongClick = { onAppLongClick(app) }
                        )
                    }
                }

                // Barra lateral de salto rápido A-Z
                if (searchQuery.isBlank() &&
                    (preferences.drawerSortMode == SortMode.ALPHABETICAL_ASC ||
                        preferences.drawerSortMode == SortMode.ALPHABETICAL_DESC) &&
                    alphabetIndexMap.size > 2
                ) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .fillMaxHeight()
                            .padding(end = 4.dp, top = 8.dp, bottom = 16.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF1E293B).copy(alpha = 0.48f))
                            .padding(horizontal = 4.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.SpaceEvenly,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        alphabetIndexMap.forEach { (letter, targetIndex) ->
                            Text(
                                text = letter.toString(),
                                color = Color(0xFF38E8FF),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable {
                                        coroutineScope.launch {
                                            gridState.scrollToItem(targetIndex)
                                        }
                                    }
                                    .padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Busca Rápida Universal estilo Nova Search / Finder da Samsung One UI.
 */
@Composable
fun QuickSearchDialog(
    visibleApps: List<AppItem>,
    preferences: LauncherPreferences,
    iconSizeDp: Dp,
    onDismiss: () -> Unit,
    onAppClick: (AppItem) -> Unit,
    onAppLongClick: (AppItem) -> Unit
) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    val matchingApps = remember(visibleApps, query) {
        if (query.isBlank()) {
            LauncherSorter.sortApps(visibleApps, SortMode.MOST_USED).take(8)
        } else {
            val q = LauncherSorter.normalizeForSearch(query)
            visibleApps
                .filter {
                    LauncherSorter.normalizeForSearch(it.displayLabel).contains(q) ||
                        it.packageName.lowercase().contains(q)
                }
                .sortedBy {
                    val norm = LauncherSorter.normalizeForSearch(it.displayLabel)
                    if (norm.startsWith(q)) 0 else 1
                }
                .take(16)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .padding(top = 24.dp),
            shape = RoundedCornerShape(28.dp),
            color = Color(0xFF0F172A).copy(alpha = 0.96f),
            tonalElevation = 12.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(28.dp))
                    .padding(18.dp)
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Buscar apps ou pesquisar na web...") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = Color(0xFF38E8FF)
                        )
                    },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Rounded.Clear, contentDescription = "Limpar")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(20.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            val top = matchingApps.firstOrNull()
                            if (top != null && query.isNotBlank()) {
                                onDismiss()
                                onAppClick(top)
                            } else if (query.isNotBlank()) {
                                launchWebSearch(context, query)
                                onDismiss()
                            }
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = if (query.isBlank()) "Sugestões & Mais Usados" else "Aplicativos Encontrados",
                    color = Color(0xFF94A3B8),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )

                Spacer(modifier = Modifier.height(8.dp))

                if (matchingApps.isNotEmpty()) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(4),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(matchingApps, key = { it.componentKey }) { app ->
                            AnimatedAppIconTile(
                                app = app,
                                iconSizeDp = iconSizeDp * 0.92f,
                                iconShapeStyle = preferences.iconShapeStyle,
                                showLabel = true,
                                labelLineMode = preferences.labelLineMode,
                                labelFontSizeSp = preferences.labelFontSizeSp,
                                enableDynamicClockCalendar = preferences.enableDynamicClockCalendar,
                                enableAnimatedIcons = preferences.enableAnimatedIcons,
                                enableTouchPhysics = preferences.enableIconTouchPhysics,
                                onClick = {
                                    onDismiss()
                                    onAppClick(app)
                                },
                                onLongClick = {
                                    onDismiss()
                                    onAppLongClick(app)
                                }
                            )
                        }
                    }
                } else {
                    Text(
                        text = "Nenhum aplicativo correspondente a \"$query\".",
                        color = Color.White.copy(alpha = 0.7f),
                        fontSize = 13.sp,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                }

                if (query.isNotBlank()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    FilledTonalButton(
                        onClick = {
                            launchWebSearch(context, query)
                            onDismiss()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Public, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Pesquisar \"$query\" na Web")
                    }
                }
            }
        }
    }
}

private fun launchWebSearch(context: android.content.Context, query: String) {
    runCatching {
        val searchIntent = Intent(Intent.ACTION_WEB_SEARCH).apply {
            putExtra(SearchManager.QUERY, query)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(searchIntent)
    }.onFailure {
        runCatching {
            val browserIntent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://www.google.com/search?q=${Uri.encode(query)}")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(browserIntent)
        }
    }
}
