package com.vorticis.launcher.model

import android.graphics.Bitmap
import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable
import java.text.Collator
import java.util.Locale

@Serializable
enum class HomeDisplayMode(val titlePt: String, val subtitlePt: String) {
    WITH_DRAWER(
        "Tela Inicial + Gaveta de Apps",
        "Tela inicial limpa com favoritos/pastas e todos os apps na gaveta"
    ),
    HOME_ONLY_ALL_APPS(
        "Mostrar Tudo na Tela Inicial",
        "Todos os apps e pastas direto na tela inicial, sem gaveta separada"
    )
}

@Serializable
enum class AllAppsScrollStyle(val titlePt: String) {
    HORIZONTAL_PAGED("Páginas Horizontais (Estilo Samsung One UI)"),
    VERTICAL_SCROLL("Grade com Rolagem Vertical Contínua")
}

@Serializable
enum class SortMode(val titlePt: String) {
    ALPHABETICAL_ASC("Ordem Alfabética (A → Z)"),
    ALPHABETICAL_DESC("Ordem Alfabética Inversa (Z → A)"),
    CUSTOM("Ordem Personalizada"),
    MOST_USED("Mais Usados"),
    RECENTLY_INSTALLED("Instalados Recentemente")
}

@Serializable
enum class LabelLineMode(val titlePt: String, val maxLines: Int) {
    SINGLE_LINE("Linha Única Centralizada", 1),
    TWO_LINES_CENTERED("Duas Linhas Centralizadas", 2)
}

@Serializable
enum class IconShapeStyle(val titlePt: String) {
    SAMSUNG_SQUIRCLE("Squircle Samsung One UI"),
    ROUNDED_SQUARE("Quadrado Arredondado"),
    CIRCLE("Circular"),
    TEARDROP("Gota (Teardrop)"),
    ORIGINAL("Formato Original do App")
}

@Serializable
enum class AnimatedIconEffect(val titlePt: String) {
    NONE("Padrão (Dinâmico para Relógio/Calendário)"),
    PULSE_AURA("Pulso Luminoso"),
    VORTEX_ORBIT("Órbita Vorticis"),
    BREATHING_FLOAT("Flutuação Suave"),
    ROTATING_SPIN("Rotação Contínua"),
    EQUALIZER_BARS("Equalizador de Áudio"),
    CUSTOM_LOTTIE_OR_GIF("Arquivo Animado (Lottie JSON / GIF / WebP)")
}

@Serializable
enum class FolderPreviewStyle(val titlePt: String) {
    GRID_2X2("Grade 2×2"),
    GRID_3X3("Grade 3×3"),
    STACK("Pilha em Camadas"),
    FAN("Leque (Fan)")
}

@Serializable
enum class DockStyle(val titlePt: String) {
    GLASS_PILL("Cápsula Translúcida (Glass)"),
    AMOLED_DARK("Escuro AMOLED"),
    TRANSPARENT("Totalmente Transparente")
}

@Serializable
enum class GestureAction(val titlePt: String) {
    OPEN_APP_DRAWER("Abrir Gaveta de Aplicativos"),
    QUICK_SEARCH("Busca Rápida Universal"),
    EXPAND_NOTIFICATIONS("Expandir Painel de Notificações"),
    EXPAND_QUICK_SETTINGS("Abrir Configurações Rápidas"),
    LOCK_SCREEN("Apagar Tela (Descanso AMOLED)"),
    OPEN_LAUNCHER_SETTINGS("Configurações do Vorticis"),
    OPEN_WALLPAPER_PICKER("Galeria de Wallpapers Animados"),
    NONE("Nenhuma Ação")
}

/**
 * Perfil de fluidez e cadência de quadros (VSYNC).
 */
@Serializable
enum class RefreshRateProfile(val titlePt: String, val subtitlePt: String) {
    OPTIMIZED_60HZ(
        "60Hz Ultra-Fluido (VSYNC Preciso)",
        "Curvas rápidas de 170ms sincronizadas ao VSYNC de 16.6ms sem micro-engasgos"
    ),
    ADAPTIVE_120HZ(
        "120Hz Alta Taxa (Telas LTPO / ProMotion)",
        "Solicita a taxa máxima do painel em aparelhos com 90Hz/120Hz ativados"
    )
}

