package com.vorticis.launcher.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.vorticis.launcher.model.AppItem
import com.vorticis.launcher.model.FolderItem
import com.vorticis.launcher.model.FolderPreviewStyle
import com.vorticis.launcher.model.IconShapeStyle
import com.vorticis.launcher.model.LabelLineMode
import com.vorticis.launcher.model.LauncherPreferences
import com.vorticis.launcher.model.LauncherSorter

val FOLDER_COLOR_PALETTE = listOf(
    0xFF1E293BL, // Slate Escuro
    0xFF0E4A7BL, // Azul Samsung One UI
    0xFF155E75L, // Ciano Vorticis
    0xFF4C1D95L, // Violeta Galaxy
    0xFF065F46L, // Esmeralda
    0xFF7C2D12L, // Âmbar Quente
    0xFF831843L  // Rosa Escuro
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FolderGridTile(
    folder: FolderItem,
    iconSizeDp: Dp,
    iconShapeStyle: IconShapeStyle,
    previewStyle: FolderPreviewStyle,
    showLabel: Boolean,
    labelLineMode: LabelLineMode,
    labelFontSizeSp: Float,
    enableTouchPhysics: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (enableTouchPhysics && isPressed) 0.87f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "folderPressScale"
    )

    val containerShape = if (iconShapeStyle == IconShapeStyle.ORIGINAL) {
        SamsungSquircleShape
    } else {
        iconShapeStyle.toComposeShape()
    }
    val folderColor = Color(folder.colorArgb).copy(alpha = 0.78f)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(horizontal = 4.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(iconSizeDp + 10.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                },
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(iconSizeDp)
                    .clip(containerShape)
                    .background(folderColor)
                    .border(
                        width = 1.dp,
                        color = Color.White.copy(alpha = 0.22f),
                        shape = containerShape
                    )
                    .padding(6.dp),
                contentAlignment = Alignment.Center
            ) {
                when (previewStyle) {
                    FolderPreviewStyle.GRID_2X2 -> FolderMiniGrid(apps = folder.apps.take(4), cols = 2)
                    FolderPreviewStyle.GRID_3X3 -> FolderMiniGrid(apps = folder.apps.take(9), cols = 3)
                    FolderPreviewStyle.STACK -> FolderStackPreview(apps = folder.apps.take(3))
                    FolderPreviewStyle.FAN -> FolderFanPreview(apps = folder.apps.take(3))
                }
            }
        }

        if (showLabel) {
            Spacer(modifier = Modifier.height(4.dp))
            val minLabelBoxHeight = if (labelLineMode == LabelLineMode.TWO_LINES_CENTERED) {
                (labelFontSizeSp * 2.55f).dp
            } else {
                (labelFontSizeSp * 1.45f).dp
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(minLabelBoxHeight),
                contentAlignment = Alignment.TopCenter
            ) {
                Text(
                    text = folder.name,
                    maxLines = labelLineMode.maxLines,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    style = TextStyle(
                        color = Color.White,
                        fontSize = labelFontSizeSp.sp,
                        lineHeight = (labelFontSizeSp * 1.2f).sp,
                        fontWeight = FontWeight.Medium,
                        shadow = Shadow(
                            color = Color.Black.copy(alpha = 0.82f),
                            offset = Offset(0f, 1.5f),
                            blurRadius = 4f
                        )
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun FolderMiniGrid(apps: List<AppItem>, cols: Int) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        for (row in 0 until cols) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (col in 0 until cols) {
                    val idx = row * cols + col
                    val app = apps.getOrNull(idx)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        if (app != null) {
                            MiniAppThumb(app = app, modifier = Modifier.fillMaxSize())
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FolderStackPreview(apps: List<AppItem>) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        apps.asReversed().forEachIndexed { revIdx, app ->
            val depth = apps.size - 1 - revIdx
            MiniAppThumb(
                app = app,
                modifier = Modifier
                    .fillMaxSize(0.72f)
                    .offset(y = (depth * -3).dp)
                    .graphicsLayer {
                        val s = 1f - depth * 0.1f
                        scaleX = s
                        scaleY = s
                        alpha = 1f - depth * 0.22f
                    }
            )
        }
    }
}

@Composable
private fun FolderFanPreview(apps: List<AppItem>) {
    val angles = listOf(-18f, 0f, 18f)
    val offsetsX = listOf((-5).dp, 0.dp, 5.dp)
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        apps.forEachIndexed { idx, app ->
            MiniAppThumb(
                app = app,
                modifier = Modifier
                    .fillMaxSize(0.66f)
                    .offset(x = offsetsX.getOrElse(idx) { 0.dp })
                    .graphicsLayer {
                        rotationZ = angles.getOrElse(idx) { 0f }
                    }
            )
        }
    }
}

@Composable
private fun MiniAppThumb(app: AppItem, modifier: Modifier = Modifier) {
    if (app.iconBitmap != null) {
        val img = remember(app.iconBitmap) { app.iconBitmap.asImageBitmap() }
        Image(
            bitmap = img,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = modifier.clip(RoundedCornerShape(percent = 26))
        )
    } else {
        Box(
            modifier = modifier
                .clip(RoundedCornerShape(percent = 26))
                .background(Color(0xFF334155)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Apps,
                contentDescription = null,
                tint = Color(0xFF38E8FF),
                modifier = Modifier.size(12.dp)
            )
        }
    }
}

/**
 * Modal de pasta aberta estilo Samsung One UI / Nova Launcher.
 */
@Composable
fun ExpandedFolderModal(
    folder: FolderItem,
    preferences: LauncherPreferences,
    iconSizeDp: Dp,
    onDismiss: () -> Unit,
    onAppClick: (AppItem) -> Unit,
    onAppLongClick: (AppItem) -> Unit,
    onEditFolderClick: () -> Unit,
    onDeleteFolderClick: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .heightIn(min = 240.dp, max = 560.dp),
            shape = RoundedCornerShape(28.dp),
            color = Color(folder.colorArgb).copy(alpha = 0.94f),
            tonalElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = folder.name,
                        style = MaterialTheme.typography.titleLarge.copy(
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        ),
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (!preferences.desktopLocked) {
                        IconButton(onClick = onEditFolderClick) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "Editar Pasta",
                                tint = Color(0xFF38E8FF)
                            )
                        }
                        IconButton(onClick = onDeleteFolderClick) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Desfazer Pasta",
                                tint = Color(0xFFF87171)
                            )
                        }
                    }

                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Fechar",
                            tint = Color.White.copy(alpha = 0.8f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                if (folder.apps.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "Esta pasta está vazia",
                                color = Color.White.copy(alpha = 0.75f)
                            )
                            if (!preferences.desktopLocked) {
                                Spacer(modifier = Modifier.height(10.dp))
                                FilledTonalButton(onClick = onEditFolderClick) {
                                    Icon(Icons.Rounded.Add, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Adicionar Apps")
                                }
                            }
                        }
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(preferences.homeColumns.coerceIn(3, 5)),
                        contentPadding = PaddingValues(vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(
                            items = folder.apps,
                            key = { it.componentKey }
                        ) { app ->
                            AnimatedAppIconTile(
                                app = app,
                                iconSizeDp = iconSizeDp,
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
                }
            }
        }
    }
}

