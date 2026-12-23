package com.gymtimer.app.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gymtimer.app.model.TimerPhase
import com.gymtimer.app.model.TimerUiState
import com.gymtimer.app.model.formatSeconds
import com.gymtimer.app.ui.theme.GymColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun TimerScreen(
    state: TimerUiState,
    onStartWorkout: () -> Unit,
    onStartQuickRest: () -> Unit,
    onStartQuickLongRest: () -> Unit,
    onTogglePause: () -> Unit,
    onAdjustSeconds: (Int) -> Unit,
    onNextPhase: () -> Unit,
    onStop: () -> Unit,
    onOpenConfig: () -> Unit,
    modifier: Modifier = Modifier
) {
    val targetAccent = when (state.phase) {
        TimerPhase.IDLE -> GymColors.WorkAccent
        TimerPhase.WORK -> GymColors.WorkAccent
        TimerPhase.REST_BETWEEN_SETS -> GymColors.ShortRestAccent
        TimerPhase.LONG_REST -> GymColors.LongRestAccent
        TimerPhase.COMPLETED -> GymColors.DoneAccent
    }
    val accent by animateColorAsState(
        targetValue = targetAccent,
        animationSpec = tween(durationMillis = 350),
        label = "phaseAccent"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(8.dp))

        // Phase Pill Badge
        Surface(
            shape = RoundedCornerShape(50),
            color = accent.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, accent.copy(alpha = 0.42f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(accent)
                )
                Text(
                    text = state.phaseTitle.uppercase(),
                    color = accent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.4.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Set & Block indicator bars
        if (!state.isQuickRestOnly) {
            SetProgressHeader(
                currentSet = state.currentSet,
                totalSets = state.config.setsPerBlock,
                currentBlock = state.currentBlock,
                totalBlocks = state.config.totalBlocks,
                isIdle = state.phase == TimerPhase.IDLE,
                isCompleted = state.phase == TimerPhase.COMPLETED,
                accent = accent
            )
        } else {
            Text(
                text = "Temporizador rápido en pantalla de bloqueo",
                color = GymColors.TextSecondary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Centerpiece Circular Countdown Ring
        CircularTimerRing(
            formattedTime = state.formattedTime,
            progress = state.progress,
            accent = accent,
            subLabel = when {
                state.isPaused -> "EN PAUSA"
                state.phase == TimerPhase.IDLE -> "ENTRE SERIES CONFIG."
                state.phase == TimerPhase.COMPLETED -> "COMPLETADO"
                state.isManualWorkPhase -> "TIEMPO EN SERIE"
                state.phase == TimerPhase.WORK -> "DURACIÓN SERIE"
                state.phase == TimerPhase.REST_BETWEEN_SETS -> "DESCANSO ENTRE SERIES"
                else -> "DESCANSO ENTRE BLOQUES"
            }
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Next Phase Preview Pill
        Text(
            text = state.nextPhaseLabel,
            color = GymColors.TextSecondary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 12.dp)
        )

        Spacer(modifier = Modifier.height(22.dp))

        // Context-aware Controls
        when {
            state.phase == TimerPhase.IDLE || state.phase == TimerPhase.COMPLETED -> {
                IdleControls(
                    state = state,
                    accent = accent,
                    onStartWorkout = onStartWorkout,
                    onStartQuickRest = onStartQuickRest,
                    onStartQuickLongRest = onStartQuickLongRest,
                    onOpenConfig = onOpenConfig
                )
            }

            state.isManualWorkPhase -> {
                ManualWorkControls(
                    isRunning = state.isRunning,
                    accent = accent,
                    onFinishSet = onNextPhase,
                    onTogglePause = onTogglePause,
                    onStop = onStop
                )
            }

            else -> {
                TimedActiveControls(
                    isRunning = state.isRunning,
                    accent = accent,
                    onTogglePause = onTogglePause,
                    onAdjustSeconds = onAdjustSeconds,
                    onNextPhase = onNextPhase,
                    onStop = onStop
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun SetProgressHeader(
    currentSet: Int,
    totalSets: Int,
    currentBlock: Int,
    totalBlocks: Int,
    isIdle: Boolean,
    isCompleted: Boolean,
    accent: Color
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = if (isIdle) {
                "$totalBlocks bloques  •  $totalSets series por bloque"
            } else {
                "Serie $currentSet de $totalSets   •   Bloque $currentBlock de $totalBlocks"
            },
            color = GymColors.TextSecondary,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth(0.76f)
        ) {
            val segments = totalSets.coerceIn(1, 12)
            for (i in 1..segments) {
                val filled = when {
                    isCompleted -> true
                    isIdle -> false
                    else -> i <= currentSet
                }
                val isCurrent = !isIdle && !isCompleted && i == currentSet
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(5.dp)
                        .clip(RoundedCornerShape(50))
                        .background(
                            when {
                                isCurrent -> accent
                                filled -> accent.copy(alpha = 0.52f)
                                else -> GymColors.TrackBackground
                            }
                        )
                )
            }
        }
    }
}

@Composable
private fun CircularTimerRing(
    formattedTime: String,
    progress: Float,
    accent: Color,
    subLabel: String
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "ringProgress"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(274.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 15.dp.toPx()
            val inset = strokePx / 2f + 10.dp.toPx()
            val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
            val topLeft = Offset(inset, inset)
            val center = Offset(size.width / 2f, size.height / 2f)

            // Ambient soft glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        accent.copy(alpha = 0.16f),
                        accent.copy(alpha = 0.04f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = size.minDimension * 0.52f
                ),
                radius = size.minDimension * 0.52f,
                center = center
            )

            // Inner subtle disc
            drawCircle(
                color = GymColors.Surface,
                radius = (arcSize.minDimension / 2f) - strokePx * 0.65f,
                center = center
            )

            // Background ring track
            drawArc(
                color = GymColors.TrackBackground,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            // Active progress arc
            val sweep = 360f * animatedProgress
            if (sweep > 0.5f) {
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            accent.copy(alpha = 0.72f),
                            accent,
                            accent
                        ),
                        center = center
                    ),
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )

                // Bright tip dot
                val angleRad = ((-90f + sweep) * PI / 180.0)
                val radius = arcSize.minDimension / 2f
                val tipX = center.x + (radius * cos(angleRad)).toFloat()
                val tipY = center.y + (radius * sin(angleRad)).toFloat()
                drawCircle(
                    color = Color.White,
                    radius = 4.dp.toPx(),
                    center = Offset(tipX, tipY)
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = formattedTime,
                style = TextStyle(
                    color = GymColors.TextPrimary,
                    fontSize = 62.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-1.5).sp,
                    fontFeatureSettings = "tnum"
                )
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = subLabel,
                color = accent,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.4.sp
            )
        }
    }
}

@Composable
private fun IdleControls(
    state: TimerUiState,
    accent: Color,
    onStartWorkout: () -> Unit,
    onStartQuickRest: () -> Unit,
    onStartQuickLongRest: () -> Unit,
    onOpenConfig: () -> Unit
) {
    // Configured times summary bar (clickable to edit)
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = GymColors.Surface,
        border = BorderStroke(1.dp, GymColors.CardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable { onOpenConfig() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 14.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SummaryMetric(
                label = "Serie",
                value = if (state.config.useTimedSets) formatSeconds(state.config.workSeconds) else "Libre",
                color = GymColors.WorkAccent
            )
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(28.dp)
                    .background(GymColors.CardBorder)
            )
            SummaryMetric(
                label = "Entre series",
                value = formatSeconds(state.config.restBetweenSetsSeconds),
                color = GymColors.ShortRestAccent
            )
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(28.dp)
                    .background(GymColors.CardBorder)
            )
            SummaryMetric(
                label = "Descanso",
                value = formatSeconds(state.config.longRestSeconds),
                color = GymColors.LongRestAccent
            )
        }
    }

    Spacer(modifier = Modifier.height(18.dp))

    // Primary Start Workout CTA
    Button(
        onClick = onStartWorkout,
        shape = RoundedCornerShape(18.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = accent,
            contentColor = GymColors.Background
        ),
        contentPadding = PaddingValues(vertical = 16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Icon(
            imageVector = if (state.phase == TimerPhase.COMPLETED) Icons.Rounded.Refresh else Icons.Rounded.FitnessCenter,
            contentDescription = null,
            modifier = Modifier.size(21.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = if (state.phase == TimerPhase.COMPLETED) "Reiniciar rutina" else "Iniciar entrenamiento",
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold
        )
    }

    Spacer(modifier = Modifier.height(12.dp))

    // Quick Rest Shortcuts (1-tap directly to lock-screen countdown!)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        QuickRestButton(
            title = "Entre series",
            duration = formatSeconds(state.config.restBetweenSetsSeconds),
            accent = GymColors.ShortRestAccent,
            onClick = onStartQuickRest,
            modifier = Modifier.weight(1f)
        )
        QuickRestButton(
            title = "Descanso",
            duration = formatSeconds(state.config.longRestSeconds),
            accent = GymColors.LongRestAccent,
            onClick = onStartQuickLongRest,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun SummaryMetric(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            color = color,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            style = TextStyle(fontFeatureSettings = "tnum")
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            color = GymColors.TextMuted,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun QuickRestButton(
    title: String,
    duration: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = accent.copy(alpha = 0.10f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.32f)),
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Timer,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(
                    text = title,
                    color = GymColors.TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = duration,
                    color = accent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
            }
        }
    }
}