/**
 * Temas de Papéis de Parede Animados integrados ao Vorticis Launcher.
 */
@Serializable
enum class LiveWallpaperPreset(
    val titlePt: String,
    val subtitlePt: String,
    val primaryHex: Long,
    val secondaryHex: Long
) {
    SYSTEM_WALLPAPER(
        "Papel de Parede do Sistema",
        "Exibe a imagem ou Live Wallpaper configurado no Android / One UI",
        0xFF1E293B,
        0xFF334155
    ),
    AURORA_VORTICIS(
        "Aurora Vorticis (Azul & Laranja)",
        "Orbes luminosos e ondas harmônicas na paleta oficial Vorticis",
        0xFF1D4ED8,
        0xFFF97316
    ),
    SPIRAL_VORTEX(
        "Espiral Vorticis",
        "Anéis geométricos giratórios inspirados no símbolo Vorticis",
        0xFF1E40AF,
        0xFFFB923C
    ),
    STARFIELD_AMOLED(
        "Cosmos AMOLED",
        "Campo estelar em 3 camadas de paralaxe sobre preto puro #000000",
        0xFF0F172A,
        0xFF38BDF8
    ),
    CYBER_GRID(
        "Horizonte Neon",
        "Grade futurista fluida em perspectiva azul royal e laranja solar",
        0xFF1D4ED8,
        0xFFEA580C
    ),
    OCEAN_FLOW(
        "Oceano Safira",
        "Camadas líquidas profundas em azul marinho, cobalto e turquesa",
        0xFF0369A1,
        0xFF1D4ED8
    ),
    SOLAR_EMBERS(
        "Brasas Solares",
        "Partículas ascendentes quentes em laranja, âmbar e dourado sobre AMOLED",
        0xFFC2410C,
        0xFFFBBF24
    )
}

@Serializable
enum class WallpaperSpeed(val titlePt: String, val multiplier: Float) {
    GENTLE("Suave", 0.65f),
    NORMAL("Equilibrada (Recomendado 60Hz)", 1.0f),
    DYNAMIC("Dinâmica", 1.45f)
}

/**
 * Widgets internos nativos disponibilizados diretamente dentro do Vorticis Launcher.
 */
@Serializable
enum class BuiltInWidgetType(val titlePt: String, val subtitlePt: String) {
    CLOCK_BATTERY(
        "Relógio, Data & Bateria Vorticis",
        "Hora em destaque, data completa e nível/carregamento da bateria em tempo real"
    ),
    SYSTEM_QUICK_PANEL(
        "Painel Rápido & Monitor do Sistema",
        "Memória RAM, armazenamento livre e botões rápidos (Lanterna, Wi-Fi, Wallpapers, Ajustes)"
    ),
    MONTHLY_CALENDAR(
        "Calendário Mensal Compacto",
        "Grade mensal limpa com destaque para o dia de hoje em azul e laranja"
    ),
    FAVORITES_BAR(
        "Acesso Rápido aos Mais Usados",
        "Atalhos inteligentes para os aplicativos que você mais abre no dia a dia"
    ),
    QUICK_NOTE(
        "Nota Rápida / Lembrete",
        "Cartão editável com um toque para guardar lembretes direto na Tela Inicial"
    )
}