/**
 * Diálogo para Criar ou Editar uma Pasta (Nome, Cor e seleção rápida de Aplicativos).
 */
@Composable
fun FolderEditorDialog(
    existingFolder: FolderItem?,
    allVisibleApps: List<AppItem>,
    preselectedAppKeys: Set<String> = emptySet(),
    onDismiss: () -> Unit,
    onSave: (name: String, colorArgb: Long, selectedKeys: Set<String>) -> Unit
) {
    var name by remember { mutableStateOf(existingFolder?.name ?: "Nova Pasta") }
    var selectedColor by remember {
        mutableLongStateOf(existingFolder?.colorArgb ?: FOLDER_COLOR_PALETTE.first())
    }
    var filterQuery by remember { mutableStateOf("") }

    val selectedKeys = remember {
        mutableStateListOf<String>().apply {
            if (existingFolder != null) {
                addAll(existingFolder.apps.map { it.componentKey })
            }
            preselectedAppKeys.forEach { if (!contains(it)) add(it) }
        }
    }

    val filteredApps = remember(allVisibleApps, filterQuery) {
        val sorted = LauncherSorter.sortApps(allVisibleApps, com.vorticis.launcher.model.SortMode.ALPHABETICAL_ASC)
        if (filterQuery.isBlank()) {
            sorted
        } else {
            val q = LauncherSorter.normalizeForSearch(filterQuery)
            sorted.filter { LauncherSorter.normalizeForSearch(it.displayLabel).contains(q) }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 620.dp),
            shape = RoundedCornerShape(26.dp),
            color = Color(0xFF0F172A),
            tonalElevation = 10.dp
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = if (existingFolder == null) "Criar Pasta" else "Editar Pasta",
                    style = MaterialTheme.typography.titleLarge.copy(
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nome da Pasta") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Cor da Pasta",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.75f)
                )
                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    FOLDER_COLOR_PALETTE.forEach { colorLong ->
                        val isSelected = selectedColor == colorLong
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color(colorLong))
                                .border(
                                    width = if (isSelected) 2.5.dp else 1.dp,
                                    color = if (isSelected) Color(0xFF38E8FF) else Color.White.copy(alpha = 0.3f),
                                    shape = CircleShape
                                )
                                .clickable { selectedColor = colorLong },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                OutlinedTextField(
                    value = filterQuery,
                    onValueChange = { filterQuery = it },
                    placeholder = { Text("Filtrar aplicativos (${selectedKeys.size} selecionados)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .heightIn(max = 260.dp)
                ) {
                    items(filteredApps, key = { it.componentKey }) { app ->
                        val checked = selectedKeys.contains(app.componentKey)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    if (checked) selectedKeys.remove(app.componentKey)
                                    else selectedKeys.add(app.componentKey)
                                }
                                .padding(vertical = 6.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MiniAppThumb(app = app, modifier = Modifier.size(34.dp))
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = app.displayLabel,
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (app.folderId != null && app.folderId != existingFolder?.id) {
                                    Text(
                                        text = "Em outra pasta (será movido)",
                                        color = Color(0xFF94A3B8),
                                        fontSize = 11.sp
                                    )
                                }
                            }
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { isChecked ->
                                    if (isChecked) {
                                        if (!selectedKeys.contains(app.componentKey)) {
                                            selectedKeys.add(app.componentKey)
                                        }
                                    } else {
                                        selectedKeys.remove(app.componentKey)
                                    }
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancelar")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    FilledTonalButton(
                        onClick = {
                            onSave(name, selectedColor, selectedKeys.toSet())
                        }
                    ) {
                        Text("Salvar Pasta")
                    }
                }
            }
        }
    }
}
