package com.vorticis.launcher.system

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.vorticis.launcher.LauncherActivity
import com.vorticis.launcher.R

/**
 * Botão oficial para a área expansível de Acessos Rápidos (Quick Panel) da Samsung One UI / Android.
 * Ao tocar, recolhe a barra de notificações e abre imediatamente as Configurações do Vorticis Launcher.
 */
class VorticisSettingsTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        updateTileAppearance()
    }

    private fun updateTileAppearance() {
        val tile = qsTile ?: return
        val isDefault = SamsungSystemHelper.isDefaultHomeLauncher(this)
        tile.label = getString(R.string.quick_tile_label)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = if (isDefault) "Padrão" else "Ajustes"
        }
        tile.state = if (isDefault) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.updateTile()
    }

    @SuppressLint("StartActivityAndCollapseDeprecated")
    override fun onClick() {
        super.onClick()
        val intent = Intent(this, LauncherActivity::class.java).apply {
            action = LauncherActivity.ACTION_OPEN_VORTICIS_SETTINGS
            putExtra(LauncherActivity.EXTRA_OPEN_SETTINGS, true)
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP
            )
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val pendingIntent = PendingIntent.getActivity(
                this,
                305,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            startActivityAndCollapse(pendingIntent)
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }
}
