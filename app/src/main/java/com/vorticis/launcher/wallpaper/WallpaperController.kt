package com.vorticis.launcher.wallpaper

import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.IBinder

/**
 * Utilitário para aplicar Papéis de Parede Animados (Live Wallpapers), abrir o seletor
 * da Samsung One UI / Android e transmitir paralaxe e toques para o papel de parede ativo.
 */
class WallpaperController(private val context: Context) {

    private val wallpaperManager: WallpaperManager = WallpaperManager.getInstance(context)

    val isLiveWallpaperActive: Boolean
        get() = runCatching { wallpaperManager.wallpaperInfo != null }.getOrDefault(false)

    val activeLiveWallpaperLabel: String?
        get() = runCatching {
            wallpaperManager.wallpaperInfo?.loadLabel(context.packageManager)?.toString()
        }.getOrNull()

    /**
     * Abre diretamente a pré-visualização do papel de parede animado Vorticis Aurora 120Hz.
     */
    fun openVorticisLiveWallpaperPreview() {
        val component = ComponentName(context, VorticisAuroraWallpaperService::class.java)
        val intent = Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).apply {
            putExtra(WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT, component)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching {
            context.startActivity(intent)
        }.onFailure {
            openSystemLiveWallpaperChooser()
        }
    }

    /**
     * Abre o seletor de todos os Papéis de Parede Animados instalados no celular.
     */
    fun openSystemLiveWallpaperChooser() {
        val intent = Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching {
            context.startActivity(intent)
        }.onFailure {
            openStandardWallpaperPicker()
        }
    }

    /**
     * Abre o seletor de Papel de Parede e Estilo da Samsung One UI / Android.
     */
    fun openStandardWallpaperPicker() {
        runCatching {
            val chooser = Intent.createChooser(
                Intent(Intent.ACTION_SET_WALLPAPER),
                "Escolher Papel de Parede"
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        }
    }

    /**
     * Atualiza o deslocamento horizontal de paralaxe do papel de parede conforme o usuário desliza páginas.
     */
    fun updateParallaxOffset(windowToken: IBinder?, pageProgressNormalized: Float, pageCount: Int) {
        if (windowToken == null) return
        runCatching {
            val steps = if (pageCount > 1) 1f / (pageCount - 1).toFloat() else 1f
            wallpaperManager.setWallpaperOffsetSteps(steps, 1f)
            wallpaperManager.setWallpaperOffsets(
                windowToken,
                pageProgressNormalized.coerceIn(0f, 1f),
                0.5f
            )
        }
    }

    /**
     * Envia eventos de toque para papéis de parede animados interativos.
     */
    fun sendTapToWallpaper(windowToken: IBinder?, x: Int, y: Int) {
        if (windowToken == null) return
        runCatching {
            wallpaperManager.sendWallpaperCommand(
                windowToken,
                WallpaperManager.COMMAND_TAP,
                x,
                y,
                0,
                null
            )
        }
    }
}