@Immutable
@Serializable
data class LauncherPreferences(
    val hasCompletedOnboarding: Boolean = false,
    val homeDisplayMode: HomeDisplayMode = HomeDisplayMode.HOME_ONLY_ALL_APPS,
    val allAppsScrollStyle: AllAppsScrollStyle = AllAppsScrollStyle.HORIZONTAL_PAGED,
    val sortMode: SortMode = SortMode.ALPHABETICAL_ASC,
    val drawerSortMode: SortMode = SortMode.ALPHABETICAL_ASC,
    val labelLineMode: LabelLineMode = LabelLineMode.TWO_LINES_CENTERED,
    val showHomeLabels: Boolean = true,
    val showDrawerLabels: Boolean = true,
    val showDockLabels: Boolean = false,
    val homeColumns: Int = 4,
    val homeRows: Int = 5,
    val drawerColumns: Int = 4,
    val iconScale: Float = 1.0f,
    val labelFontSizeSp: Float = 12f,
    val iconShapeStyle: IconShapeStyle = IconShapeStyle.SAMSUNG_SQUIRCLE,
    val activeIconPackPackage: String = "",
    val enableDynamicClockCalendar: Boolean = true,
    val enableAnimatedIcons: Boolean = true,
    val enableIconTouchPhysics: Boolean = true,
    val folderPreviewStyle: FolderPreviewStyle = FolderPreviewStyle.GRID_2X2,
    val showDock: Boolean = true,
    val dockSlotCount: Int = 5,
    val dockStyle: DockStyle = DockStyle.GLASS_PILL,
    val showHomeClockHeader: Boolean = false,
    val showHomeSearchBar: Boolean = true,
    val desktopLocked: Boolean = false,
    val refreshRateProfile: RefreshRateProfile = RefreshRateProfile.OPTIMIZED_60HZ,
    val highRefreshRate120Hz: Boolean = false,
    val activeWallpaperPreset: LiveWallpaperPreset = LiveWallpaperPreset.AURORA_VORTICIS,
    val wallpaperSpeed: WallpaperSpeed = WallpaperSpeed.NORMAL,
    val wallpaperParallax: Boolean = true,
    val wallpaperDimAlpha: Float = 0.10f,
    val enabledBuiltInWidgets: List<BuiltInWidgetType> = listOf(BuiltInWidgetType.CLOCK_BATTERY),
    val quickNoteText: String = "Toque para editar seu lembrete rápido...",
    val swipeUpAction: GestureAction = GestureAction.OPEN_APP_DRAWER,
    val swipeDownAction: GestureAction = GestureAction.EXPAND_NOTIFICATIONS,
    val doubleTapAction: GestureAction = GestureAction.QUICK_SEARCH
)

@Immutable
data class AppItem(
    val componentKey: String,
    val packageName: String,
    val activityName: String,
    val originalLabel: String,
    val customLabel: String? = null,
    val isHidden: Boolean = false,
    val isPinnedToHome: Boolean = false,
    val dockPosition: Int? = null,
    val folderId: Long? = null,
    val customOrder: Int = Int.MAX_VALUE,
    val launchCount: Int = 0,
    val firstInstallTime: Long = 0L,
    val isSystemApp: Boolean = false,
    val animatedEffect: AnimatedIconEffect = AnimatedIconEffect.NONE,
    val customAnimatedUri: String? = null,
    val iconBitmap: Bitmap? = null
) {
    val displayLabel: String
        get() = customLabel?.takeIf { it.isNotBlank() } ?: originalLabel

    val isClockApp: Boolean
        get() = CLOCK_PACKAGES.contains(packageName) ||
            packageName.endsWith(".clockpackage") ||
            packageName.endsWith(".deskclock")

    val isCalendarApp: Boolean
        get() = CALENDAR_PACKAGES.contains(packageName) ||
            packageName.endsWith(".calendar")

    companion object {
        val CLOCK_PACKAGES = setOf(
            "com.sec.android.app.clockpackage",
            "com.google.android.deskclock",
            "com.android.deskclock"
        )

        val CALENDAR_PACKAGES = setOf(
            "com.samsung.android.calendar",
            "com.google.android.calendar",
            "com.android.calendar"
        )
    }
}

@Immutable
data class FolderItem(
    val id: Long,
    val name: String,
    val colorArgb: Long = 0xFF1E293B,
    val customOrder: Int = 0,
    val apps: List<AppItem> = emptyList()
)

@Immutable
sealed interface HomeGridEntry {
    val entryKey: String
    val displayTitle: String
    val sortOrder: Int

    @Immutable
    data class AppEntry(val app: AppItem) : HomeGridEntry {
        override val entryKey: String get() = "app:${app.componentKey}"
        override val displayTitle: String get() = app.displayLabel
        override val sortOrder: Int get() = app.customOrder
    }

    @Immutable
    data class FolderEntry(val folder: FolderItem) : HomeGridEntry {
        override val entryKey: String get() = "folder:${folder.id}"
        override val displayTitle: String get() = folder.name
        override val sortOrder: Int get() = folder.customOrder
    }
}

