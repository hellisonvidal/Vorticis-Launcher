package com.vorticis.launcher.system

import android.annotation.SuppressLint
import android.app.Activity
import android.app.StatusBarManager
import android.app.role.RoleManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Build
import android.provider.Settings
import android.view.Window
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.vorticis.launcher.R
import com.vorticis.launcher.model.RefreshRateProfile
import kotlin.math.abs

/**
 * Integração dedicada para fluidez 60Hz/120Hz e recursos do sistema Android / Samsung One UI:
 * - Perfil 60Hz Ultra-Fluido (trava cadência estável em 60Hz sem oscilação de VRR) e 120Hz Adaptativo
 * - Expansão direta da barra de notificações / Quick Panel da One UI
 * - Solicitação direta para adicionar o botão "Config. Vorticis" no Painel Rápido expansível da Samsung (API 33+)
 * - Lanterna rápida sem exigir permissão de Câmera
 */
object SamsungSystemHelper {

    val isSamsungDevice: Boolean
        get() = Build.MANUFACTURER.equals("samsung", ignoreCase = true) ||
            Build.BRAND.equals("samsung", ignoreCase = true)

    fun getDeviceSummary(context: Context): String {
        val brand = Build.MANUFACTURER.replaceFirstChar { it.uppercase() }
        val model = Build.MODEL ?: "Android"
        val currentHz = getCurrentRefreshRate(context).toInt()
        val maxHz = getMaxSupportedRefreshRate(context).toInt()
        return if (maxHz > 60) {
            "$brand $model • Tela ${currentHz}Hz (Máx ${maxHz}Hz)"
        } else {
            "$brand $model • Tela ${currentHz}Hz VSYNC"
        }
    }

    fun getCurrentRefreshRate(context: Context): Float {
        return runCatching {
            val display = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                context.display
            } else null
            display?.refreshRate ?: run {
                @Suppress("DEPRECATION")
                val wm = context.getSystemService(Context.WINDOW_SERVICE) as android.view.WindowManager
                @Suppress("DEPRECATION")
                wm.defaultDisplay.refreshRate
            }
        }.getOrDefault(60f)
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

    /**
     * Aplica o perfil de taxa de atualização escolhido:
     * - OPTIMIZED_60HZ: fixa o modo nativo estável de 60Hz (evita quedas/oscilações de taxa que causam micro-engasgos)
     * - ADAPTIVE_120HZ: seleciona o modo de maior Hz na resolução nativa
     */
    fun applyRefreshRateProfile(activity: Activity, profile: RefreshRateProfile) {
        runCatching {
            val window: Window = activity.window ?: return
            val display = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                activity.display
            } else {
                @Suppress("DEPRECATION")
                window.windowManager.defaultDisplay
            } ?: return

            val currentMode = display.mode
            val sameResModes = display.supportedModes.filter {
                it.physicalWidth == currentMode.physicalWidth &&
                    it.physicalHeight == currentMode.physicalHeight
            }

            val targetMode = when (profile) {
                RefreshRateProfile.OPTIMIZED_60HZ -> {
                    sameResModes.minByOrNull { abs(it.refreshRate - 60f) }
                }
                RefreshRateProfile.ADAPTIVE_120HZ -> {
                    sameResModes.maxByOrNull { it.refreshRate }
                        ?: display.supportedModes.maxByOrNull { it.refreshRate }
                }
            }

            val params = window.attributes
            val desiredId = targetMode?.modeId ?: 0
            if (params.preferredDisplayModeId != desiredId) {
                params.preferredDisplayModeId = desiredId
                window.attributes = params
            }
        }
    }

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
                params.screenBrightness = -1f
                window.attributes = params
            }
        }
    }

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

    /**
     * Solicita ao Android 13+ / Samsung One UI 5+ a inclusão automática do botão "Config. Vorticis"
     * na área expansível de Acessos Rápidos (Quick Panel). Em Android 9-12, abre o painel rápido
     * para o usuário arrastar o botão pelo ícone de lápis (Editar).
     */
    fun requestAddQuickSettingsTile(
        context: Context,
        onResult: (message: String) -> Unit
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val statusBarManager = context.getSystemService(StatusBarManager::class.java)
            if (statusBarManager != null) {
                val component = ComponentName(context, VorticisSettingsTileService::class.java)
                val icon = Icon.createWithResource(context, R.drawable.ic_quick_tile_vorticis)
                statusBarManager.requestAddTileService(
                    component,
                    context.getString(R.string.quick_tile_label),
                    icon,
                    context.mainExecutor
                ) { resultCode ->
                    when (resultCode) {
                        StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED -> {
                            onResult("Botão \"Config. Vorticis\" adicionado aos Acessos Rápidos!")
                        }
                        StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED -> {
                            onResult("O botão \"Config. Vorticis\" já está nos seus Acessos Rápidos!")
                        }
                        else -> {
                            onResult("Você também pode adicioná-lo abrindo o Painel Rápido → Editar (Lápis).")
                        }
                    }
                }
                return
            }
        }
        expandQuickSettingsPanel(context)
        onResult("No Painel Rápido, toque no ícone de Lápis (Editar) e arraste \"Config. Vorticis\".")
    }

    /**
     * Alterna a lanterna traseira via CameraManager (não requer permissão CAMERA).
     */
    fun toggleTorch(context: Context, currentState: Boolean): Boolean {
        return runCatching {
            val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
            val cameraId = cameraManager.cameraIdList.firstOrNull { id ->
                val chars = cameraManager.getCameraCharacteristics(id)
                val hasFlash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                val lensFacing = chars.get(CameraCharacteristics.LENS_FACING)
                hasFlash && lensFacing == CameraCharacteristics.LENS_FACING_BACK
            } ?: cameraManager.cameraIdList.firstOrNull { id ->
                cameraManager.getCameraCharacteristics(id)
                    .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            } ?: return currentState

            val next = !currentState
            cameraManager.setTorchMode(cameraId, next)
            next
        }.getOrDefault(currentState)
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
