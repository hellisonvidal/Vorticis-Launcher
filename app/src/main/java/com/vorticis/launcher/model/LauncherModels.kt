package com.vorticis.launcher.model

import android.graphics.Bitmap
import kotlinx.serialization.Serializable
import java.text.Collator
import java.util.Locale

/**
 * Modo principal da tela inicial:
 * - WITH_DRAWER: Tela inicial tradicional + Gaveta de Aplicativos ao deslizar para cima
 * - HOME_ONLY_ALL_APPS: Mostra todos os aplicativos e pastas diretamente na Tela Inicial (estilo Samsung One UI "Apenas tela inicial")
 */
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

/**
 * Estilo de navegação quando "Mostrar Tudo na Tela Inicial" está ativo.
 */
@Serializable
enum class AllAppsScrollStyle(val titlePt: String) {
    HORIZONTAL_PAGED("Páginas Horizontais (Estilo Samsung One UI)"),
    VERTICAL_SCROLL("Grade com Rolagem Vertical Contínua")
}

/**
 * Ordem automática ou personalizada dos aplicativos e pastas.
 */
@Serializable
enum class SortMode(val titlePt: String) {
    ALPHABETICAL_ASC("Ordem Alfabética (A → Z)"),
    ALPHABETICAL_DESC("Ordem Alfabética Inversa (Z → A)"),
    CUSTOM("Ordem Personalizada"),
    MOST_USED("Mais Usados"),
    RECENTLY_INSTALLED("Instalados Recentemente")
}

/**
 * Exibição dos nomes dos aplicativos e pastas.
 */
@Serializable
enum class LabelLineMode(val titlePt: String, val maxLines: Int) {
    SINGLE_LINE("Linha Única Centralizada", 1),
    TWO_LINES_CENTERED("Duas Linhas Centralizadas", 2)
}

/**
 * Formato dos ícones inspirado na Samsung One UI e no Nova Launcher.
 */
@Serializable
enum class IconShapeStyle(val titlePt: String) {
    SAMSUNG_SQUIRCLE("Squircle Samsung One UI"),
    ROUNDED_SQUARE("Quadrado Arredondado"),
    CIRCLE("Circular"),
    TEARDROP("Gota (Teardrop)"),
    ORIGINAL("Formato Original do App")
}

/**
 * Efeitos de ícones animados aplicáveis individualmente por app ou globalmente.
 */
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

/**
 * Estilo visual da prévia de pastas inspirado no Nova Launcher.
 */
@Serializable
enum class FolderPreviewStyle(val titlePt: String) {
    GRID_2X2("Grade 2×2"),
    GRID_3X3("Grade 3×3"),
    STACK("Pilha em Camadas"),
    FAN("Leque (Fan)")
}

/**
 * Estilo visual do Dock inferior.
 */
@Serializable
enum class DockStyle(val titlePt: String) {
    GLASS_PILL("Cápsula Translúcida (Glass)"),
    AMOLED_DARK("Escuro AMOLED"),
    TRANSPARENT("Totalmente Transparente")
}

/**
 * Ações configuráveis para gestos estilo Nova Launcher.
 */
@Serializable
enum class GestureAction(val titlePt: String) {
    OPEN_APP_DRAWER("Abrir Gaveta de Aplicativos"),
    QUICK_SEARCH("Busca Rápida Universal"),
    EXPAND_NOTIFICATIONS("Expandir Painel de Notificações"),
    EXPAND_QUICK_SETTINGS("Abrir Configurações Rápidas"),
    LOCK_SCREEN("Bloquear Tela (Requer Acessibilidade)"),
    OPEN_LAUNCHER_SETTINGS("Configurações do Vorticis"),
    OPEN_WALLPAPER_PICKER("Papéis de Parede & Animados"),
    NONE("Nenhuma Ação")
}

/**
 * Configurações gerais persistidas do Vorticis Launcher.
 */
@Serializable
data class LauncherPreferences(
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
    val iconScale: Float = 1.0f, // 0.75f .. 1.35f
    val labelFontSizeSp: Float = 12f, // 10f .. 16f
    val iconShapeStyle: IconShapeStyle = IconShapeStyle.SAMSUNG_SQUIRCLE,
    val activeIconPackPackage: String = "", // "" = ícones do sistema
    val enableDynamicClockCalendar: Boolean = true,
    val enableAnimatedIcons: Boolean = true,
    val enableIconTouchPhysics: Boolean = true,
    val folderPreviewStyle: FolderPreviewStyle = FolderPreviewStyle.GRID_2X2,
    val showDock: Boolean = true,
    val dockSlotCount: Int = 5,
    val dockStyle: DockStyle = DockStyle.GLASS_PILL,
    val showHomeClockHeader: Boolean = true,
    val showHomeSearchBar: Boolean = true,
    val desktopLocked: Boolean = false,
    val highRefreshRate120Hz: Boolean = true,
    val wallpaperParallax: Boolean = true,
    val wallpaperDimAlpha: Float = 0.12f, // 0.0f .. 0.70f
    val swipeUpAction: GestureAction = GestureAction.OPEN_APP_DRAWER,
    val swipeDownAction: GestureAction = GestureAction.EXPAND_NOTIFICATIONS,
    val doubleTapAction: GestureAction = GestureAction.QUICK_SEARCH
)

/**
 * Representa um aplicativo instalado enriquecido com as customizações do usuário no Vorticis.
 */
data class AppItem(
    val componentKey: String, // "packageName/activityName"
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
            "com.sec.android.app.clockpackage", // Relógio Samsung One UI
            "com.google.android.deskclock",     // Relógio Google
            "com.android.deskclock"
        )

        val CALENDAR_PACKAGES = setOf(
            "com.samsung.android.calendar",     // Calendário Samsung One UI
            "com.google.android.calendar",      // Google Agenda
            "com.android.calendar"
        )
    }
}

/**
 * Pasta de aplicativos na tela inicial.
 */
data class FolderItem(
    val id: Long,
    val name: String,
    val colorArgb: Long = 0xFF1E293B,
    val customOrder: Int = 0,
    val apps: List<AppItem> = emptyList()
)

/**
 * Item exibido na grade da tela inicial (Aplicativo ou Pasta), permitindo ordenação unificada.
 */
sealed interface HomeGridEntry {
    val entryKey: String
    val displayTitle: String
    val sortOrder: Int

    data class AppEntry(val app: AppItem) : HomeGridEntry {
        override val entryKey: String get() = "app:${app.componentKey}"
        override val displayTitle: String get() = app.displayLabel
        override val sortOrder: Int get() = app.customOrder
    }

    data class FolderEntry(val folder: FolderItem) : HomeGridEntry {
        override val entryKey: String get() = "folder:${folder.id}"
        override val displayTitle: String get() = folder.name
        override val sortOrder: Int get() = folder.customOrder
    }
}

/**
 * Widget Android fixado na Tela Inicial.
 */
data class WidgetEntry(
    val appWidgetId: Int,
    val providerPackage: String,
    val providerClass: String,
    val label: String,
    val heightDp: Int = 140,
    val sortOrder: Int = 0
)

/**
 * Informacoes de um Pacote de Ícones (Icon Pack) instalado no sistema.
 */
data class IconPackInfo(
    val packageName: String,
    val label: String,
    val iconBitmap: Bitmap? = null
)

/**
 * Utilitário de ordenação com suporte a acentuação do Português Brasileiro.
 */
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
                // Pastas ou apps em ordem alfabética natural em PT-BR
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
