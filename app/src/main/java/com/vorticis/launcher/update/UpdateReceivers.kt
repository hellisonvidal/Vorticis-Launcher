package com.vorticis.launcher.update

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import java.io.File

/**
 * Recebe o status da sessão do PackageInstaller do Android:
 * - Quando o Android solicita confirmação do usuário (STATUS_PENDING_USER_ACTION), abre imediatamente o diálogo oficial de atualização
 * - Em caso de sucesso ou erro (ex: Bloqueador Automático da Samsung), notifica o AppUpdateManager com diagnóstico preciso
 */
class UpdateInstallReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val status = intent.getIntExtra(
            PackageInstaller.EXTRA_STATUS,
            PackageInstaller.STATUS_FAILURE
        )

        if (status == PackageInstaller.STATUS_PENDING_USER_ACTION) {
            @Suppress("DEPRECATION")
            val confirmIntent: Intent? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
            } else {
                intent.getParcelableExtra(Intent.EXTRA_INTENT)
            }

            if (confirmIntent != null) {
                confirmIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                runCatching { context.startActivity(confirmIntent) }
                return
            }
        }

        val statusMessage = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)
        val apkPath = intent.getStringExtra(AppUpdateManager.EXTRA_APK_PATH)

        AppUpdateManager.instance?.onPackageInstallerStatus(
            status = status,
            statusMessage = statusMessage,
            apkPath = apkPath
        )
    }
}

/**
 * Limpa automaticamente arquivos APK temporários da pasta cacheDir/updates assim que o pacote do Vorticis é atualizado.
 */
class UpdateCleanupReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            runCatching {
                File(context.cacheDir, "updates").listFiles()?.forEach { it.delete() }
            }
        }
    }
}
