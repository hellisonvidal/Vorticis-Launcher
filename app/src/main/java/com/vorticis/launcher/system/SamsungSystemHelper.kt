package com.vorticis.launcher.system

import android.annotation.SuppressLint
import android.app.Activity
import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.view.Window
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

/**
 * Integração dedicada para fluidez de hardware e recursos do sistema Android / Samsung One UI:
 * - Seleção do modo de tela de maior taxa de atualização (120Hz em telas Samsung Dynamic AMOLED)
 * - Expansão direta da barra de notificações / Quick Panel da One UI sem precisar alcançar o topo
 * - Modo descanso AMOLED (tela 100% apagada sem exigir BIND_ACCESSIBILITY_SERVICE)
 * - Atalho para definir o Vorticis como Tela Inicial padrão
 */
object SamsungSystemHelper {

    val isSamsungDevice: Boolean
        get() = Build.MANUFACTURER.equals("samsung", ignoreCase = true) ||
            Build.BRAND.equals("samsung", ignoreCase = true)

    fun getDeviceSummary(context: Context): String {
        val brand = Build.MANUFACTURER.replaceFirstChar { it.uppercase() }
        val model = Build.MODEL ?: "Android"
        val maxHz = getMaxSupportedRefreshRate(context).toInt()
        return "$brand $model • Até ${maxHz}Hz"
    }

    fun getMaxSupportedRefreshRate(context: Context): Float {
        return runCatching {
            val display = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                context.display
            } else {
                null
            } ?: run {
                @Suppress("DEPRECATION")
                val wm = context.getSystemService(Context.WINDOW_SERVICE) as android.view.WindowManager
                @Suppress("DEPRECATION")
                wm.defaultDisplay
            }
            display.supportedModes.maxOfOrNull { it.refreshRate } ?: display.refreshRate
        }.getOrDefault(60f)
    }

    fun applyHighRefreshRateMode(activity: Activity, enableHighHz: Boolean) {
        runCatching {
            val window: Window = activity.window ?: return
            val display = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                activity.display
            } else {
                @Suppress("DEPRECATION")
                window.windowManager.defaultDisplay
            } ?: return

            val currentMode = display.mode
            val modes = display.supportedModes

            val targetMode = if (enableHighHz) {
                modes
                    .filter {
                        it.physicalWidth == currentMode.physicalWidth &&
                            it.physicalHeight == currentMode.physicalHeight
                    }
                    .maxByOrNull { it.refreshRate }
                    ?: modes.maxByOrNull { it.refreshRate }
            } else {
                null
            }

            val params = window.attributes
            val desiredId = targetMode?.modeId ?: 0
            if (params.preferredDisplayModeId != desiredId) {
                params.preferredDisplayModeId = desiredId
                window.attributes = params
            }
        }
    }

    /**
     * Ativa ou desativa o Modo Descanso AMOLED (pixels 100% desligados + brilho mínimo + barras ocultas).
     */
    fun setAmoledSleepOverlay(activity: Activity, active: Boolean) {
        runCatching {
            val window = activity.window ?: return
            val controller = WindowCompat.getInsetsController(window, window.decorView)
            if (active) {
                controller.systemBarsBehavior =
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                controller.hide(WindowInsetsCompat.Type.systemBars())
                val params = window.attributes
                params.screenBrightness = 0.01f
                window.attributes = params
            } else {
                controller.show(WindowInsetsCompat.Type.systemBars())
                val params = window.attributes
                params.screenBrightness = -1f // Volta ao brilho automático do sistema
                window.attributes = params
            }
        }
    }

    /**
     * Expande o painel de notificações (Samsung One UI Quick Panel / Android Shade) via EXPAND_STATUS_BAR.
     */
    @SuppressLint("WrongConstant")
    fun expandNotificationsPanel(context: Context): Boolean {
        return runCatching {
            val statusBarService = context.getSystemService("statusbar") ?: return false
            val statusBarManagerClass = Class.forName("android.app.StatusBarManager")
            val expandMethod = statusBarManagerClass.getMethod("expandNotificationsPanel")
            expandMethod.invoke(statusBarService)
            true
        }.getOrDefault(false)
    }

    /**
     * Expande diretamente as Configurações Rápidas (Quick Settings).
     */
    @SuppressLint("WrongConstant")
    fun expandQuickSettingsPanel(context: Context): Boolean {
        return runCatching {
            val statusBarService = context.getSystemService("statusbar") ?: return false
            val statusBarManagerClass = Class.forName("android.app.StatusBarManager")
            val expandMethod = statusBarManagerClass.getMethod("expandSettingsPanel")
            expandMethod.invoke(statusBarService)
            true
        }.getOrElse {
            expandNotificationsPanel(context)
        }
    }

    fun createDefaultHomeRoleIntent(context: Context): Intent {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(RoleManager::class.java)
            if (roleManager != null &&
                roleManager.isRoleAvailable(RoleManager.ROLE_HOME) &&
                !roleManager.isRoleHeld(RoleManager.ROLE_HOME)
            ) {
                return roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME)
            }
        }
        return Intent(Settings.ACTION_HOME_SETTINGS)
    }

    fun isDefaultHomeLauncher(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(RoleManager::class.java)
            if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_HOME)) {
                return roleManager.isRoleHeld(RoleManager.ROLE_HOME)
            }
        }
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val resolveInfo = context.packageManager.resolveActivity(intent, 0)
        return resolveInfo?.activityInfo?.packageName == context.packageName
    }
}
