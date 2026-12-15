package com.vorticis.launcher.update

import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.runtime.Immutable
import androidx.core.content.FileProvider
import com.vorticis.launcher.BuildConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.Locale

@Immutable
data class RemoteReleaseInfo(
    val tagName: String,
    val versionName: String,
    val title: String,
    val notes: String,
    val htmlUrl: String,
    val apkDownloadUrl: String?,
    val apkSizeBytes: Long,
    val apkSha256: String?
)

@Immutable
sealed interface UpdateUiState {
    data object Idle : UpdateUiState
    data object Checking : UpdateUiState
    data class UpToDate(val currentVersion: String) : UpdateUiState
    data class ReleaseBuilding(val tagName: String, val htmlUrl: String) : UpdateUiState
    data class UpdateAvailable(val release: RemoteReleaseInfo) : UpdateUiState
    data class Downloading(
        val release: RemoteReleaseInfo,
        val progress: Float,
        val downloadedMb: Float,
        val totalMb: Float
    ) : UpdateUiState
    data class ReadyToInstall(
        val release: RemoteReleaseInfo,
        val apkPath: String,
        val sha256Verified: Boolean,
        val signatureVerified: Boolean,
        val needsInstallPermission: Boolean
    ) : UpdateUiState
    data class Installing(val release: RemoteReleaseInfo) : UpdateUiState
    data class Error(
        val message: String,
        val isSamsungAutoBlockerHint: Boolean = false,
        val readyApkPath: String? = null,
        val release: RemoteReleaseInfo? = null
    ) : UpdateUiState
}

@Serializable
private data class GitHubReleaseDto(
    @SerialName("tag_name") val tagName: String = "",
    @SerialName("name") val name: String = "",
    @SerialName("body") val body: String = "",
    @SerialName("html_url") val htmlUrl: String = "",
    @SerialName("draft") val draft: Boolean = false,
    @SerialName("prerelease") val prerelease: Boolean = false,
    @SerialName("assets") val assets: List<GitHubAssetDto> = emptyList()
)

@Serializable
private data class GitHubAssetDto(
    @SerialName("name") val name: String = "",
    @SerialName("browser_download_url") val browserDownloadUrl: String = "",
    @SerialName("size") val size: Long = 0L,
    @SerialName("digest") val digest: String? = null
)

/**
 * Gerenciador de atualização interna (Self-Updater) do Vorticis Launcher:
 * - Consulta a GitHub Releases API de hellisonvidal/Vorticis-Launcher
 * - Valida tamanho em bytes, hash SHA-256, integridade do arquivo APK, versionCode e igualdade do certificado de assinatura ANTES de instalar
 * - Instala via PackageInstaller.Session nativo com fsync + fallback via FileProvider
 */
