package com.vorticis.launcher.ui.components

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Environment
import android.os.StatFs
import android.provider.Settings
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.vorticis.launcher.model.AppItem
import com.vorticis.launcher.model.BuiltInWidgetType
import com.vorticis.launcher.model.LauncherSorter
import com.vorticis.launcher.model.SortMode
import com.vorticis.launcher.system.SamsungSystemHelper
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Coluna dos Widgets Nativos Vorticis habilitados diretamente dentro do aplicativo.
 */
@Composable
fun BuiltInWidgetsColumn(
    enabledWidgets: List<BuiltInWidgetType>,
    visibleApps: List<AppItem>,
    quickNoteText: String,
    editMode: Boolean,
    desktopLocked: Boolean,
    onRemoveBuiltInWidget: (BuiltInWidgetType) -> Unit,
    onSaveQuickNote: (String) -> Unit,
    onAppClick: (AppItem) -> Unit,
    onOpenWallpapers: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (enabledWidgets.isEmpty()) return

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        enabledWidgets.forEach { widgetType ->
            Box(modifier = Modifier.fillMaxWidth()) {
                when (widgetType) {
                    BuiltInWidgetType.CLOCK_BATTERY -> {
                        VorticisClockBatteryCard(
                            visibleApps = visibleApps,
                            onAppClick = onAppClick
                        )
                    }
                    BuiltInWidgetType.SYSTEM_QUICK_PANEL -> {
                        VorticisSystemQuickPanelCard(
                            onOpenWallpapers = onOpenWallpapers,
                            onOpenSettings = onOpenSettings
                        )
                    }
                    BuiltInWidgetType.MONTHLY_CALENDAR -> {
                        VorticisMonthlyCalendarCard()
                    }
                    BuiltInWidgetType.FAVORITES_BAR -> {
                        VorticisFavoritesWidgetCard(
                            visibleApps = visibleApps,
                            onAppClick = onAppClick
                        )
                    }
                    BuiltInWidgetType.QUICK_NOTE -> {
                        VorticisQuickNoteCard(
                            noteText = quickNoteText,
                            desktopLocked = desktopLocked,
                            onSaveNote = onSaveQuickNote
                        )
                    }
                }

                if (editMode && !desktopLocked) {
                    IconButton(
                        onClick = { onRemoveBuiltInWidget(widgetType) },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF0F172A).copy(alpha = 0.88f))
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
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

@Composable
private fun VorticisClockBatteryCard(
    visibleApps: List<AppItem>,
    onAppClick: (AppItem) -> Unit
) {
    val context = LocalContext.current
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

    val (batteryPct, isCharging) = remember(nowMs) {
        readBatteryStatus(context)
    }

    val clockApp = remember(visibleApps) { visibleApps.firstOrNull { it.isClockApp } }
    val calendarApp = remember(visibleApps) { visibleApps.firstOrNull { it.isCalendarApp } }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(
                        Color(0xFF0F172A).copy(alpha = 0.72f),
                        Color(0xFF1E3A8A).copy(alpha = 0.56f)
                    )
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(22.dp))
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .clickable(enabled = clockApp != null) {
                    clockApp?.let(onAppClick)
                }
        ) {
            Text(
                text = timeText,
                color = Color.White,
                fontSize = 34.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-1).sp
            )
            Text(
                text = dateText,
                color = Color(0xFFDBEAFE),
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.clickable(enabled = calendarApp != null) {
                    calendarApp?.let(onAppClick)
                }
            )
        }

        Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF0B1120).copy(alpha = 0.65f))
                    .border(
                        1.dp,
                        if (isCharging) Color(0xFFF97316) else Color(0xFF3B82F6).copy(alpha = 0.45f),
                        RoundedCornerShape(14.dp)
                    )
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Icon(
                    imageVector = if (isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
                    contentDescription = "Bateria",
                    tint = if (batteryPct <= 20 && !isCharging) Color(0xFFF87171) else Color(0xFFF97316),
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "$batteryPct%",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
            }
            if (isCharging) {
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "Carregando",
                    color = Color(0xFFFDBA74),
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun VorticisSystemQuickPanelCard(
    onOpenWallpapers: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val context = LocalContext.current
    var tick by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var torchOn by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        while (true) {
            tick = System.currentTimeMillis()
            delay(20_000L)
        }
    }

    val (ramUsedGb, ramTotalGb, ramRatio) = remember(tick) { readRamStats(context) }
    val (storageFreeGb, storageUsedRatio) = remember(tick) { readStorageStats() }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Color(0xFF0F172A).copy(alpha = 0.72f))
            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(22.dp))
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "RAM ${String.format(Locale.US, "%.1f", ramUsedGb)} / ${String.format(Locale.US, "%.1f", ramTotalGb)} GB",
                    color = Color(0xFFCBD5E1),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(4.dp))
                LinearProgressIndicator(
                    progress = { ramRatio },
                    color = Color(0xFF3B82F6),
                    trackColor = Color.White.copy(alpha = 0.14f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(4.dp))
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Livre ${String.format(Locale.US, "%.1f", storageFreeGb)} GB",
                    color = Color(0xFFCBD5E1),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(4.dp))
                LinearProgressIndicator(
                    progress = { storageUsedRatio },
                    color = Color(0xFFF97316),
                    trackColor = Color.White.copy(alpha = 0.14f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(4.dp))
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            QuickWidgetPillButton(
                icon = if (torchOn) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
                label = "Lanterna",
                active = torchOn,
                onClick = {
                    torchOn = SamsungSystemHelper.toggleTorch(context, torchOn)
                }
            )
            QuickWidgetPillButton(
                icon = Icons.Rounded.Wifi,
                label = "Wi-Fi",
                active = false,
                onClick = {
                    runCatching {
                        val panel = Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        context.startActivity(panel)
                    }.onFailure {
                        runCatching {
                            context.startActivity(
                                Intent(Settings.ACTION_WIFI_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }
                    }
                }
            )
            QuickWidgetPillButton(
                icon = Icons.Rounded.Wallpaper,
                label = "Animados",
                active = false,
                onClick = onOpenWallpapers
            )
            QuickWidgetPillButton(
                icon = Icons.Rounded.Tune,
                label = "Vorticis",
                active = false,
                onClick = onOpenSettings
            )
        }
    }
}

