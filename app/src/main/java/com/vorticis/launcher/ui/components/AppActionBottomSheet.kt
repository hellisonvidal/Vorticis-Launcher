package com.vorticis.launcher.ui.components

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vorticis.launcher.model.AnimatedIconEffect
import com.vorticis.launcher.model.AppItem
import com.vorticis.launcher.model.FolderItem
import com.vorticis.launcher.model.HomeDisplayMode
import com.vorticis.launcher.model.LabelLineMode
import com.vorticis.launcher.model.LauncherPreferences

/**
 * Menu moderno em abas segmentadas exibido ao segurar o toque sobre um aplicativo.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AppActionBottomSheet(
    app: AppItem,
    folders: List<FolderItem>,
    preferences: LauncherPreferences,
    onDismiss: () -> Unit,
    onSaveCustomization: (customLabel: String?, effect: AnimatedIconEffect, customUri: String?) -> Unit,
    onToggleLabelLineMode: (LabelLineMode) -> Unit,
    onMoveToFolder: (Long?) -> Unit,
    onCreateNewFolderWithApp: () -> Unit,
    onTogglePinHome: (Boolean) -> Unit,
    onAssignDockSlot: (Int?) -> Unit,
    onMoveOrderEarlier: () -> Unit,
    onMoveOrderLater: () -> Unit,
    onHideApp: () -> Unit,
    onOpenAppInfo: () -> Unit,
    onUninstallApp: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedTab by remember { mutableIntStateOf(0) }
    var customLabelText by remember(app.componentKey) {
        mutableStateOf(app.customLabel ?: app.originalLabel)
    }
    var selectedEffect by remember(app.componentKey) {
        mutableStateOf(app.animatedEffect)
    }
    var customAnimatedUri by remember(app.componentKey) {
        mutableStateOf(app.customAnimatedUri)
    }

    val animatedFilePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            customAnimatedUri = uri.toString()
            selectedEffect = AnimatedIconEffect.CUSTOM_LOTTIE_OR_GIF
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF080D1A),
        contentColor = Color.White
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 6.dp)
        ) {
            // Cartão Superior com Prévia ao Vivo + Ações Rápidas do Sistema
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color(0xFF111827))
                    .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(22.dp))
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val previewApp = remember(app, customLabelText, selectedEffect, customAnimatedUri) {
                    app.copy(
                        customLabel = customLabelText,
                        animatedEffect = selectedEffect,
                        customAnimatedUri = customAnimatedUri
                    )
                }

                AnimatedAppIconTile(
                    app = previewApp,
                    iconSizeDp = 50.dp,
                    iconShapeStyle = preferences.iconShapeStyle,
                    showLabel = true,
                    labelLineMode = preferences.labelLineMode,
                    labelFontSizeSp = preferences.labelFontSizeSp,
                    enableDynamicClockCalendar = preferences.enableDynamicClockCalendar,
                    enableAnimatedIcons = true,
                    enableTouchPhysics = true,
                    onClick = {},
                    onLongClick = {},
                    modifier = Modifier.width(86.dp)
                )

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = customLabelText.ifBlank { app.originalLabel },
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = app.packageName,
                        color = Color(0xFF64748B),
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CompactSystemPill(
                            icon = Icons.Rounded.Info,
                            label = "Info",
                            tint = Color(0xFF60A5FA),
                            onClick = onOpenAppInfo
                        )
                        if (!preferences.desktopLocked) {
                            CompactSystemPill(
                                icon = Icons.Rounded.VisibilityOff,
                                label = "Ocultar",
                                tint = Color(0xFFFBBF24),
                                onClick = {
                                    onHideApp()
                                    onDismiss()
                                }
                            )
                        }
                        if (!app.isSystemApp) {
                            CompactSystemPill(
                                icon = Icons.Rounded.DeleteOutline,
                                label = "Remover",
                                tint = Color(0xFFF87171),
                                onClick = {
                                    onDismiss()
                                    onUninstallApp()
                                }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (preferences.desktopLocked) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color(0xFF111827))
                        .border(1.dp, Color(0xFFFBBF24).copy(alpha = 0.35f), RoundedCornerShape(18.dp))
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = Color(0xFFFBBF24))
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "A Tela Inicial está bloqueada. Desbloqueie no menu rápido da tela inicial ou em Ajustes → Privacidade para editar.",
                        color = Color(0xFFE2E8F0),
                        fontSize = 12.5.sp
                    )
                }
                Spacer(modifier = Modifier.height(20.dp))
            } else {
                // Seletor Segmentado Moderno em 2 Abas
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF111827))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf("Pasta, Dock & Ordem", "Nome & Animação").forEachIndexed { idx, tabTitle ->
                        val active = selectedTab == idx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (active) Color(0xFF1D4ED8) else Color.Transparent)
                                .clickable { selectedTab = idx }
                                .padding(vertical = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = tabTitle,
                                color = Color.White,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 12.5.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (selectedTab == 0) {
                    // ABA 0: PASTA, DOCK & POSIÇÃO (Ações mais rápidas do dia a dia!)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(Color(0xFF111827))
                            .border(1.dp, Color.White.copy(alpha = 0.07f), RoundedCornerShape(22.dp))
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Posição Personalizada na Grade", color = Color(0xFF94A3B8), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedButton(
                                onClick = {
                                    onMoveOrderEarlier()
                                    onDismiss()
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Mover Antes", fontSize = 12.sp)
                            }
                            OutlinedButton(
                                onClick = {
                                    onMoveOrderLater()
                                    onDismiss()
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Mover Depois", fontSize = 12.sp)
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        }

                        if (preferences.homeDisplayMode == HomeDisplayMode.WITH_DRAWER) {
                            AssistChip(
                                onClick = {
                                    onTogglePinHome(!app.isPinnedToHome)
                                    onDismiss()
                                },
                                label = {
                                    Text(
                                        if (app.isPinnedToHome) "Remover da Tela Inicial"
                                        else "Fixar na Tela Inicial"
                                    )
                                },
                                leadingIcon = {
                                    Icon(Icons.Rounded.PushPin, contentDescription = null, tint = Color(0xFFF97316))
                                }
                            )
                        }

                        Text("Organizar em Pasta", color = Color(0xFF94A3B8), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AssistChip(
                                onClick = {
                                    onDismiss()
                                    onCreateNewFolderWithApp()
                                },
                                label = { Text("+ Nova Pasta") },
                                leadingIcon = {
                                    Icon(Icons.Rounded.CreateNewFolder, contentDescription = null, tint = Color(0xFFF97316))
                                }
                            )
                            if (app.folderId != null) {
                                AssistChip(
                                    onClick = {
                                        onMoveToFolder(null)
                                        onDismiss()
                                    },
                                    label = { Text("Tirar da Pasta") }
                                )
                            }
                            folders.forEach { folder ->
                                FilterChip(
                                    selected = app.folderId == folder.id,
                                    onClick = {
                                        onMoveToFolder(folder.id)
                                        onDismiss()
                                    },
                                    label = { Text(folder.name) },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.Folder, contentDescription = null, tint = Color(0xFF60A5FA), modifier = Modifier.size(16.dp))
                                    }
                                )
                            }
                        }

                        if (preferences.showDock) {
                            Text("Posição no Dock Inferior", color = Color(0xFF94A3B8), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (app.dockPosition != null) {
                                    AssistChip(
                                        onClick = {
                                            onAssignDockSlot(null)
                                            onDismiss()
                                        },
                                        label = { Text("Remover do Dock") }
                                    )
                                }
                                for (slot in 0 until preferences.dockSlotCount) {
                                    FilterChip(
                                        selected = app.dockPosition == slot,
                                        onClick = {
                                            onAssignDockSlot(slot)
                                            onDismiss()
                                        },
                                        label = { Text("Slot ${slot + 1}", fontSize = 12.sp) }
                                    )
                                }
                            }
                        }
                    }
                } else {
                    // ABA 1: NOME PERSONALIZADO, 1 OU 2 LINHAS & ÍCONE ANIMADO
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(Color(0xFF111827))
                            .border(1.dp, Color.White.copy(alpha = 0.07f), RoundedCornerShape(22.dp))
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = customLabelText,
                                onValueChange = { customLabelText = it },
                                label = { Text("Nome Exibido") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { customLabelText = app.originalLabel }) {
                                Icon(Icons.Rounded.Restore, contentDescription = "Restaurar original", tint = Color(0xFF94A3B8))
                            }
                        }

                        Text("Alinhamento de Linhas (Global)", color = Color(0xFF94A3B8), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            LabelLineMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = preferences.labelLineMode == mode,
                                    onClick = { onToggleLabelLineMode(mode) },
                                    label = { Text(mode.titlePt, fontSize = 11.5.sp) }
                                )
                            }
                        }

                        Text("Efeito de Ícone Animado", color = Color(0xFF94A3B8), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            AnimatedIconEffect.entries.forEach { effect ->
                                FilterChip(
                                    selected = selectedEffect == effect,
                                    onClick = { selectedEffect = effect },
                                    label = { Text(effect.titlePt, fontSize = 11.5.sp) }
                                )
                            }
                        }

                        if (selectedEffect == AnimatedIconEffect.CUSTOM_LOTTIE_OR_GIF) {
                            OutlinedButton(
                                onClick = {
                                    animatedFilePicker.launch(
                                        arrayOf("application/json", "image/gif", "image/webp", "*/*")
                                    )
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.UploadFile, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    if (customAnimatedUri.isNullOrBlank())
                                        "Selecionar Arquivo Lottie (.json) ou GIF/WebP"
                                    else
                                        "Trocar Arquivo Animado Selecionado"
                                )
                            }
                        }

                        Button(
                            onClick = {
                                val normalizedLabel = customLabelText.trim()
                                    .takeIf { it.isNotEmpty() && it != app.originalLabel }
                                onSaveCustomization(normalizedLabel, selectedEffect, customAnimatedUri)
                                onDismiss()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF97316)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Salvar Nome & Animação",
                                color = Color(0xFF1A0700),
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun CompactSystemPill(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(CircleShape)
            .background(Color(0xFF1E293B))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(14.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text(label, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
    }
}
