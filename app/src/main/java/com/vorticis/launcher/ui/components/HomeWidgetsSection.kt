package com.vorticis.launcher.ui.components

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import com.vorticis.launcher.model.WidgetEntry
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Cabeçalho elegante da Tela Inicial (Relógio Samsung One UI + Barra de Pesquisa Rápida Vorticis).
 */
@Composable
fun HomeTopHeader(
    showClock: Boolean,
    showSearchBar: Boolean,
    onSearchClick: () -> Unit,
    onWallpaperQuickClick: () -> Unit,
    onSettingsQuickClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(15_000L)
        }
    }

    val (timeText, dateText) = remember(nowMs) {
        val locale = Locale("pt", "BR")
        val date = Date(nowMs)
        val timeFmt = SimpleDateFormat("HH:mm", locale)
        val dateFmt = SimpleDateFormat("EEEE, d 'de' MMMM", locale)
        timeFmt.format(date) to dateFmt.format(date).replaceFirstChar { it.uppercase(locale) }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 6.dp)
    ) {
        if (showClock) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = timeText,
                        style = TextStyle(
                            color = Color.White,
                            fontSize = 38.sp,
                            fontWeight = FontWeight.Light,
                            letterSpacing = (-1).sp,
                            shadow = Shadow(
                                color = Color.Black.copy(alpha = 0.65f),
                                offset = Offset(0f, 2f),
                                blurRadius = 6f
                            )
                        )
                    )
                    Text(
                        text = dateText,
                        style = TextStyle(
                            color = Color.White.copy(alpha = 0.9f),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            shadow = Shadow(
                                color = Color.Black.copy(alpha = 0.7f),
                                offset = Offset(0f, 1.5f),
                                blurRadius = 4f
                            )
                        )
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF0F172A).copy(alpha = 0.52f))
                            .border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape)
                            .clickable(onClick = onWallpaperQuickClick),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Wallpaper,
                            contentDescription = "Papéis de Parede Animados",
                            tint = Color(0xFF38E8FF),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF0F172A).copy(alpha = 0.52f))
                            .border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape)
                            .clickable(onClick = onSettingsQuickClick),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = "Configurações do Vorticis",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }

        if (showSearchBar) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color(0xFF0F172A).copy(alpha = 0.58f))
                    .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(24.dp))
                    .clickable(onClick = onSearchClick)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = "Buscar",
                    tint = Color(0xFF38E8FF),
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Buscar apps, pastas ou na web...",
                    color = Color.White.copy(alpha = 0.78f),
                    fontSize = 13.5.sp,
                    modifier = Modifier.weight(1f)
                )
                if (!showClock) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = "Configurações",
                        tint = Color.White.copy(alpha = 0.75f),
                        modifier = Modifier
                            .size(20.dp)
                            .clickable(onClick = onSettingsQuickClick)
                    )
                }
            }
        }
    }
}

/**
 * Renderiza os AppWidgets nativos fixados na Tela Inicial.
 */
