package com.vorticis.launcher.ui.components

import android.net.Uri
import android.os.Build
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.decode.GifDecoder
import coil.decode.ImageDecoderDecoder
import coil.request.ImageRequest
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.rememberLottieComposition
import com.vorticis.launcher.model.AnimatedIconEffect
import com.vorticis.launcher.model.AppItem
import com.vorticis.launcher.model.IconShapeStyle
import com.vorticis.launcher.model.LabelLineMode
import kotlinx.coroutines.delay
import java.util.Calendar
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Componente de ícone de aplicativo de alta performance com:
 * - Ícones dinâmicos em tempo real para Relógio e Calendário (Samsung & Google)
 * - Efeitos de ícones animados (Pulso, Órbita Vórtice, Flutuação, Rotação, Equalizador, Lottie JSON ou GIF/WebP)
 * - Física de mola ao tocar (120Hz)
 * - Rótulo em Linha Única ou Duas Linhas Centralizadas
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AnimatedAppIconTile(
    app: AppItem,
    iconSizeDp: Dp,
    iconShapeStyle: IconShapeStyle,
    showLabel: Boolean,
    labelLineMode: LabelLineMode,
    labelFontSizeSp: Float,
    enableDynamicClockCalendar: Boolean,
    enableAnimatedIcons: Boolean,
    enableTouchPhysics: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val pressScale by animateFloatAsState(
        targetValue = if (enableTouchPhysics && isPressed) 0.86f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "iconPressScale"
    )

    val activeEffect = if (enableAnimatedIcons) app.animatedEffect else AnimatedIconEffect.NONE

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(horizontal = 4.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top
    ) {
        Box(
            modifier = Modifier
                .size(iconSizeDp + 10.dp)
                .graphicsLayer {
                    scaleX = pressScale
                    scaleY = pressScale
                },
            contentAlignment = Alignment.Center
        ) {
            AppIconGraphic(
                app = app,
                iconSizeDp = iconSizeDp,
                iconShapeStyle = iconShapeStyle,
                enableDynamicClockCalendar = enableDynamicClockCalendar,
                activeEffect = activeEffect
            )
        }

        if (showLabel) {
            Spacer(modifier = Modifier.height(4.dp))
            // Reserva altura consistente para 1 linha ou 2 linhas centralizadas mantendo alinhamento da grade
            val minLabelBoxHeight = if (labelLineMode == LabelLineMode.TWO_LINES_CENTERED) {
                (labelFontSizeSp * 2.55f).dp
            } else {
                (labelFontSizeSp * 1.45f).dp
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(minLabelBoxHeight),
                contentAlignment = Alignment.TopCenter
            ) {
                Text(
                    text = app.displayLabel,
                    maxLines = labelLineMode.maxLines,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    style = TextStyle(
                        color = Color.White,
                        fontSize = labelFontSizeSp.sp,
                        lineHeight = (labelFontSizeSp * 1.2f).sp,
                        fontWeight = FontWeight.Medium,
                        shadow = Shadow(
                            color = Color.Black.copy(alpha = 0.82f),
                            offset = Offset(0f, 1.5f),
                            blurRadius = 4f
                        )
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
fun AppIconGraphic(
    app: AppItem,
    iconSizeDp: Dp,
    iconShapeStyle: IconShapeStyle,
    enableDynamicClockCalendar: Boolean,
    activeEffect: AnimatedIconEffect
) {
    // Caso haja transição animada ativa apenas quando necessário (zero overhead para ícones estáticos)
    val needsLoop = activeEffect != AnimatedIconEffect.NONE &&
        activeEffect != AnimatedIconEffect.CUSTOM_LOTTIE_OR_GIF

    val infiniteTransition = if (needsLoop) {
        rememberInfiniteTransition(label = "iconEffectLoop")
    } else {
        null
    }

    val loopAngle = if (infiniteTransition != null) {
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3400, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "loopAngle"
        ).value
    } else 0f

    val pulseProgress = if (infiniteTransition != null) {
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "pulseProgress"
        ).value
    } else 0f

    val shape = iconShapeStyle.toComposeShape()

    // Aura ou Órbita ao redor do ícone
    if (activeEffect == AnimatedIconEffect.PULSE_AURA) {
        Canvas(modifier = Modifier.size(iconSizeDp + 10.dp)) {
            val radius = (size.minDimension / 2f) * (0.88f + pulseProgress * 0.14f)
            drawCircle(
                color = Color(0xFF38E8FF).copy(alpha = 0.45f * (1f - pulseProgress * 0.5f)),
                radius = radius,
                style = Stroke(width = 2.5.dp.toPx())
            )
        }
    } else if (activeEffect == AnimatedIconEffect.VORTEX_ORBIT) {
        Canvas(modifier = Modifier.size(iconSizeDp + 10.dp)) {
            val orbitRadius = size.minDimension / 2f - 2.dp.toPx()
            val rad1 = (loopAngle * PI / 180.0).toFloat()
            val rad2 = ((loopAngle + 180f) * PI / 180.0).toFloat()
            val center = Offset(size.width / 2f, size.height / 2f)

            drawCircle(
                color = Color(0xFF38E8FF).copy(alpha = 0.22f),
                radius = orbitRadius,
                style = Stroke(width = 1.2.dp.toPx())
            )
            drawCircle(
                color = Color(0xFF38E8FF),
                radius = 3.2.dp.toPx(),
                center = Offset(
                    center.x + cos(rad1) * orbitRadius,
                    center.y + sin(rad1) * orbitRadius
                )
            )
            drawCircle(
                color = Color(0xFFA78BFA),
                radius = 2.8.dp.toPx(),
                center = Offset(
                    center.x + cos(rad2) * orbitRadius,
                    center.y + sin(rad2) * orbitRadius
                )
            )
        }
    }

    val iconModifier = Modifier
        .size(iconSizeDp)
        .graphicsLayer {
            if (activeEffect == AnimatedIconEffect.BREATHING_FLOAT) {
                translationY = (pulseProgress - 0.5f) * -8f
                val s = 0.96f + pulseProgress * 0.07f
                scaleX = s
                scaleY = s
            } else if (activeEffect == AnimatedIconEffect.ROTATING_SPIN) {
                rotationZ = loopAngle
            }
        }
        .let { base ->
            if (iconShapeStyle != IconShapeStyle.ORIGINAL) base.clip(shape) else base
        }

    Box(modifier = iconModifier, contentAlignment = Alignment.Center) {
        when {
            activeEffect == AnimatedIconEffect.CUSTOM_LOTTIE_OR_GIF && !app.customAnimatedUri.isNullOrBlank() -> {
                CustomAnimatedFileIcon(
                    uriString = app.customAnimatedUri,
                    fallbackApp = app
                )
            }
            enableDynamicClockCalendar && app.isClockApp -> {
                DynamicLiveClockIcon(modifier = Modifier.fillMaxSize())
            }
            enableDynamicClockCalendar && app.isCalendarApp -> {
                DynamicLiveCalendarIcon(modifier = Modifier.fillMaxSize())
            }
            app.iconBitmap != null -> {
                val imageBitmap = remember(app.iconBitmap) { app.iconBitmap.asImageBitmap() }
                Image(
                    bitmap = imageBitmap,
                    contentDescription = app.displayLabel,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            else -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF1E293B), Color(0xFF0F172A))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Apps,
                        contentDescription = app.displayLabel,
                        tint = Color(0xFF38E8FF),
                        modifier = Modifier.size(iconSizeDp * 0.55f)
                    )
                }
            }
        }

        // Sobreposição animada de equalizador
        if (activeEffect == AnimatedIconEffect.EQUALIZER_BARS) {
            Canvas(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(iconSizeDp * 0.34f)
                    .background(Color.Black.copy(alpha = 0.42f))
                    .padding(horizontal = 6.dp, vertical = 3.dp)
            ) {
                val barCount = 4
                val spacing = 3.dp.toPx()
                val totalSpacing = spacing * (barCount - 1)
                val barWidth = ((size.width - totalSpacing) / barCount).coerceAtLeast(2f)
                for (i in 0 until barCount) {
                    val phase = ((loopAngle / 360f) * 2f * PI + i * 1.15f).toFloat()
                    val ratio = (0.3f + 0.7f * ((sin(phase) + 1f) / 2f)).coerceIn(0.2f, 1f)
                    val barH = size.height * ratio
                    drawRoundRect(
                        color = if (i % 2 == 0) Color(0xFF38E8FF) else Color(0xFFA78BFA),
                        topLeft = Offset(i * (barWidth + spacing), size.height - barH),
                        size = Size(barWidth, barH),
                        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                    )
                }
            }
        }
    }
}

/**
 * Ícone dinâmico de Relógio em tempo real (ponteiros de hora, minuto e segundo).
 */
@Composable
fun DynamicLiveClockIcon(modifier: Modifier = Modifier) {
    var currentMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            currentMillis = System.currentTimeMillis()
            delay(1000L)
        }
    }

    val calendar = remember(currentMillis) {
        Calendar.getInstance().apply { timeInMillis = currentMillis }
    }
    val hours = calendar.get(Calendar.HOUR)
    val minutes = calendar.get(Calendar.MINUTE)
    val seconds = calendar.get(Calendar.SECOND)

    Canvas(
        modifier = modifier.background(
            Brush.linearGradient(
                colors = listOf(Color(0xFF151C32), Color(0xFF0A0F1F))
            )
        )
    ) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = size.minDimension / 2f * 0.84f

        // Aro externo do mostrador
        drawCircle(
            color = Color.White.copy(alpha = 0.18f),
            radius = radius,
            center = center,
            style = Stroke(width = 1.6.dp.toPx())
        )

        // Marcações das 12 horas
        for (mark in 0 until 12) {
            val angleRad = ((mark * 30 - 90) * PI / 180.0).toFloat()
            val innerFactor = if (mark % 3 == 0) 0.76f else 0.85f
            val start = Offset(
                center.x + cos(angleRad) * radius * innerFactor,
                center.y + sin(angleRad) * radius * innerFactor
            )
            val end = Offset(
                center.x + cos(angleRad) * radius * 0.93f,
                center.y + sin(angleRad) * radius * 0.93f
            )
            drawLine(
                color = if (mark % 3 == 0) Color(0xFF38E8FF) else Color.White.copy(alpha = 0.45f),
                start = start,
                end = end,
                strokeWidth = if (mark % 3 == 0) 1.8.dp.toPx() else 1.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        // Ponteiro das horas
        val hourAngle = (((hours + minutes / 60f) * 30f - 90f) * PI / 180.0).toFloat()
        drawLine(
            color = Color.White,
            start = center,
            end = Offset(
                center.x + cos(hourAngle) * radius * 0.46f,
                center.y + sin(hourAngle) * radius * 0.46f
            ),
            strokeWidth = 2.6.dp.toPx(),
            cap = StrokeCap.Round
        )

        // Ponteiro dos minutos
        val minuteAngle = (((minutes + seconds / 60f) * 6f - 90f) * PI / 180.0).toFloat()
        drawLine(
            color = Color.White.copy(alpha = 0.92f),
            start = center,
            end = Offset(
                center.x + cos(minuteAngle) * radius * 0.68f,
                center.y + sin(minuteAngle) * radius * 0.68f
            ),
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round
        )

        // Ponteiro dos segundos estilo Samsung One UI
        val secondAngle = ((seconds * 6f - 90f) * PI / 180.0).toFloat()
        drawLine(
            color = Color(0xFFFF5252),
            start = center,
            end = Offset(
                center.x + cos(secondAngle) * radius * 0.76f,
                center.y + sin(secondAngle) * radius * 0.76f
            ),
            strokeWidth = 1.2.dp.toPx(),
            cap = StrokeCap.Round
        )

        drawCircle(
            color = Color(0xFFFF5252),
            radius = 2.4.dp.toPx(),
            center = center
        )
    }
}

