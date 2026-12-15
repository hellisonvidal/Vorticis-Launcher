package com.vorticis.launcher.ui.components

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vorticis.launcher.model.AnimatedIconEffect
import com.vorticis.launcher.model.AppItem
import com.vorticis.launcher.model.FolderItem
import com.vorticis.launcher.model.HomeDisplayMode
import com.vorticis.launcher.model.LabelLineMode
import com.vorticis.launcher.model.LauncherPreferences

/**
 * Painel estilo Nova Launcher exibido ao segurar o toque em um aplicativo:
 * - Editar nome personalizado do aplicativo (com prévia ao vivo em 1 linha ou 2 linhas centralizadas)
 * - Definir ícone animado (efeitos vetoriais ou arquivo Lottie JSON / GIF / WebP)
 * - Mover para pasta existente ou criar nova pasta
 * - Fixar na Tela Inicial / Dock
 * - Mover posição na Ordem Personalizada
 * - Ocultar aplicativo, ver Informações do Sistema ou Desinstalar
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

    var customLabelText by remember(app.componentKey) {
        mutableStateOf(app.customLabel ?: app.originalLabel)
    }
    var selectedEffect by remember(app.componentKey) {
        mutableStateOf(app.animatedEffect)
    }
    var customAnimatedUri by remember(app.componentKey) {
        mutableStateOf(app.customAnimatedUri)
    }
    var showEditSection by remember { mutableStateOf(false) }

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
        containerColor = Color(0xFF0F172A),
        contentColor = Color.White
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            // Cabeçalho com prévia ao vivo do ícone + nome centralizado
            Row(
                modifier = Modifier.fillMaxWidth(),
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
                    iconSizeDp = 52.dp,
                    iconShapeStyle = preferences.iconShapeStyle,
                    showLabel = true,
                    labelLineMode = preferences.labelLineMode,
                    labelFontSizeSp = preferences.labelFontSizeSp,
                    enableDynamicClockCalendar = preferences.enableDynamicClockCalendar,
                    enableAnimatedIcons = true,
                    enableTouchPhysics = true,
                    onClick = {},
                    onLongClick = {},
                    modifier = Modifier.width(88.dp)
                )

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = customLabelText.ifBlank { app.originalLabel },
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Text(
                        text = app.packageName,
                        color = Color(0xFF94A3B8),
                        fontSize = 11.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AssistChip(
                            onClick = onOpenAppInfo,
                            label = { Text("Info", fontSize = 12.sp) },
                            leadingIcon = {
                                Icon(Icons.Rounded.Info, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        )
                        if (!app.isSystemApp) {
                            AssistChip(
                                onClick = {
                                    onDismiss()
                                    onUninstallApp()
                                },
                                label = { Text("Desinstalar", fontSize = 12.sp, color = Color(0xFFF87171)) },
                                leadingIcon = {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = null,
                                        tint = Color(0xFFF87171),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
            Spacer(modifier = Modifier.height(12.dp))

            if (preferences.desktopLocked) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF1E293B))
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = Color(0xFFFBBF24))
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "A Tela Inicial está bloqueada. Desbloqueie nas Configurações do Vorticis para editar nomes, pastas ou posições.",
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 13.sp
                    )
                }
                Spacer(modifier = Modifier.height(20.dp))
            } else {
                // Botão expandir edição de Nome & Ícone Animado
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF1E293B))
                        .clickable { showEditSection = !showEditSection }
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = null, tint = Color(0xFF38E8FF))
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Editar Nome & Ícone Animado",
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Personalizar rótulo (1 ou 2 linhas centralizadas) e animação",
                            color = Color(0xFF94A3B8),
                            fontSize = 12.sp
                        )
                    }
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color(0xFFA78BFA))
                }

                if (showEditSection) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF172033))
                            .padding(14.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = customLabelText,
                                onValueChange = { customLabelText = it },
                                label = { Text("Nome do Aplicativo") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { customLabelText = app.originalLabel }
                            ) {
                                Icon(
                                    Icons.Rounded.Restore,
                                    contentDescription = "Restaurar nome original",
                                    tint = Color(0xFF94A3B8)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = "Modo de Exibição dos Nomes (Global):",
                            color = Color(0xFFCBD5E1),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            LabelLineMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = preferences.labelLineMode == mode,
                                    onClick = { onToggleLabelLineMode(mode) },
                                    label = { Text(mode.titlePt, fontSize = 12.sp) }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = "Efeito de Ícone Animado:",
                            color = Color(0xFFCBD5E1),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.height(6.dp))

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
                            Spacer(modifier = Modifier.height(8.dp))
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
                                        "Escolher Arquivo Lottie (.json) ou GIF/WebP"
                                    else
                                        "Trocar Arquivo Animado Selecionado"
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        FilledTonalButton(
                            onClick = {
                                val normalizedLabel = customLabelText.trim()
                                    .takeIf { it.isNotEmpty() && it != app.originalLabel }
                                onSaveCustomization(normalizedLabel, selectedEffect, customAnimatedUri)
                                onDismiss()
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Salvar Nome e Animação")
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Organização em Pastas
                Text(
                    text = "Organização em Pastas",
                    color = Color(0xFF94A3B8),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(6.dp))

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
                        label = { Text("Nova Pasta") },
                        leadingIcon = {
                            Icon(Icons.Rounded.CreateNewFolder, contentDescription = null, tint = Color(0xFF38E8FF))
                        }
                    )

                    if (app.folderId != null) {
                        AssistChip(
                            onClick = {
                                onMoveToFolder(null)
                                onDismiss()
                            },
                            label = { Text("Remover da Pasta") }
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
                                Icon(
                                    Icons.Rounded.Folder,
                                    contentDescription = null,
                                    tint = Color(0xFF38E8FF),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Posicionamento na Tela Inicial / Dock / Ordem Personalizada
                Text(
                    text = "Posição na Tela Inicial & Dock",
                    color = Color(0xFF94A3B8),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(6.dp))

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
                        Spacer(modifier = Modifier.width(4.dp))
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
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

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
                            Icon(Icons.Rounded.PushPin, contentDescription = null, tint = Color(0xFF38E8FF))
                        }
                    )
                }

                if (preferences.showDock) {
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
                                label = { Text("Tirar do Dock") }
                            )
                        }
                        for (slot in 0 until preferences.dockSlotCount) {
                            FilterChip(
                                selected = app.dockPosition == slot,
                                onClick = {
                                    onAssignDockSlot(slot)
                                    onDismiss()
                                },
                                label = { Text("Dock ${slot + 1}", fontSize = 12.sp) }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Ocultar Aplicativo
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF1E293B))
                        .clickable {
                            onHideApp()
                            onDismiss()
                        }
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.VisibilityOff, contentDescription = null, tint = Color(0xFFF87171))
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text("Ocultar Aplicativo", color = Color.White, fontWeight = FontWeight.Medium)
                        Text(
                            "Pode ser restaurado em Configurações → Aplicativos Ocultos",
                            color = Color(0xFF94A3B8),
                            fontSize = 11.5.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}
