package com.gymtimer.app.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gymtimer.app.model.TimerConfig
import com.gymtimer.app.model.TimerUiState
import com.gymtimer.app.ui.theme.GymColors

private enum class AppTab {
    TIMER,
    CONFIG
}

@Composable
fun GymTimerApp(
    state: TimerUiState,
    hasNotificationPermission: Boolean,
    onRequestNotificationPermission: () -> Unit,
    onConfigChange: (TimerConfig) -> Unit,
    onStartWorkout: () -> Unit,
    onStartQuickRest: () -> Unit,
    onStartQuickLongRest: () -> Unit,
    onTogglePause: () -> Unit,
    onAdjustSeconds: (Int) -> Unit,
    onNextPhase: () -> Unit,
    onStop: () -> Unit
) {
    var selectedTab by rememberSaveable { mutableStateOf(AppTab.TIMER) }

    Scaffold(
        containerColor = GymColors.Background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopHeaderBar(
                isActive = state.isActive,
                lockScreenReady = hasNotificationPermission && state.config.showOverLockScreen,
                onLockBadgeClick = {
                    if (!hasNotificationPermission) {
                        onRequestNotificationPermission()
                    } else {
                        selectedTab = AppTab.CONFIG
                    }
                }
            )
        },
        bottomBar = {
            BottomPillNav(
                selectedTab = selectedTab,
                onSelect = { selectedTab = it }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (!hasNotificationPermission) {
                NotificationPermissionBanner(
                    onEnableClick = onRequestNotificationPermission,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
                )
            }

            Crossfade(
                targetState = selectedTab,
                animationSpec = tween(220),
                label = "tabCrossfade",
                modifier = Modifier.weight(1f)
            ) { tab ->
                when (tab) {
                    AppTab.TIMER -> TimerScreen(
                        state = state,
                        onStartWorkout = onStartWorkout,
                        onStartQuickRest = onStartQuickRest,
                        onStartQuickLongRest = onStartQuickLongRest,
                        onTogglePause = onTogglePause,
                        onAdjustSeconds = onAdjustSeconds,
                        onNextPhase = onNextPhase,
                        onStop = onStop,
                        onOpenConfig = { selectedTab = AppTab.CONFIG }
                    )

                    AppTab.CONFIG -> ConfigScreen(
                        config = state.config,
                        onConfigChange = onConfigChange
                    )
                }
            }
        }
    }
}

@Composable
private fun TopHeaderBar(
    isActive: Boolean,
    lockScreenReady: Boolean,
    onLockBadgeClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(if (isActive) GymColors.WorkAccent else GymColors.ShortRestAccent)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "GymTimer",
                color = GymColors.TextPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.4).sp
            )
        }

        val badgeColor = if (lockScreenReady) GymColors.DoneAccent else GymColors.TextSecondary
        Surface(
            shape = RoundedCornerShape(50),
            color = GymColors.Surface,
            border = BorderStroke(1.dp, if (lockScreenReady) GymColors.DoneAccent.copy(alpha = 0.4f) else GymColors.CardBorder),
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .clickable(onClick = onLockBadgeClick)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = badgeColor,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = if (lockScreenReady) "Bloqueo activo" else "Activar bloqueo",
                    color = badgeColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun NotificationPermissionBanner(
    onEnableClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = GymColors.ShortRestAccent.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, GymColors.ShortRestAccent.copy(alpha = 0.35f)),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onEnableClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.NotificationsActive,
                contentDescription = null,
                tint = GymColors.ShortRestAccent,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "Permite notificaciones para ver el contador en la pantalla de bloqueo",
                color = GymColors.TextPrimary,
                fontSize = 12.sp,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Activar",
                color = GymColors.ShortRestAccent,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun BottomPillNav(
    selectedTab: AppTab,
    onSelect: (AppTab) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(50),
            color = GymColors.Surface,
            border = BorderStroke(1.dp, GymColors.CardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(5.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                NavPillItem(
                    label = "Cronómetro",
                    icon = Icons.Rounded.Timer,
                    selected = selectedTab == AppTab.TIMER,
                    onClick = { onSelect(AppTab.TIMER) },
                    modifier = Modifier.weight(1f)
                )
                NavPillItem(
                    label = "Tiempos",
                    icon = Icons.Rounded.Tune,
                    selected = selectedTab == AppTab.CONFIG,
                    onClick = { onSelect(AppTab.CONFIG) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun NavPillItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor = if (selected) GymColors.SurfaceElevated else Color.Transparent
    val contentColor = if (selected) GymColors.WorkAccent else GymColors.TextSecondary

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(bgColor)
            .clickable(onClick = onClick)
            .padding(vertical = 11.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(7.dp))
        Text(
            text = label,
            color = contentColor,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
        )
    }
}
