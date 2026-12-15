package com.vorticis.launcher.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.vorticis.launcher.model.LiveWallpaperPreset
import com.vorticis.launcher.model.WallpaperSpeed
import com.vorticis.launcher.wallpaper.VorticisWallpaperRenderer

/**
 * Camada de Papel de Parede Animado integrada diretamente ao fundo do Vorticis Launcher:
 * - Sincronizada com withFrameNanos (VSYNC nativo de 60Hz/120Hz)
 * - Funciona instantaneamente com 1 toque sem exigir abertura de menus externos do Android
 */
@Composable
fun VorticisAnimatedWallpaperLayer(
    preset: LiveWallpaperPreset,
    speed: WallpaperSpeed,
    parallaxOffset: Float,
    ripples: List<VorticisWallpaperRenderer.TouchRipple>,
    modifier: Modifier = Modifier
) {
    if (preset == LiveWallpaperPreset.SYSTEM_WALLPAPER) return

    val renderer = remember { VorticisWallpaperRenderer() }
    var frameSec by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(preset, speed) {
        var startNanos = 0L
        while (true) {
            withFrameNanos { nanos ->
                if (startNanos == 0L) startNanos = nanos
                frameSec = (nanos - startNanos) / 1_000_000_000f
            }
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        renderer.render(
            canvas = drawContext.canvas.nativeCanvas,
            width = size.width,
            height = size.height,
            preset = preset,
            timeSec = frameSec,
            speedMultiplier = speed.multiplier,
            xOffset = parallaxOffset,
            ripples = ripples
        )
    }
}

/**
 * Galeria interativa com prévia animada em tempo real dos 6 temas de Papéis de Parede Animados Vorticis.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WallpaperGalleryDialog(
    currentPreset: LiveWallpaperPreset,
    currentSpeed: WallpaperSpeed,
    onDismiss: () -> Unit,
    onSelectPreset: (LiveWallpaperPreset) -> Unit,
    onSelectSpeed: (WallpaperSpeed) -> Unit,
    onApplyToSystemLockAndHome: () -> Unit,
    onOpenSystemLiveWallpapers: () -> Unit,
    onOpenGalleryPicker: () -> Unit
) {
    var previewSec by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        var startNanos = 0L
        while (true) {
            withFrameNanos { nanos ->
                if (startNanos == 0L) startNanos = nanos
                previewSec = (nanos - startNanos) / 1_000_000_000f
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .heightIn(max = 660.dp),
            shape = RoundedCornerShape(28.dp),
            color = Color(0xFF0B1120)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Wallpapers Animados Vorticis",
                            style = MaterialTheme.typography.titleLarge.copy(
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold
                            )
                        )
                        Text(
                            text = "6 temas animados VSYNC 60Hz prontos com 1 toque",
                            color = Color(0xFFF97316),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Fechar", tint = Color.White)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Velocidade da animação
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    WallpaperSpeed.entries.forEach { spd ->
                        FilterChip(
                            selected = currentSpeed == spd,
                            onClick = { onSelectSpeed(spd) },
                            label = { Text(spd.titlePt, fontSize = 11.5.sp) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Grade com pré-visualização animada ao vivo de cada tema
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    contentPadding = PaddingValues(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .heightIn(max = 370.dp)
                ) {
                    items(LiveWallpaperPreset.entries, key = { it.name }) { preset ->
                        val isSelected = currentPreset == preset
                        val cardRenderer = remember(preset) { VorticisWallpaperRenderer() }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(Color(0xFF1E293B))
                                .border(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = if (isSelected) Color(0xFFF97316) else Color.White.copy(alpha = 0.1f),
                                    shape = RoundedCornerShape(18.dp)
                                )
                                .clickable { onSelectPreset(preset) }
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(104.dp)
                            ) {
                                if (preset == LiveWallpaperPreset.SYSTEM_WALLPAPER) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(Color(0xFF0F172A)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.PhotoLibrary,
                                            contentDescription = null,
                                            tint = Color(0xFF3B82F6),
                                            modifier = Modifier.size(34.dp)
                                        )
                                    }
                                } else {
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        cardRenderer.render(
                                            canvas = drawContext.canvas.nativeCanvas,
                                            width = size.width,
                                            height = size.height,
                                            preset = preset,
                                            timeSec = previewSec,
                                            speedMultiplier = currentSpeed.multiplier,
                                            xOffset = 0.5f
                                        )
                                    }
                                }

                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = "Ativo",
                                        tint = Color(0xFFF97316),
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(8.dp)
                                            .size(22.dp)
                                    )
                                }
                            }

                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = preset.titlePt,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = preset.subtitlePt,
                                    color = Color(0xFF94A3B8),
                                    fontSize = 10.5.sp,
                                    maxLines = 2,
                                    lineHeight = 13.sp,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                FilledTonalButton(
                    onClick = onApplyToSystemLockAndHome,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Aplicar também no Sistema / Tela de Bloqueio", fontSize = 12.5.sp)
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = onOpenSystemLiveWallpapers,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Wallpaper, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Live Externos", fontSize = 11.5.sp)
                    }
                    OutlinedButton(
                        onClick = onOpenGalleryPicker,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Foto da Galeria", fontSize = 11.5.sp)
                    }
                }
            }
        }
    }
}