@Composable
private fun ManualWorkControls(
    isRunning: Boolean,
    accent: Color,
    onFinishSet: () -> Unit,
    onTogglePause: () -> Unit,
    onStop: () -> Unit
) {
    Button(
        onClick = onFinishSet,
        shape = RoundedCornerShape(18.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = accent,
            contentColor = GymColors.Background
        ),
        contentPadding = PaddingValues(vertical = 17.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Icon(
            imageVector = Icons.Rounded.Check,
            contentDescription = null,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = "Terminar serie • Iniciar descanso",
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold
        )
    }

    Spacer(modifier = Modifier.height(12.dp))

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        OutlinedButton(
            onClick = onTogglePause,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, GymColors.CardBorder),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = GymColors.TextPrimary),
            contentPadding = PaddingValues(vertical = 13.dp),
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = if (isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = null,
                modifier = Modifier.size(19.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(text = if (isRunning) "Pausar" else "Reanudar", fontWeight = FontWeight.SemiBold)
        }

        OutlinedButton(
            onClick = onStop,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, GymColors.DangerAccent.copy(alpha = 0.4f)),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = GymColors.DangerAccent),
            contentPadding = PaddingValues(vertical = 13.dp),
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = Icons.Rounded.Stop,
                contentDescription = null,
                modifier = Modifier.size(19.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(text = "Detener", fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun TimedActiveControls(
    isRunning: Boolean,
    accent: Color,
    onTogglePause: () -> Unit,
    onAdjustSeconds: (Int) -> Unit,
    onNextPhase: () -> Unit,
    onStop: () -> Unit
) {
    // Primary row: -15s | Play/Pause | +15s
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        CircleAdjustButton(label = "-15s", onClick = { onAdjustSeconds(-15) })

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(76.dp)
                .clip(CircleShape)
                .background(accent)
                .clickable(onClick = onTogglePause)
        ) {
            Icon(
                imageVector = if (isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = if (isRunning) "Pausar" else "Reanudar",
                tint = GymColors.Background,
                modifier = Modifier.size(36.dp)
            )
        }

        CircleAdjustButton(label = "+15s", onClick = { onAdjustSeconds(15) })
    }

    Spacer(modifier = Modifier.height(18.dp))

    // Secondary row: Saltar | Detener
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        OutlinedButton(
            onClick = onNextPhase,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, GymColors.CardBorder),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = GymColors.TextPrimary),
            contentPadding = PaddingValues(vertical = 13.dp),
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = Icons.Rounded.SkipNext,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(text = "Saltar fase", fontWeight = FontWeight.SemiBold)
        }

        OutlinedButton(
            onClick = onStop,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, GymColors.DangerAccent.copy(alpha = 0.4f)),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = GymColors.DangerAccent),
            contentPadding = PaddingValues(vertical = 13.dp),
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = Icons.Rounded.Stop,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(text = "Detener", fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun CircleAdjustButton(label: String, onClick: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(58.dp)
            .clip(CircleShape)
            .background(GymColors.SurfaceElevated)
            .border(1.dp, GymColors.CardBorder, CircleShape)
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            color = GymColors.TextPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            style = TextStyle(fontFeatureSettings = "tnum")
        )
    }
}