@Composable
private fun QuickWidgetPillButton(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(
                    if (active) Color(0xFFF97316)
                    else Color(0xFF1E293B).copy(alpha = 0.9f)
                )
                .border(
                    1.dp,
                    if (active) Color(0xFFFDBA74) else Color.White.copy(alpha = 0.14f),
                    CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) Color(0xFF1C0A00) else Color(0xFF60A5FA),
                modifier = Modifier.size(19.dp)
            )
        }
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            color = Color.White,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun VorticisMonthlyCalendarCard() {
    val calData = remember {
        val locale = Locale("pt", "BR")
        val cal = Calendar.getInstance()
        val today = cal.get(Calendar.DAY_OF_MONTH)
        val monthTitle = SimpleDateFormat("MMMM yyyy", locale)
            .format(cal.time)
            .replaceFirstChar { it.uppercase(locale) }

        cal.set(Calendar.DAY_OF_MONTH, 1)
        val firstDayOffset = (cal.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY).coerceAtLeast(0)
        val totalDays = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        Triple(monthTitle, today, firstDayOffset to totalDays)
    }

    val (monthTitle, today, gridSpec) = calData
    val (offset, totalDays) = gridSpec
    val weekHeaders = listOf("D", "S", "T", "Q", "Q", "S", "S")

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Color(0xFF0F172A).copy(alpha = 0.74f))
            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(22.dp))
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Text(
            text = monthTitle,
            color = Color(0xFFF97316),
            fontWeight = FontWeight.Bold,
            fontSize = 13.5.sp
        )
        Spacer(modifier = Modifier.height(6.dp))

        Row(modifier = Modifier.fillMaxWidth()) {
            weekHeaders.forEach { h ->
                Text(
                    text = h,
                    color = Color(0xFF93C5FD),
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))

        val totalCells = offset + totalDays
        val rows = (totalCells + 6) / 7
        for (r in 0 until rows) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 1.5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (c in 0 until 7) {
                    val cellIdx = r * 7 + c
                    val dayNum = cellIdx - offset + 1
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        if (dayNum in 1..totalDays) {
                            val isToday = dayNum == today
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isToday) Color(0xFFF97316) else Color.Transparent
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = dayNum.toString(),
                                    color = if (isToday) Color(0xFF140700) else Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = if (isToday) FontWeight.ExtraBold else FontWeight.Normal
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VorticisFavoritesWidgetCard(
    visibleApps: List<AppItem>,
    onAppClick: (AppItem) -> Unit
) {
    val topApps = remember(visibleApps) {
        LauncherSorter.sortApps(visibleApps, SortMode.MOST_USED).take(4)
    }
    if (topApps.isEmpty()) return

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Color(0xFF0F172A).copy(alpha = 0.70f))
            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(22.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Text(
            text = "Acesso Rápido • Mais Usados",
            color = Color(0xFF93C5FD),
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            topApps.forEach { app ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onAppClick(app) }
                        .padding(4.dp)
                ) {
                    if (app.iconBitmap != null) {
                        val bmp = remember(app.iconBitmap) { app.iconBitmap.asImageBitmap() }
                        Image(
                            bitmap = bmp,
                            contentDescription = app.displayLabel,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(SamsungSquircleShape)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(SamsungSquircleShape)
                                .background(Color(0xFF1E293B)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Apps, contentDescription = null, tint = Color(0xFF3B82F6))
                        }
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = app.displayLabel,
                        color = Color.White,
                        fontSize = 10.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun VorticisQuickNoteCard(
    noteText: String,
    desktopLocked: Boolean,
    onSaveNote: (String) -> Unit
) {
    var editing by remember { mutableStateOf(false) }
    var draft by remember(noteText) { mutableStateOf(noteText) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xFF0F172A).copy(alpha = 0.72f))
            .border(1.dp, Color(0xFFF97316).copy(alpha = 0.35f), RoundedCornerShape(20.dp))
            .clickable(enabled = !desktopLocked) {
                draft = noteText
                editing = true
            }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Rounded.EditNote,
            contentDescription = null,
            tint = Color(0xFFF97316),
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Nota Rápida Vorticis",
                color = Color(0xFFFDBA74),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = noteText.ifBlank { "Toque para escrever um lembrete..." },
                color = Color.White,
                fontSize = 13.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }

    if (editing) {
        Dialog(onDismissRequest = { editing = false }) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color(0xFF0F172A)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "Editar Nota Rápida",
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        placeholder = { Text("Digite seu lembrete...") },
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { editing = false }) {
                            Text("Cancelar")
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        FilledTonalButton(
                            onClick = {
                                onSaveNote(draft.trim())
                                editing = false
                            }
                        ) {
                            Text("Salvar")
                        }
                    }
                }
            }
        }
    }
}