class AppUpdateManager(
    private val context: Context,
    private val scope: CoroutineScope
) {
    private val json = Json { ignoreUnknownKeys = true }
    private val updatesDir = File(context.cacheDir, "updates")

    private val _updateState = MutableStateFlow<UpdateUiState>(UpdateUiState.Idle)
    val updateState: StateFlow<UpdateUiState> = _updateState.asStateFlow()

    @Volatile
    private var pendingAutoInstallAfterPermission: Boolean = false

    init {
        instance = this
    }

    fun canRequestPackageInstalls(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun openInstallUnknownAppsPermissionSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            pendingAutoInstallAfterPermission = true
            runCatching {
                val intent = Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${context.packageName}")
                ).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            }
        }
    }

    fun openSamsungSecuritySettings() {
        runCatching {
            val intent = Intent(Settings.ACTION_SECURITY_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    /**
     * Chamado quando o usuário retorna à LauncherActivity (ex: após conceder a permissão "Instalar apps desconhecidos").
     */
    fun onActivityResumed() {
        val current = _updateState.value
        if (current is UpdateUiState.ReadyToInstall) {
            val hasPerm = canRequestPackageInstalls()
            if (current.needsInstallPermission && hasPerm) {
                val updatedState = current.copy(needsInstallPermission = false)
                _updateState.value = updatedState
                if (pendingAutoInstallAfterPermission) {
                    pendingAutoInstallAfterPermission = false
                    installReadyUpdate(useSystemViewFallback = false)
                }
            }
        }
    }

    fun checkForUpdates(silentIfUpToDate: Boolean = false) {
        if (_updateState.value is UpdateUiState.Checking ||
            _updateState.value is UpdateUiState.Downloading
        ) return

        if (!silentIfUpToDate) {
            _updateState.value = UpdateUiState.Checking
        }

        scope.launch(Dispatchers.IO) {
            runCatching {
                val dto = fetchLatestReleaseDto()
                val cleanRemoteVer = dto.tagName.trim().removePrefix("v").removePrefix("V")
                val currentVer = BuildConfig.VERSION_NAME

                if (!isRemoteVersionNewer(currentVer, dto.tagName)) {
                    if (!silentIfUpToDate) {
                        _updateState.value = UpdateUiState.UpToDate(currentVer)
                    } else if (_updateState.value is UpdateUiState.Checking) {
                        _updateState.value = UpdateUiState.Idle
                    }
                    return@launch
                }

                val apkAsset = dto.assets.firstOrNull {
                    it.name.endsWith(".apk", ignoreCase = true)
                }

                if (apkAsset == null || apkAsset.browserDownloadUrl.isBlank()) {
                    if (!silentIfUpToDate) {
                        _updateState.value = UpdateUiState.ReleaseBuilding(
                            tagName = dto.tagName,
                            htmlUrl = dto.htmlUrl
                        )
                    }
                    return@launch
                }

                val sha256 = apkAsset.digest
                    ?.takeIf { it.startsWith("sha256:", ignoreCase = true) }
                    ?.substringAfter(':')
                    ?.trim()

                val releaseInfo = RemoteReleaseInfo(
                    tagName = dto.tagName,
                    versionName = cleanRemoteVer,
                    title = dto.name.ifBlank { "Vorticis Launcher ${dto.tagName}" },
                    notes = dto.body.trim(),
                    htmlUrl = dto.htmlUrl,
                    apkDownloadUrl = apkAsset.browserDownloadUrl,
                    apkSizeBytes = apkAsset.size,
                    apkSha256 = sha256
                )

                // Se já foi baixado anteriormente e continua íntegro, vai direto para ReadyToInstall
                val existingApk = File(updatesDir, "Vorticis-Launcher-${dto.tagName}.apk")
                if (existingApk.exists()) {
                    val verification = verifyDownloadedApk(existingApk, releaseInfo)
                    if (verification.isSuccess) {
                        val (shaOk, sigOk) = verification.getOrThrow()
                        _updateState.value = UpdateUiState.ReadyToInstall(
                            release = releaseInfo,
                            apkPath = existingApk.absolutePath,
                            sha256Verified = shaOk,
                            signatureVerified = sigOk,
                            needsInstallPermission = !canRequestPackageInstalls()
                        )
                        return@launch
                    } else {
                        existingApk.delete()
                    }
                }

                _updateState.value = UpdateUiState.UpdateAvailable(releaseInfo)
            }.onFailure { err ->
                if (!silentIfUpToDate) {
                    _updateState.value = UpdateUiState.Error(
                        message = "Não foi possível verificar atualizações: ${err.localizedMessage ?: "Verifique sua conexão com a internet."}"
                    )
                }
            }
        }
    }

    fun downloadUpdate(release: RemoteReleaseInfo) {
        val url = release.apkDownloadUrl ?: return
        scope.launch(Dispatchers.IO) {
            runCatching {
                updatesDir.mkdirs()
                // Remove APKs antigos em cache para evitar falta de espaço
                updatesDir.listFiles()?.forEach { f ->
                    if (f.name != "Vorticis-Launcher-${release.tagName}.apk") {
                        runCatching { f.delete() }
                    }
                }

                val partFile = File(updatesDir, "download_${release.tagName}.apk.part")
                val finalFile = File(updatesDir, "Vorticis-Launcher-${release.tagName}.apk")
                partFile.delete()

                val totalExpected = release.apkSizeBytes
                val totalMb = if (totalExpected > 0) totalExpected / (1024f * 1024f) else 4.5f
                _updateState.value = UpdateUiState.Downloading(release, 0f, 0f, totalMb)

                val digest = MessageDigest.getInstance("SHA-256")
                val conn = openFollowingRedirects(url)
                try {
                    val contentLen = conn.contentLengthLong.takeIf { it > 0 } ?: totalExpected
                    val effectiveTotalMb = if (contentLen > 0) contentLen / (1024f * 1024f) else totalMb

                    conn.inputStream.buffered(32 * 1024).use { input ->
                        FileOutputStream(partFile).use { output ->
                            val buffer = ByteArray(32 * 1024)
                            var downloaded = 0L
                            var lastEmitMs = 0L

                            while (true) {
                                val read = input.read(buffer)
                                if (read == -1) break
                                output.write(buffer, 0, read)
                                digest.update(buffer, 0, read)
                                downloaded += read

                                val now = System.currentTimeMillis()
                                if (now - lastEmitMs >= 80L) {
                                    lastEmitMs = now
                                    val prog = if (contentLen > 0) {
                                        (downloaded.toFloat() / contentLen.toFloat()).coerceIn(0f, 0.99f)
                                    } else 0.5f
                                    _updateState.value = UpdateUiState.Downloading(
                                        release = release,
                                        progress = prog,
                                        downloadedMb = downloaded / (1024f * 1024f),
                                        totalMb = effectiveTotalMb
                                    )
                                }
                            }
                            output.flush()
                            runCatching { output.fd.sync() }
                        }
                    }
                } finally {
                    conn.disconnect()
                }

                val computedHex = digest.digest().joinToString("") { "%02x".format(it) }
                if (!release.apkSha256.isNullOrBlank() &&
                    !computedHex.equals(release.apkSha256, ignoreCase = true)
                ) {
                    partFile.delete()
                    error("Falha na verificação SHA-256 do arquivo baixado (download corrompido). Tente novamente.")
                }

                val verification = verifyDownloadedApk(partFile, release, precomputedShaOk = !release.apkSha256.isNullOrBlank())
                if (verification.isFailure) {
                    val reason = verification.exceptionOrNull()?.message ?: "APK inválido."
                    partFile.delete()
                    error(reason)
                }

                finalFile.delete()
                if (!partFile.renameTo(finalFile)) {
                    partFile.copyTo(finalFile, overwrite = true)
                    partFile.delete()
                }

                val (shaOk, sigOk) = verification.getOrThrow()
                _updateState.value = UpdateUiState.ReadyToInstall(
                    release = release,
                    apkPath = finalFile.absolutePath,
                    sha256Verified = shaOk,
                    signatureVerified = sigOk,
                    needsInstallPermission = !canRequestPackageInstalls()
                )
            }.onFailure { err ->
                _updateState.value = UpdateUiState.Error(
                    message = err.message ?: "Erro ao baixar atualização.",
                    release = release
                )
            }
        }
    }

    fun installReadyUpdate(useSystemViewFallback: Boolean = false) {
        val current = _updateState.value
        val (release, apkPath) = when (current) {
            is UpdateUiState.ReadyToInstall -> current.release to current.apkPath
            is UpdateUiState.Error -> {
                val r = current.release
                val p = current.readyApkPath
                if (r != null && p != null) r to p else return
            }
            else -> return
        }

        val apkFile = File(apkPath)
        if (!apkFile.exists()) {
            _updateState.value = UpdateUiState.UpdateAvailable(release)
            return
        }

        if (!canRequestPackageInstalls()) {
            _updateState.value = UpdateUiState.ReadyToInstall(
                release = release,
                apkPath = apkPath,
                sha256Verified = true,
                signatureVerified = true,
                needsInstallPermission = true
            )
            openInstallUnknownAppsPermissionSettings()
            return
        }

        if (useSystemViewFallback) {
            launchFileProviderInstaller(apkFile, release)
            return
        }

        _updateState.value = UpdateUiState.Installing(release)
        scope.launch(Dispatchers.IO) {
            runCatching {
                commitPackageInstallerSession(apkFile, release)
            }.onFailure {
                withContext(Dispatchers.Main) {
                    launchFileProviderInstaller(apkFile, release)
                }
            }
        }
    }

    private fun commitPackageInstallerSession(apkFile: File, release: RemoteReleaseInfo) {
        val packageInstaller = context.packageManager.packageInstaller

        // Limpa sessões antigas pendentes deste mesmo app para evitar limite de sessões
        runCatching {
            packageInstaller.mySessions.forEach { info ->
                packageInstaller.abandonSession(info.sessionId)
            }
        }

        val params = PackageInstaller.SessionParams(
            PackageInstaller.SessionParams.MODE_FULL_INSTALL
        ).apply {
            setAppPackageName(context.packageName)
            setSize(apkFile.length())
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                setRequestUpdateOwnership(true)
            }
        }

        val sessionId = packageInstaller.createSession(params)
        packageInstaller.openSession(sessionId).use { session ->
            FileInputStream(apkFile).use { input ->
                session.openWrite("base.apk", 0, apkFile.length()).use { output ->
                    input.copyTo(output, bufferSize = 64 * 1024)
                    session.fsync(output)
                }
            }

            val callbackIntent = Intent(context, UpdateInstallReceiver::class.java).apply {
                component = ComponentName(context, UpdateInstallReceiver::class.java)
                putExtra(EXTRA_APK_PATH, apkFile.absolutePath)
                putExtra(EXTRA_RELEASE_TAG, release.tagName)
            }
            val pendingFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
            } else {
                PendingIntent.FLAG_UPDATE_CURRENT
            }
            val statusReceiver = PendingIntent.getBroadcast(
                context,
                sessionId,
                callbackIntent,
                pendingFlags
            )
            session.commit(statusReceiver.intentSender)
        }
    }

    private fun launchFileProviderInstaller(apkFile: File, release: RemoteReleaseInfo) {
        runCatching {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile
            )
            val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                putExtra(Intent.EXTRA_NOT_UNKNOWN_SOURCE, true)
                putExtra(Intent.EXTRA_INSTALLER_PACKAGE_NAME, context.packageName)
            }
            _updateState.value = UpdateUiState.ReadyToInstall(
                release = release,
                apkPath = apkFile.absolutePath,
                sha256Verified = true,
                signatureVerified = true,
                needsInstallPermission = false
            )
            context.startActivity(viewIntent)
        }.onFailure { err ->
            _updateState.value = UpdateUiState.Error(
                message = "Não foi possível iniciar o instalador do sistema: ${err.localizedMessage}",
                readyApkPath = apkFile.absolutePath,
                release = release
            )
        }
    }

    internal fun onPackageInstallerStatus(
        status: Int,
        statusMessage: String?,
        apkPath: String?
    ) {
        val currentRelease = when (val st = _updateState.value) {
            is UpdateUiState.Installing -> st.release
            is UpdateUiState.ReadyToInstall -> st.release
            is UpdateUiState.Error -> st.release
            else -> null
        }

        when (status) {
            PackageInstaller.STATUS_SUCCESS -> {
                cleanupCachedUpdates()
                _updateState.value = UpdateUiState.UpToDate(
                    currentRelease?.versionName ?: BuildConfig.VERSION_NAME
                )
            }
            PackageInstaller.STATUS_FAILURE_ABORTED -> {
                if (currentRelease != null && !apkPath.isNullOrBlank()) {
                    _updateState.value = UpdateUiState.ReadyToInstall(
                        release = currentRelease,
                        apkPath = apkPath,
                        sha256Verified = true,
                        signatureVerified = true,
                        needsInstallPermission = !canRequestPackageInstalls()
                    )
                } else {
                    _updateState.value = UpdateUiState.Idle
                }
            }
            PackageInstaller.STATUS_FAILURE_BLOCKED -> {
                _updateState.value = UpdateUiState.Error(
                    message = "Instalação bloqueada pela proteção do aparelho (ex: Bloqueador Automático da Samsung). Desative temporariamente o Bloqueador Automático em Segurança e Privacidade e toque em \"Instalar Agora\" (o download já está salvo!).",
                    isSamsungAutoBlockerHint = true,
                    readyApkPath = apkPath,
                    release = currentRelease
                )
            }
            PackageInstaller.STATUS_FAILURE_CONFLICT,
            PackageInstaller.STATUS_FAILURE_INCOMPATIBLE -> {
                _updateState.value = UpdateUiState.Error(
                    message = "Conflito de assinatura detectado com a versão instalada. Desinstale a versão antiga apenas uma vez e instale a nova versão para ativar atualizações diretas.",
                    readyApkPath = apkPath,
                    release = currentRelease
                )
            }
            PackageInstaller.STATUS_FAILURE_STORAGE -> {
                _updateState.value = UpdateUiState.Error(
                    message = "Espaço de armazenamento insuficiente no aparelho para concluir a atualização.",
                    readyApkPath = apkPath,
                    release = currentRelease
                )
            }
            else -> {
                _updateState.value = UpdateUiState.Error(
                    message = "O instalador retornou um erro (${statusMessage ?: "código $status"}). Toque em \"Usar Instalador Alternativo\" abaixo.",
                    readyApkPath = apkPath,
                    release = currentRelease
                )
            }
        }
    }

    fun cleanupCachedUpdates() {
        runCatching {
            updatesDir.listFiles()?.forEach { it.delete() }
        }
    }

    /**
     * Inspeciona localmente o APK baixado antes de chamar o PackageInstaller:
     * - Tamanho exato
     * - Integridade do manifesto e nome do pacote
     * - VersionCode >= instalado (evita erro de downgrade)
     * - Certificado de assinatura igual ao app atualmente instalado (evita erro "App não instalado")
     */
    private fun verifyDownloadedApk(
        apkFile: File,
        release: RemoteReleaseInfo,
        precomputedShaOk: Boolean = false
    ): Result<Pair<Boolean, Boolean>> = runCatching {
        if (!apkFile.exists() || apkFile.length() < 100_000L) {
            error("O arquivo APK baixado está incompleto.")
        }
        if (release.apkSizeBytes > 0L && apkFile.length() != release.apkSizeBytes) {
            error("Tamanho do APK divergente (${apkFile.length()} de ${release.apkSizeBytes} bytes).")
        }

        val shaVerified = if (precomputedShaOk) {
            true
        } else if (!release.apkSha256.isNullOrBlank()) {
            val md = MessageDigest.getInstance("SHA-256")
            FileInputStream(apkFile).use { input ->
                val buf = ByteArray(32 * 1024)
                while (true) {
                    val r = input.read(buf)
                    if (r == -1) break
                    md.update(buf, 0, r)
                }
            }
            val hex = md.digest().joinToString("") { "%02x".format(it) }
            if (!hex.equals(release.apkSha256, ignoreCase = true)) {
                error("Verificação SHA-256 falhou.")
            }
            true
        } else {
            false
        }

        val pm = context.packageManager
        @Suppress("DEPRECATION")
        val archiveInfo: PackageInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getPackageArchiveInfo(
                apkFile.absolutePath,
                PackageManager.PackageInfoFlags.of(PackageManager.GET_SIGNING_CERTIFICATES.toLong())
            )
        } else {
            pm.getPackageArchiveInfo(apkFile.absolutePath, PackageManager.GET_SIGNING_CERTIFICATES)
        } ?: error("O pacote APK baixado está corrompido e não pôde ser lido pelo Android.")

        if (archiveInfo.packageName != context.packageName) {
            error("Pacote inválido (${archiveInfo.packageName}).")
        }

        @Suppress("DEPRECATION")
        val installedInfo: PackageInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getPackageInfo(
                context.packageName,
                PackageManager.PackageInfoFlags.of(PackageManager.GET_SIGNING_CERTIFICATES.toLong())
            )
        } else {
            pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
        }

        if (archiveInfo.longVersionCode < installedInfo.longVersionCode) {
            error("A versão baixada (código ${archiveInfo.longVersionCode}) é anterior à instalada (${installedInfo.longVersionCode}).")
        }

        val archiveCertDigests = extractCertDigests(archiveInfo)
        val installedCertDigests = extractCertDigests(installedInfo)

        val signatureMatches = if (archiveCertDigests.isNotEmpty() && installedCertDigests.isNotEmpty()) {
            val match = archiveCertDigests.intersect(installedCertDigests).isNotEmpty()
            if (!match) {
                error("O certificado de assinatura da nova versão difere da versão instalada no celular. Desinstale a versão antiga uma vez para migrar para a chave oficial.")
            }
            true
        } else {
            false
        }

        shaVerified to signatureMatches
    }

    private fun extractCertDigests(info: PackageInfo): Set<String> {
        val signingInfo = info.signingInfo ?: return emptySet()
        val sigs = if (signingInfo.hasMultipleSigners()) {
            signingInfo.apkContentsSigners
        } else {
            signingInfo.signingCertificateHistory
        } ?: return emptySet()

        return sigs.map { sig ->
            MessageDigest.getInstance("SHA-256")
                .digest(sig.toByteArray())
                .joinToString("") { "%02x".format(it) }
        }.toSet()
    }

    private fun fetchLatestReleaseDto(): GitHubReleaseDto {
        val conn = openFollowingRedirects(GITHUB_LATEST_RELEASE_API, isApiJson = true)
        try {
            val code = conn.responseCode
            if (code !in 200..299) {
                error("Servidor GitHub retornou HTTP $code.")
            }
            val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            return json.decodeFromString<GitHubReleaseDto>(body)
        } finally {
            conn.disconnect()
        }
    }

    private fun openFollowingRedirects(
        initialUrl: String,
        isApiJson: Boolean = false
    ): HttpURLConnection {
        var currentUrl = initialUrl
        var redirects = 0
        while (redirects < 6) {
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15_000
                readTimeout = 30_000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "Vorticis-Launcher/${BuildConfig.VERSION_NAME} (Android)")
                if (isApiJson) {
                    setRequestProperty("Accept", "application/vnd.github+json")
                }
            }
            val code = conn.responseCode
            if (code in 301..308) {
                val location = conn.getHeaderField("Location")
                conn.disconnect()
                if (location.isNullOrBlank()) error("Redirecionamento inválido.")
                currentUrl = URL(URL(currentUrl), location).toString()
                redirects++
                continue
            }
            return conn
        }
        error("Muitos redirecionamentos HTTP.")
    }

    companion object {
        private const val GITHUB_LATEST_RELEASE_API =
            "https://api.github.com/repos/hellisonvidal/Vorticis-Launcher/releases/latest"

        const val EXTRA_APK_PATH = "com.vorticis.launcher.update.EXTRA_APK_PATH"
        const val EXTRA_RELEASE_TAG = "com.vorticis.launcher.update.EXTRA_RELEASE_TAG"

        @Volatile
        internal var instance: AppUpdateManager? = null

        fun parseSemVerParts(versionOrTag: String): List<Int> {
            val cleaned = versionOrTag.trim()
                .lowercase(Locale.ROOT)
                .removePrefix("v")
                .substringBefore('-')
                .substringBefore('+')
            if (cleaned.isBlank()) return emptyList()
            return cleaned.split('.').map { it.toIntOrNull() ?: 0 }
        }

        fun isRemoteVersionNewer(currentVersion: String, remoteTag: String): Boolean {
            val curr = parseSemVerParts(currentVersion)
            val rem = parseSemVerParts(remoteTag)
            if (rem.isEmpty()) return false
            val maxLen = maxOf(curr.size, rem.size)
            for (i in 0 until maxLen) {
                val c = curr.getOrElse(i) { 0 }
                val r = rem.getOrElse(i) { 0 }
                if (r > c) return true
                if (r < c) return false
            }
            return false
        }
    }
}