/**
 * Ícone dinâmico de Calendário mostrando o dia da semana e o dia do mês atual em Português.
 */
@Composable
fun DynamicLiveCalendarIcon(modifier: Modifier = Modifier) {
    var currentMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            currentMillis = System.currentTimeMillis()
            delay(30_000L)
        }
    }

    val (dayOfWeekShort, dayOfMonth) = remember(currentMillis) {
        val cal = Calendar.getInstance().apply { timeInMillis = currentMillis }
        val ptLocale = Locale("pt", "BR")
        val week = cal.getDisplayName(Calendar.DAY_OF_WEEK, Calendar.SHORT, ptLocale)
            ?.replace(".", "")
            ?.uppercase(ptLocale)
            ?.take(3)
            ?: "HOJ"
        week to cal.get(Calendar.DAY_OF_MONTH).toString()
    }

    Column(
        modifier = modifier.background(Color.White),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.34f)
                .background(Color(0xFFEF4444)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = dayOfWeekShort,
                color = Color.White,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.66f),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = dayOfMonth,
                color = Color(0xFF0F172A),
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

/**
 * Renderiza um arquivo animado escolhido pelo usuário:
 * - Lottie (.json)
 * - GIF ou WebP animado via Coil GifDecoder / ImageDecoderDecoder
 */