@Composable
fun PinnedWidgetsColumn(
    widgets: List<WidgetEntry>,
    appWidgetHost: AppWidgetHost,
    appWidgetManager: AppWidgetManager,
    editControlsVisible: Boolean,
    onResizeWidget: (appWidgetId: Int, deltaDp: Int) -> Unit,
    onRemoveWidget: (appWidgetId: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    if (widgets.isEmpty()) return
    val context = LocalContext.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        widgets.forEach { entry ->
            val info: AppWidgetProviderInfo? = remember(entry.appWidgetId) {
                runCatching { appWidgetManager.getAppWidgetInfo(entry.appWidgetId) }.getOrNull()
            }

            if (info != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(entry.heightDp.dp)
                        .clip(RoundedCornerShape(22.dp))
                ) {
                    AndroidView(
                        factory = { ctx ->
                            appWidgetHost.createView(ctx.applicationContext, entry.appWidgetId, info).apply {
                                setAppWidget(entry.appWidgetId, info)
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(entry.heightDp.dp)
                    )

                    if (editControlsVisible) {
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(6.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color(0xFF0F172A).copy(alpha = 0.85f))
                                .padding(horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = { onResizeWidget(entry.appWidgetId, -28) },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.ExpandLess,
                                    contentDescription = "Diminuir altura",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            IconButton(
                                onClick = { onResizeWidget(entry.appWidgetId, 28) },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.ExpandMore,
                                    contentDescription = "Aumentar altura",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            IconButton(
                                onClick = { onRemoveWidget(entry.appWidgetId) },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Close,
                                    contentDescription = "Remover widget",
                                    tint = Color(0xFFF87171),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Central de Widgets com 2 abas:
 * 1) Widgets Integrados Vorticis (ativação imediata com 1 toque dentro do app)
 * 2) Widgets do Sistema Android / Samsung
 */
@Composable
fun WidgetPickerDialog(
    appWidgetManager: AppWidgetManager,
    enabledBuiltInWidgets: List<com.vorticis.launcher.model.BuiltInWidgetType>,
    onToggleBuiltInWidget: (com.vorticis.launcher.model.BuiltInWidgetType, Boolean) -> Unit,
    onDismiss: () -> Unit,
    onSelectProvider: (AppWidgetProviderInfo) -> Unit
) {
    val context = LocalContext.current
    var selectedTab by remember { androidx.compose.runtime.mutableIntStateOf(0) }
    val providers = remember {
        runCatching { appWidgetManager.installedProviders }
            .getOrDefault(emptyList())
            .sortedBy { it.loadLabel(context.packageManager)?.lowercase() ?: "" }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = Color(0xFF0F172A),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 580.dp)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Central de Widgets",
                        style = MaterialTheme.typography.titleLarge.copy(
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Fechar", tint = Color.White)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF1E293B))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf("Widgets Vorticis", "Widgets Android").forEachIndexed { idx, title ->
                        val active = selectedTab == idx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (active) Color(0xFF1D4ED8) else Color.Transparent
                                )
                                .clickable { selectedTab = idx }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = title,
                                color = Color.White,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 12.5.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (selectedTab == 0) {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(com.vorticis.launcher.model.BuiltInWidgetType.entries) { wType ->
                            val isEnabled = enabledBuiltInWidgets.contains(wType)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color(0xFF1E293B))
                                    .border(
                                        width = 1.dp,
                                        color = if (isEnabled) Color(0xFFF97316) else Color.Transparent,
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .clickable { onToggleBuiltInWidget(wType, !isEnabled) }
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = wType.titlePt,
                                        color = Color.White,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.5.sp
                                    )
                                    Text(
                                        text = wType.subtitlePt,
                                        color = Color(0xFF94A3B8),
                                        fontSize = 11.5.sp
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                androidx.compose.material3.Switch(
                                    checked = isEnabled,
                                    onCheckedChange = { checked ->
                                        onToggleBuiltInWidget(wType, checked)
                                    }
                                )
                            }
                        }
                    }
                } else {
                    if (providers.isEmpty()) {
                        Text(
                            text = "Nenhum widget externo encontrado no sistema.",
                            color = Color.White.copy(alpha = 0.7f),
                            modifier = Modifier.padding(vertical = 24.dp)
                        )
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(providers) { provider ->
                                val label = remember(provider) {
                                    provider.loadLabel(context.packageManager)
                                        ?: provider.provider.shortClassName
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Color(0xFF1E293B))
                                        .clickable {
                                            onDismiss()
                                            onSelectProvider(provider)
                                        }
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Apps,
                                        contentDescription = null,
                                        tint = Color(0xFF3B82F6),
                                        modifier = Modifier.size(26.dp)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = label,
                                            color = Color.White,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = provider.provider.packageName,
                                            color = Color(0xFF94A3B8),
                                            fontSize = 11.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
