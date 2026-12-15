package com.vorticis.launcher

import com.vorticis.launcher.data.backup.VorticisBackupPayload
import com.vorticis.launcher.data.db.AppOverrideEntity
import com.vorticis.launcher.data.db.FolderEntity
import com.vorticis.launcher.model.AllAppsScrollStyle
import com.vorticis.launcher.model.AnimatedIconEffect
import com.vorticis.launcher.model.AppItem
import com.vorticis.launcher.model.FolderItem
import com.vorticis.launcher.model.HomeDisplayMode
import com.vorticis.launcher.model.HomeGridEntry
import com.vorticis.launcher.model.LabelLineMode
import com.vorticis.launcher.model.LauncherPreferences
import com.vorticis.launcher.model.LauncherSorter
import com.vorticis.launcher.model.SortMode
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LauncherModelsAndSortingTest {

    private fun sampleApp(
        pkg: String,
        label: String,
        customLabel: String? = null,
        customOrder: Int = Int.MAX_VALUE,
        launchCount: Int = 0
    ) = AppItem(
        componentKey = "$pkg/.MainActivity",
        packageName = pkg,
        activityName = "$pkg.MainActivity",
        originalLabel = label,
        customLabel = customLabel,
        customOrder = customOrder,
        launchCount = launchCount
    )

    @Test
    fun `alphabetical sort handles Portuguese accents properly`() {
        val apps = listOf(
            sampleApp("com.sec.camera", "Câmera"),
            sampleApp("com.app.audio", "Áudio"),
            sampleApp("com.sec.gallery", "Galeria"),
            sampleApp("com.app.bussola", "Bússola"),
            sampleApp("com.app.aviao", "Avião")
        )

        val sortedAsc = LauncherSorter.sortApps(apps, SortMode.ALPHABETICAL_ASC)
        assertEquals(
            listOf("Áudio", "Avião", "Bússola", "Câmera", "Galeria"),
            sortedAsc.map { it.displayLabel }
        )

        val sortedDesc = LauncherSorter.sortApps(apps, SortMode.ALPHABETICAL_DESC)
        assertEquals(
            listOf("Galeria", "Câmera", "Bússola", "Avião", "Áudio"),
            sortedDesc.map { it.displayLabel }
        )
    }

    @Test
    fun `custom app label overrides original label and resets when blank`() {
        val renamed = sampleApp("com.whatsapp", "WhatsApp", customLabel = "Mensagens VIP")
        val blankOverride = sampleApp("com.whatsapp", "WhatsApp", customLabel = "   ")

        assertEquals("Mensagens VIP", renamed.displayLabel)
        assertEquals("WhatsApp", blankOverride.displayLabel)
    }

    @Test
    fun `unified home entries sort folders and apps in custom or alphabetical order`() {
        val folder = FolderItem(id = 1L, name = "Bancos", customOrder = 2)
        val app1 = sampleApp("com.sec.browser", "Samsung Internet", customOrder = 0)
        val app2 = sampleApp("com.app.agenda", "Agenda", customOrder = 1)

        val entries = listOf(
            HomeGridEntry.FolderEntry(folder),
            HomeGridEntry.AppEntry(app1),
            HomeGridEntry.AppEntry(app2)
        )

        val customSorted = LauncherSorter.sortHomeEntries(entries, SortMode.CUSTOM)
        assertEquals(
            listOf("Samsung Internet", "Agenda", "Bancos"),
            customSorted.map { it.displayTitle }
        )

        val alphaSorted = LauncherSorter.sortHomeEntries(entries, SortMode.ALPHABETICAL_ASC)
        assertEquals(
            listOf("Agenda", "Bancos", "Samsung Internet"),
            alphaSorted.map { it.displayTitle }
        )
    }

    @Test
    fun `detects Samsung and Google dynamic Clock and Calendar packages`() {
        val samsungClock = sampleApp("com.sec.android.app.clockpackage", "Relógio")
        val samsungCalendar = sampleApp("com.samsung.android.calendar", "Calendário")
        val regularApp = sampleApp("com.spotify.music", "Spotify")

        assertTrue(samsungClock.isClockApp)
        assertFalse(samsungClock.isCalendarApp)

        assertTrue(samsungCalendar.isCalendarApp)
        assertFalse(samsungCalendar.isClockApp)

        assertFalse(regularApp.isClockApp)
        assertFalse(regularApp.isCalendarApp)
    }

    @Test
    fun `normalizeForSearch strips diacritics for fast accent-insensitive search`() {
        assertEquals("relogio", LauncherSorter.normalizeForSearch("Relógio"))
        assertEquals("configuracoes", LauncherSorter.normalizeForSearch("Configurações"))
    }

    @Test
    fun `backup payload serializes and restores preferences folders and animated overrides`() {
        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
        val payload = VorticisBackupPayload(
            preferences = LauncherPreferences(
                hasCompletedOnboarding = true,
                homeDisplayMode = HomeDisplayMode.HOME_ONLY_ALL_APPS,
                allAppsScrollStyle = AllAppsScrollStyle.HORIZONTAL_PAGED,
                labelLineMode = LabelLineMode.SINGLE_LINE,
                homeColumns = 5,
                refreshRateProfile = com.vorticis.launcher.model.RefreshRateProfile.OPTIMIZED_60HZ,
                activeWallpaperPreset = com.vorticis.launcher.model.LiveWallpaperPreset.SPIRAL_VORTEX,
                enabledBuiltInWidgets = listOf(
                    com.vorticis.launcher.model.BuiltInWidgetType.CLOCK_BATTERY,
                    com.vorticis.launcher.model.BuiltInWidgetType.SYSTEM_QUICK_PANEL
                ),
                quickNoteText = "Reunião 14h"
            ),
            folders = listOf(
                FolderEntity(id = 7L, name = "Jogos", colorArgb = 0xFF0E4A7B, customOrder = 0)
            ),
            appOverrides = listOf(
                AppOverrideEntity(
                    componentKey = "com.spotify.music/.MainActivity",
                    customLabel = "Música",
                    animatedEffectName = AnimatedIconEffect.EQUALIZER_BARS.name
                )
            )
        )

        val encoded = json.encodeToString(payload)
        val decoded = json.decodeFromString<VorticisBackupPayload>(encoded)

        assertTrue(decoded.preferences.hasCompletedOnboarding)
        assertEquals(LabelLineMode.SINGLE_LINE, decoded.preferences.labelLineMode)
        assertEquals(5, decoded.preferences.homeColumns)
        assertEquals(
            com.vorticis.launcher.model.RefreshRateProfile.OPTIMIZED_60HZ,
            decoded.preferences.refreshRateProfile
        )
        assertEquals(
            com.vorticis.launcher.model.LiveWallpaperPreset.SPIRAL_VORTEX,
            decoded.preferences.activeWallpaperPreset
        )
        assertEquals(2, decoded.preferences.enabledBuiltInWidgets.size)
        assertEquals("Reunião 14h", decoded.preferences.quickNoteText)
        assertEquals("Jogos", decoded.folders.single().name)
        assertEquals("Música", decoded.appOverrides.single().customLabel)
        assertEquals("EQUALIZER_BARS", decoded.appOverrides.single().animatedEffectName)
    }

    @Test
    fun `in-app updater compares semantic release versions accurately`() {
        assertTrue(com.vorticis.launcher.update.AppUpdateManager.isRemoteVersionNewer("1.1.0", "v1.2.0"))
        assertTrue(com.vorticis.launcher.update.AppUpdateManager.isRemoteVersionNewer("1.2.0", "v1.2.1"))
        assertTrue(com.vorticis.launcher.update.AppUpdateManager.isRemoteVersionNewer("1.2.0", "V2.0.0"))
        assertFalse(com.vorticis.launcher.update.AppUpdateManager.isRemoteVersionNewer("1.2.0", "v1.2.0"))
        assertFalse(com.vorticis.launcher.update.AppUpdateManager.isRemoteVersionNewer("1.2.0", "v1.1.9"))
    }
}