private fun readBatteryStatus(context: Context): Pair<Int, Boolean> {
    return runCatching {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        val pct = if (level >= 0 && scale > 0) ((level * 100f) / scale).toInt() else 100
        pct.coerceIn(0, 100) to charging
    }.getOrDefault(100 to false)
}

private fun readRamStats(context: Context): Triple<Float, Float, Float> {
    return runCatching {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val info = ActivityManager.MemoryInfo()
        am.getMemoryInfo(info)
        val totalGb = info.totalMem / (1024f * 1024f * 1024f)
        val usedGb = (info.totalMem - info.availMem) / (1024f * 1024f * 1024f)
        val ratio = (usedGb / totalGb.coerceAtLeast(0.1f)).coerceIn(0f, 1f)
        Triple(usedGb, totalGb, ratio)
    }.getOrDefault(Triple(3.2f, 8.0f, 0.4f))
}

private fun readStorageStats(): Pair<Float, Float> {
    return runCatching {
        val stat = StatFs(Environment.getDataDirectory().path)
        val total = stat.totalBytes.toFloat().coerceAtLeast(1f)
        val avail = stat.availableBytes.toFloat()
        val freeGb = avail / (1024f * 1024f * 1024f)
        val usedRatio = ((total - avail) / total).coerceIn(0f, 1f)
        freeGb to usedRatio
    }.getOrDefault(32f to 0.5f)
}