@Immutable
data class WidgetEntry(
    val appWidgetId: Int,
    val providerPackage: String,
    val providerClass: String,
    val label: String,
    val heightDp: Int = 140,
    val sortOrder: Int = 0
)

@Immutable
data class IconPackInfo(
    val packageName: String,
    val label: String,
    val iconBitmap: Bitmap? = null
)

object LauncherSorter {
    private val ptBrCollator: Collator by lazy {
        Collator.getInstance(Locale("pt", "BR")).apply {
            strength = Collator.PRIMARY
        }
    }

    fun sortApps(apps: List<AppItem>, mode: SortMode): List<AppItem> {
        return when (mode) {
            SortMode.ALPHABETICAL_ASC -> apps.sortedWith { a, b ->
                val cmp = ptBrCollator.compare(a.displayLabel, b.displayLabel)
                if (cmp != 0) cmp else a.componentKey.compareTo(b.componentKey)
            }
            SortMode.ALPHABETICAL_DESC -> apps.sortedWith { a, b ->
                val cmp = ptBrCollator.compare(b.displayLabel, a.displayLabel)
                if (cmp != 0) cmp else a.componentKey.compareTo(b.componentKey)
            }
            SortMode.CUSTOM -> apps.sortedWith(
                compareBy<AppItem> { it.customOrder }
                    .thenComparator { a, b -> ptBrCollator.compare(a.displayLabel, b.displayLabel) }
            )
            SortMode.MOST_USED -> apps.sortedWith(
                compareByDescending<AppItem> { it.launchCount }
                    .thenComparator { a, b -> ptBrCollator.compare(a.displayLabel, b.displayLabel) }
            )
            SortMode.RECENTLY_INSTALLED -> apps.sortedWith(
                compareByDescending<AppItem> { it.firstInstallTime }
                    .thenComparator { a, b -> ptBrCollator.compare(a.displayLabel, b.displayLabel) }
            )
        }
    }

    fun sortHomeEntries(entries: List<HomeGridEntry>, mode: SortMode): List<HomeGridEntry> {
        return when (mode) {
            SortMode.ALPHABETICAL_ASC -> entries.sortedWith { a, b ->
                val cmp = ptBrCollator.compare(a.displayTitle, b.displayTitle)
                if (cmp != 0) cmp else a.entryKey.compareTo(b.entryKey)
            }
            SortMode.ALPHABETICAL_DESC -> entries.sortedWith { a, b ->
                val cmp = ptBrCollator.compare(b.displayTitle, a.displayTitle)
                if (cmp != 0) cmp else a.entryKey.compareTo(b.entryKey)
            }
            SortMode.CUSTOM -> entries.sortedWith(
                compareBy<HomeGridEntry> { it.sortOrder }
                    .thenComparator { a, b -> ptBrCollator.compare(a.displayTitle, b.displayTitle) }
            )
            SortMode.MOST_USED -> entries.sortedWith(
                compareByDescending<HomeGridEntry> {
                    when (it) {
                        is HomeGridEntry.AppEntry -> it.app.launchCount
                        is HomeGridEntry.FolderEntry -> it.folder.apps.sumOf { app -> app.launchCount }
                    }
                }.thenComparator { a, b -> ptBrCollator.compare(a.displayTitle, b.displayTitle) }
            )
            SortMode.RECENTLY_INSTALLED -> entries.sortedWith(
                compareByDescending<HomeGridEntry> {
                    when (it) {
                        is HomeGridEntry.AppEntry -> it.app.firstInstallTime
                        is HomeGridEntry.FolderEntry -> it.folder.apps.maxOfOrNull { app -> app.firstInstallTime } ?: 0L
                    }
                }.thenComparator { a, b -> ptBrCollator.compare(a.displayTitle, b.displayTitle) }
            )
        }
    }

    fun normalizeForSearch(text: String): String {
        val normalized = java.text.Normalizer.normalize(text, java.text.Normalizer.Form.NFD)
        return normalized.replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "").lowercase(Locale.ROOT)
    }
}
