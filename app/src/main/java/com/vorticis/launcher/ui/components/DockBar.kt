package com.vorticis.launcher.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.vorticis.launcher.model.AppItem
import com.vorticis.launcher.model.DockStyle
import com.vorticis.launcher.model.LauncherPreferences

@Composable
fun DockBar(
    dockSlots: List<AppItem?>,
    preferences: LauncherPreferences,
    iconSizeDp: Dp,
    onAppClick: (AppItem) -> Unit,
    onAppLongClick: (AppItem) -> Unit,
    onEmptySlotClick: (slotIndex: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val dockShape = RoundedCornerShape(28.dp)
    val bgModifier = when (preferences.dockStyle) {
        DockStyle.GLASS_PILL -> Modifier
            .clip(dockShape)
            .background(Color(0xFF0F172A).copy(alpha = 0.56f))
            .border(1.dp, Color.White.copy(alpha = 0.16f), dockShape)
        DockStyle.AMOLED_DARK -> Modifier
            .clip(dockShape)
            .background(Color(0xFF030712).copy(alpha = 0.88f))
            .border(1.dp, Color(0xFF38E8FF).copy(alpha = 0.22f), dockShape)
        DockStyle.TRANSPARENT -> Modifier
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 4.dp)
            .then(bgModifier)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        dockSlots.forEachIndexed { index, app ->
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.Center
            ) {
                if (app != null) {
                    AnimatedAppIconTile(
                        app = app,
                        iconSizeDp = (iconSizeDp * 0.95f),
                        iconShapeStyle = preferences.iconShapeStyle,
                        showLabel = preferences.showDockLabels,
                        labelLineMode = preferences.labelLineMode,
                        labelFontSizeSp = (preferences.labelFontSizeSp - 1f).coerceAtLeast(10f),
                        enableDynamicClockCalendar = preferences.enableDynamicClockCalendar,
                        enableAnimatedIcons = preferences.enableAnimatedIcons,
                        enableTouchPhysics = preferences.enableIconTouchPhysics,
                        onClick = { onAppClick(app) },
                        onLongClick = { onAppLongClick(app) }
                    )
                } else if (!preferences.desktopLocked) {
                    Box(
                        modifier = Modifier
                            .size(iconSizeDp * 0.78f)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.08f))
                            .border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape)
                            .clickable { onEmptySlotClick(index) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Fixar App no Dock",
                            tint = Color.White.copy(alpha = 0.55f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}