@Composable
private fun CustomAnimatedFileIcon(
    uriString: String,
    fallbackApp: AppItem
) {
    val context = LocalContext.current
    val isLottieJson = remember(uriString) {
        val lower = uriString.lowercase(Locale.ROOT)
        lower.endsWith(".json") || runCatching {
            val mime = context.contentResolver.getType(Uri.parse(uriString))
            mime?.contains("json") == true
        }.getOrDefault(false)
    }

    if (isLottieJson) {
        val jsonContent = remember(uriString) {
            runCatching {
                context.contentResolver.openInputStream(Uri.parse(uriString))?.use {
                    it.bufferedReader(Charsets.UTF_8).readText()
                }
            }.getOrNull()
        }
        if (!jsonContent.isNullOrBlank()) {
            val composition by rememberLottieComposition(
                LottieCompositionSpec.JsonString(jsonContent)
            )
            LottieAnimation(
                composition = composition,
                iterations = LottieConstants.IterateForever,
                modifier = Modifier.fillMaxSize()
            )
            return
        }
    }

    val gifImageLoader = remember(context) {
        ImageLoader.Builder(context)
            .components {
                if (Build.VERSION.SDK_INT >= 28) {
                    add(ImageDecoderDecoder.Factory())
                } else {
                    add(GifDecoder.Factory())
                }
            }
            .build()
    }

    AsyncImage(
        model = ImageRequest.Builder(context)
            .data(Uri.parse(uriString))
            .crossfade(true)
            .build(),
        imageLoader = gifImageLoader,
        contentDescription = fallbackApp.displayLabel,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize()
    )
}
