package com.vorticis.launcher.ui.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AddToHomeScreen
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vorticis.launcher.model.AllAppsScrollStyle
import com.vorticis.launcher.model.BuiltInWidgetType
import com.vorticis.launcher.model.HomeDisplayMode
import com.vorticis.launcher.model.IconShapeStyle
import com.vorticis.launcher.model.LabelLineMode
import com.vorticis.launcher.model.LauncherPreferences
import com.vorticis.launcher.model.LiveWallpaperPreset
import com.vorticis.launcher.model.RefreshRateProfile
import com.vorticis.launcher.model.SortMode
import com.vorticis.launcher.ui.components.VorticisAnimatedWallpaperLayer
import kotlin.math.roundToInt

/**
 * Assistente de Configuração Inicial exibido logo após a instalação do Vorticis Launcher,
 * permitindo personalizar modo de tela, grade, fluidez 60Hz, wallpaper animado, widgets
 * e atalho nos Acessos Rápidos da Samsung antes de começar a usar.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingWizardScreen(
    preferences: LauncherPreferences,
    isDefaultLauncher: Boolean,
    onUpdatePreferences: ((LauncherPreferences) -> LauncherPreferences) -> Unit,
    onRequestAddQuickTile: () -> Unit,
    onRequestSetDefaultLauncher: () -> Unit,
    onFinishOnboarding: () -> Unit
) {
    var currentStep by remember { mutableIntStateOf(0) }
    val totalSteps = 4

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF050914))
    ) {
        // Fundo animado ao vivo refletindo imediatamente o tema que o usuário escolher no Passo 3
        VorticisAnimatedWallpaperLayer(
            preset = preferences.activeWallpaperPreset,
            speed = preferences.wallpaperSpeed,
            parallaxOffset = 0.5f,
            ripples = emptyList()
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF050914).copy(alpha = 0.72f))
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            // Cabeçalho e indicador de progresso das 4 etapas
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Configuração Inicial • Vorticis",
                        color = Color(0xFFF97316),
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = when (currentStep) {
                            0 -> "1. Modo de Tela & Ordem"
                            1 -> "2. Grade, Ícones & Nomes"
                            2 -> "3. Fluidez 60Hz & Wallpapers"
                            else -> "4. Widgets & Painel Samsung"
                        },
                        style = MaterialTheme.typography.headlineSmall.copy(
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold
                        )
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (i in 0 until totalSteps) {
                        Box(
                            modifier = Modifier
                                .size(width = if (i == currentStep) 22.dp else 8.dp, height = 8.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        i == currentStep -> Color(0xFFF97316)
                                        i < currentStep -> Color(0xFF3B82F6)
                                        else -> Color.White.copy(alpha = 0.25f)
                                    }
                                )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Conteúdo da Etapa Atual (transição rápida de 180ms otimizada para 60Hz)
            AnimatedContent(
                targetState = currentStep,
                transitionSpec = {
                    fadeIn(tween(180, easing = FastOutSlowInEasing)) togetherWith
                        fadeOut(tween(140, easing = FastOutSlowInEasing))
                },
                label = "onboardingStep",
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) { step ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when (step) {
                        0 -> StepHomeModeAndOrder(preferences, onUpdatePreferences)
                        1 -> StepGridAndLabels(preferences, onUpdatePreferences)
                        2 -> StepFluidityAndWallpapers(preferences, onUpdatePreferences)
                        else -> StepWidgetsAndSamsungIntegration(
                            preferences = preferences,
                            isDefaultLauncher = isDefaultLauncher,
                            onUpdatePreferences = onUpdatePreferences,
                            onRequestAddQuickTile = onRequestAddQuickTile,
                            onRequestSetDefaultLauncher = onRequestSetDefaultLauncher
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Barra de navegação inferior do Assistente
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (currentStep > 0) {
                    OutlinedButton(onClick = { currentStep-- }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Voltar")
                    }
                } else {
                    OutlinedButton(onClick = onFinishOnboarding) {
                        Text("Pular e Usar Padrão")
                    }
                }

                if (currentStep < totalSteps - 1) {
                    Button(
                        onClick = { currentStep++ },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1D4ED8))
                    ) {
                        Text("Próximo", color = Color.White, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                } else {
                    Button(
                        onClick = onFinishOnboarding,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF97316))
                    ) {
                        Icon(Icons.Rounded.RocketLaunch, contentDescription = null, tint = Color(0xFF1A0800), modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Começar a Usar", color = Color(0xFF1A0800), fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StepHomeModeAndOrder(
    preferences: LauncherPreferences,
    onUpdatePreferences: ((LauncherPreferences) -> LauncherPreferences) -> Unit
) {
    WizardCard(title = "Como deseja ver seus aplicativos?") {
        HomeDisplayMode.entries.forEach { mode ->
            val selected = preferences.homeDisplayMode == mode
            WizardSelectableRow(
                title = mode.titlePt,
                subtitle = mode.subtitlePt,
                selected = selected,
                onClick = { onUpdatePreferences { it.copy(homeDisplayMode = mode) } }
            )
            Spacer(modifier = Modifier.height(6.dp))
        }

        if (preferences.homeDisplayMode == HomeDisplayMode.HOME_ONLY_ALL_APPS) {
            Spacer(modifier = Modifier.height(6.dp))
            Text("Estilo de Navegação na Tela Inicial:", color = Color(0xFFCBD5E1), fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                AllAppsScrollStyle.entries.forEach { style ->
                    FilterChip(
                        selected = preferences.allAppsScrollStyle == style,
                        onClick = { onUpdatePreferences { it.copy(allAppsScrollStyle = style) } },
                        label = { Text(style.titlePt, fontSize = 12.sp) }
                    )
                }
            }
        }
    }

    WizardCard(title = "Organização Automática ou Personalizada") {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            SortMode.entries.forEach { sort ->
                FilterChip(
                    selected = preferences.sortMode == sort,
                    onClick = {
                        onUpdatePreferences {
                            it.copy(sortMode = sort, drawerSortMode = sort)
                        }
                    },
                    label = { Text(sort.titlePt, fontSize = 12.sp) }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StepGridAndLabels(
    preferences: LauncherPreferences,
    onUpdatePreferences: ((LauncherPreferences) -> LauncherPreferences) -> Unit
) {
    WizardCard(title = "Exibição dos Nomes dos Aplicativos") {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LabelLineMode.entries.forEach { mode ->
                FilterChip(
                    selected = preferences.labelLineMode == mode,
                    onClick = { onUpdatePreferences { it.copy(labelLineMode = mode) } },
                    label = { Text(mode.titlePt, fontSize = 12.sp) }
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Você poderá renomear qualquer aplicativo segurando o dedo sobre ele.",
            color = Color(0xFF94A3B8),
            fontSize = 11.5.sp
        )
    }

    WizardCard(title = "Grade & Formato dos Ícones") {
        Text(
            text = "Colunas na Tela Inicial: ${preferences.homeColumns}",
            color = Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium
        )
        Slider(
            value = preferences.homeColumns.toFloat(),
            onValueChange = { v -> onUpdatePreferences { it.copy(homeColumns = v.roundToInt()) } },
            valueRange = 3f..7f,
            steps = 3
        )

        Text(
            text = "Linhas por Página: ${preferences.homeRows}",
            color = Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium
        )
        Slider(
            value = preferences.homeRows.toFloat(),
            onValueChange = { v -> onUpdatePreferences { it.copy(homeRows = v.roundToInt()) } },
            valueRange = 4f..8f,
            steps = 3
        )

        Text(
            text = "Tamanho dos Ícones: ${(preferences.iconScale * 100).roundToInt()}%",
            color = Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium
        )
        Slider(
            value = preferences.iconScale,
            onValueChange = { v -> onUpdatePreferences { it.copy(iconScale = v) } },
            valueRange = 0.80f..1.30f,
            steps = 9
        )

        Spacer(modifier = Modifier.height(4.dp))
        Text("Formato dos Ícones:", color = Color(0xFFCBD5E1), fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
        Spacer(modifier = Modifier.height(6.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            IconShapeStyle.entries.forEach { shape ->
                FilterChip(
                    selected = preferences.iconShapeStyle == shape,
                    onClick = { onUpdatePreferences { it.copy(iconShapeStyle = shape) } },
                    label = { Text(shape.titlePt, fontSize = 12.sp) }
                )
            }
        }
    }
}

@Composable
private fun StepFluidityAndWallpapers(
    preferences: LauncherPreferences,
    onUpdatePreferences: ((LauncherPreferences) -> LauncherPreferences) -> Unit
) {
    WizardCard(title = "Otimização de Fluidez da Tela") {
        RefreshRateProfile.entries.forEach { profile ->
            WizardSelectableRow(
                title = profile.titlePt,
                subtitle = profile.subtitlePt,
                selected = preferences.refreshRateProfile == profile,
                onClick = {
                    onUpdatePreferences {
                        it.copy(
                            refreshRateProfile = profile,
                            highRefreshRate120Hz = profile == RefreshRateProfile.ADAPTIVE_120HZ
                        )
                    }
                }
            )
            Spacer(modifier = Modifier.height(6.dp))
        }
    }

    WizardCard(title = "Escolha seu Papel de Parede Animado (Veja ao Fundo!)") {
        LiveWallpaperPreset.entries.forEach { preset ->
            WizardSelectableRow(
                title = preset.titlePt,
                subtitle = preset.subtitlePt,
                selected = preferences.activeWallpaperPreset == preset,
                onClick = {
                    onUpdatePreferences { it.copy(activeWallpaperPreset = preset) }
                }
            )
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@Composable
private fun StepWidgetsAndSamsungIntegration(
    preferences: LauncherPreferences,
    isDefaultLauncher: Boolean,
    onUpdatePreferences: ((LauncherPreferences) -> LauncherPreferences) -> Unit,
    onRequestAddQuickTile: () -> Unit,
    onRequestSetDefaultLauncher: () -> Unit
) {
    WizardCard(title = "Widgets Vorticis na Tela Inicial") {
        BuiltInWidgetType.entries.forEach { widget ->
            val enabled = preferences.enabledBuiltInWidgets.contains(widget)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF1E293B).copy(alpha = 0.65f))
                    .clickable {
                        onUpdatePreferences { prefs ->
                            val next = prefs.enabledBuiltInWidgets.toMutableList()
                            if (enabled) next.remove(widget) else next.add(widget)
                            prefs.copy(enabledBuiltInWidgets = next)
                        }
                    }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(widget.titlePt, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                    Text(widget.subtitlePt, color = Color(0xFF94A3B8), fontSize = 11.sp)
                }
                Checkbox(
                    checked = enabled,
                    onCheckedChange = { isChecked ->
                        onUpdatePreferences { prefs ->
                            val next = prefs.enabledBuiltInWidgets.toMutableList()
                            if (isChecked) {
                                if (!next.contains(widget)) next.add(widget)
                            } else {
                                next.remove(widget)
                            }
                            prefs.copy(enabledBuiltInWidgets = next)
                        }
                    }
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }

    WizardCard(title = "Acessos Rápidos Samsung & Launcher Padrão") {
        FilledTonalButton(
            onClick = onRequestAddQuickTile,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Rounded.DashboardCustomize, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Adicionar Botão nos Acessos Rápidos Samsung")
        }
        Spacer(modifier = Modifier.height(8.dp))
        if (!isDefaultLauncher) {
            FilledTonalButton(
                onClick = onRequestSetDefaultLauncher,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.Home, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Definir Vorticis como Tela Inicial Padrão")
            }
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(vertical = 4.dp)
            ) {
                Icon(Icons.Rounded.Check, contentDescription = null, tint = Color(0xFF34D399))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Vorticis já está definido como Tela Inicial padrão!", color = Color(0xFF34D399), fontSize = 13.sp)
            }
        }
    }
}

@Composable
private fun WizardCard(
    title: String,
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Color(0xFF0F172A).copy(alpha = 0.86f))
            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(22.dp))
            .padding(16.dp)
    ) {
        Text(
            text = title,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp
        )
        Spacer(modifier = Modifier.height(10.dp))
        content()
    }
}

@Composable
private fun WizardSelectableRow(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (selected) Color(0xFF1D4ED8).copy(alpha = 0.45f)
                else Color(0xFF1E293B).copy(alpha = 0.6f)
            )
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) Color(0xFFF97316) else Color.White.copy(alpha = 0.08f),
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
            Text(text = subtitle, color = Color(0xFFCBD5E1), fontSize = 11.5.sp)
        }
        if (selected) {
            Spacer(modifier = Modifier.width(8.dp))
            Icon(Icons.Rounded.AddToHomeScreen, contentDescription = null, tint = Color(0xFFF97316), modifier = Modifier.size(20.dp))
        }
    }
}
