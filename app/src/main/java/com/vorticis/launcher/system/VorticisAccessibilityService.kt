package com.vorticis.launcher.system

import android.accessibilityservice.AccessibilityService
import android.os.Build
import android.view.accessibility.AccessibilityEvent

/**
 * Serviço de acessibilidade ultraleve usado exclusivamente para executar ações globais de gestos
 * estilo Nova Launcher (como Duplo Toque para Bloquear a Tela e Expandir Painel de Notificações).
 * Não lê conteúdo de tela nem monitora eventos de digitação.
 */
class VorticisAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Intencionalmente vazio: nenhum evento de tela é monitorado
    }

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        if (instance === this) {
            instance = null
        }
        super.onDestroy()
    }

    fun lockScreen(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)
        } else {
            false
        }
    }

    fun expandNotifications(): Boolean = performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS)

    fun expandQuickSettings(): Boolean = performGlobalAction(GLOBAL_ACTION_QUICK_SETTINGS)

    companion object {
        @Volatile
        var instance: VorticisAccessibilityService? = null
            private set

        val isRunning: Boolean
            get() = instance != null
    }
}
