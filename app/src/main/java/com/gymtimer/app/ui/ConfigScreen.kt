package com.gymtimer.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gymtimer.app.model.TimerConfig
import com.gymtimer.app.model.WorkoutPreset
import com.gymtimer.app.model.formatSeconds
import com.gymtimer.app.ui.theme.GymColors

@Composable
fun ConfigScreen(
    config: TimerConfig,
    onConfigChange: (TimerConfig) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Spacer(modifier = Modifier.height(4.dp))

        // Presets Row
        Text(
            text = "RUTINAS RÁPIDAS",
            color = GymColors.TextMuted,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.4.sp
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            listOf(
                WorkoutPreset.HYPERTROPHY,
                WorkoutPreset.STRENGTH,
                WorkoutPreset.HIIT
            ).forEach { preset ->
                val selected = config.presetId == preset.id
                PresetChipCard(
                    preset = preset,
                    selected = selected,
                    onClick = {
                        onConfigChange(
                            config.copy(
                                presetId = preset.id,
                                useTimedSets = preset.useTimedSets,
                                workSeconds = preset.workSeconds,
                                restBetweenSetsSeconds = preset.restBetweenSetsSeconds,
                                longRestSeconds = preset.longRestSeconds,
                                setsPerBlock = preset.setsPerBlock,
                                totalBlocks = preset.totalBlocks
                            )
                        )
                    }
                )
            }
        }

        // Card 1: Tiempo entre series
        DurationConfigCard(
            title = "Tiempo entre series",
            subtitle = "Descanso corto entre cada serie del mismo ejercicio",
            seconds = config.restBetweenSetsSeconds,
            accent = GymColors.ShortRestAccent,
            smallStep = 5,
            largeStep = 15,
            quickOptions = listOf(30, 60, 90, 120, 150),
            onSecondsChange = { sec ->
                onConfigChange(
                    config.copy(
                        restBetweenSetsSeconds = sec.coerceIn(5, 1800),
                        presetId = WorkoutPreset.CUSTOM.id
                    )
                )
            }
        )

        // Card 2: Tiempo de descanso largo
        DurationConfigCard(
            title = "Tiempo de descanso",
            subtitle = "Descanso largo al terminar las series de un bloque",
            seconds = config.longRestSeconds,
            accent = GymColors.LongRestAccent,
            smallStep = 15,
            largeStep = 30,
            quickOptions = listOf(90, 120, 180, 240, 300),
            onSecondsChange = { sec ->
                onConfigChange(
                    config.copy(
                        longRestSeconds = sec.coerceIn(10, 3600),
                        presetId = WorkoutPreset.CUSTOM.id
                    )
                )
            }
        )

        // Card 3: Series, bloques y tiempo de serie
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = GymColors.Surface,
            border = BorderStroke(1.dp, GymColors.CardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(
                    text = "Series y estructura",
                    color = GymColors.TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(14.dp))

                CountStepperRow(
                    label = "Series por bloque",
                    value = config.setsPerBlock,
                    accent = GymColors.WorkAccent,
                    onDecrement = {
                        onConfigChange(
                            config.copy(
                                setsPerBlock = (config.setsPerBlock - 1).coerceAtLeast(1),
                                presetId = WorkoutPreset.CUSTOM.id
                            )
                        )
                    },
                    onIncrement = {
                        onConfigChange(
                            config.copy(
                                setsPerBlock = (config.setsPerBlock + 1).coerceAtMost(15),
                                presetId = WorkoutPreset.CUSTOM.id
                            )
                        )
                    }
                )

                HorizontalDivider(
                    color = GymColors.CardBorder.copy(alpha = 0.7f),
                    modifier = Modifier.padding(vertical = 12.dp)
                )

                CountStepperRow(
                    label = "Bloques / ejercicios",
                    value = config.totalBlocks,
                    accent = GymColors.WorkAccent,
                    onDecrement = {
                        onConfigChange(
                            config.copy(
                                totalBlocks = (config.totalBlocks - 1).coerceAtLeast(1),
                                presetId = WorkoutPreset.CUSTOM.id
                            )
                        )
                    },
                    onIncrement = {
                        onConfigChange(
                            config.copy(
                                totalBlocks = (config.totalBlocks + 1).coerceAtMost(12),
                                presetId = WorkoutPreset.CUSTOM.id
                            )
                        )
                    }
                )

                HorizontalDivider(
                    color = GymColors.CardBorder.copy(alpha = 0.7f),
                    modifier = Modifier.padding(vertical = 12.dp)
                )

                ToggleOptionRow(
                    title = "Cronometrar cada serie",
                    subtitle = if (config.useTimedSets) {
                        "Cada serie dura ${formatSeconds(config.workSeconds)}"
                    } else {
                        "Modo libre: toca al terminar tus repeticiones"
                    },
                    checked = config.useTimedSets,
                    accent = GymColors.WorkAccent,
                    onCheckedChange = { enabled ->
                        onConfigChange(
                            config.copy(
                                useTimedSets = enabled,
                                presetId = WorkoutPreset.CUSTOM.id
                            )
                        )
                    }
                )

                if (config.useTimedSets) {
                    Spacer(modifier = Modifier.height(12.dp))
                    InlineDurationAdjuster(
                        seconds = config.workSeconds,
                        accent = GymColors.WorkAccent,
                        quickOptions = listOf(30, 40, 45, 60, 90),
                        onSecondsChange = { sec ->
                            onConfigChange(
                                config.copy(
                                    workSeconds = sec.coerceIn(5, 1800),
                                    presetId = WorkoutPreset.CUSTOM.id
                                )
                            )
                        }
                    )
                }
            }
        }

        // Card 4: Pantalla de bloqueo y avisos
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = GymColors.Surface,
            border = BorderStroke(1.dp, GymColors.CardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = GymColors.WorkAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Pantalla de bloqueo y avisos",
                        color = GymColors.TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                ToggleOptionRow(
                    title = "Mostrar app sobre bloqueo",
                    subtitle = "Ver el contador grande al encender pantalla sin desbloquear",
                    checked = config.showOverLockScreen,
                    accent = GymColors.WorkAccent,
                    onCheckedChange = { onConfigChange(config.copy(showOverLockScreen = it)) }
                )

                HorizontalDivider(
                    color = GymColors.CardBorder.copy(alpha = 0.7f),
                    modifier = Modifier.padding(vertical = 12.dp)
                )

                ToggleOptionRow(
                    title = "Sonido y vibración (3-2-1)",
                    subtitle = "Avisos en los últimos 3 segundos y al terminar el descanso",
                    checked = config.soundAndVibration,
                    accent = GymColors.ShortRestAccent,
                    onCheckedChange = { onConfigChange(config.copy(soundAndVibration = it)) }
                )

                HorizontalDivider(
                    color = GymColors.CardBorder.copy(alpha = 0.7f),
                    modifier = Modifier.padding(vertical = 12.dp)
                )

                ToggleOptionRow(
                    title = "Mantener pantalla encendida",
                    subtitle = "Evita que se bloquee mientras estás dentro de la app",
                    checked = config.keepScreenOn,
                    accent = GymColors.LongRestAccent,
                    onCheckedChange = { onConfigChange(config.copy(keepScreenOn = it)) }
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun PresetChipCard(
    preset: WorkoutPreset,
    selected: Boolean,
    onClick: () -> Unit
) {
    val borderColor = if (selected) GymColors.WorkAccent else GymColors.CardBorder
    val bgColor = if (selected) GymColors.WorkAccent.copy(alpha = 0.14f) else GymColors.Surface

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp)) {
            Text(
                text = preset.label,
                color = if (selected) GymColors.WorkAccent else GymColors.TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = preset.subtitle,
                color = GymColors.TextSecondary,
                fontSize = 11.sp
            )
        }
    }
}

@Composable
private fun DurationConfigCard(
    title: String,
    subtitle: String,
    seconds: Int,
    accent: Color,
    smallStep: Int,
    largeStep: Int,
    quickOptions: List<Int>,
    onSecondsChange: (Int) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = GymColors.Surface,
        border = BorderStroke(1.dp, GymColors.CardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        color = GymColors.TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        color = GymColors.TextSecondary,
                        fontSize = 12.sp
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = formatSeconds(seconds),
                    color = accent,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Fine + coarse step buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StepPillButton(
                    label = "-${largeStep}s",
                    onClick = { onSecondsChange(seconds - largeStep) },
                    modifier = Modifier.weight(1f)
                )
                StepPillButton(
                    label = "-${smallStep}s",
                    onClick = { onSecondsChange(seconds - smallStep) },
                    modifier = Modifier.weight(1f)
                )
                StepPillButton(
                    label = "+${smallStep}s",
                    onClick = { onSecondsChange(seconds + smallStep) },
                    modifier = Modifier.weight(1f)
                )
                StepPillButton(
                    label = "+${largeStep}s",
                    onClick = { onSecondsChange(seconds + largeStep) },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Quick preset durations
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                quickOptions.forEach { opt ->
                    val isSelected = seconds == opt
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isSelected) accent.copy(alpha = 0.18f) else GymColors.SurfaceElevated)
                            .border(
                                width = 1.dp,
                                color = if (isSelected) accent else Color.Transparent,
                                shape = RoundedCornerShape(10.dp)
                            )
                            .clickable { onSecondsChange(opt) }
                            .padding(vertical = 7.dp)
                    ) {
                        Text(
                            text = if (opt < 60) "${opt}s" else formatSeconds(opt),
                            color = if (isSelected) accent else GymColors.TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            style = TextStyle(fontFeatureSettings = "tnum")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InlineDurationAdjuster(
    seconds: Int,
    accent: Color,
    quickOptions: List<Int>,
    onSecondsChange: (Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StepPillButton(label = "-10s", onClick = { onSecondsChange(seconds - 10) }, modifier = Modifier.weight(1f))
            StepPillButton(label = "-5s", onClick = { onSecondsChange(seconds - 5) }, modifier = Modifier.weight(1f))
            Text(
                text = formatSeconds(seconds),
                color = accent,
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold,
                style = TextStyle(fontFeatureSettings = "tnum"),
                modifier = Modifier.padding(horizontal = 8.dp)
            )
            StepPillButton(label = "+5s", onClick = { onSecondsChange(seconds + 5) }, modifier = Modifier.weight(1f))
            StepPillButton(label = "+10s", onClick = { onSecondsChange(seconds + 10) }, modifier = Modifier.weight(1f))
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            quickOptions.forEach { opt ->
                val selected = seconds == opt
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) accent.copy(alpha = 0.18f) else GymColors.SurfaceElevated)
                        .border(1.dp, if (selected) accent else Color.Transparent, RoundedCornerShape(10.dp))
                        .clickable { onSecondsChange(opt) }
                        .padding(vertical = 7.dp)
                ) {
                    Text(
                        text = if (opt < 60) "${opt}s" else formatSeconds(opt),
                        color = if (selected) accent else GymColors.TextSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
                }
            }
        }
    }
}

@Composable
private fun StepPillButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(GymColors.SurfaceElevated)
            .border(1.dp, GymColors.CardBorder, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 9.dp)
    ) {
        Text(
            text = label,
            color = GymColors.TextPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            style = TextStyle(fontFeatureSettings = "tnum")
        )
    }
}

@Composable
private fun CountStepperRow(
    label: String,
    value: Int,
    accent: Color,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = GymColors.TextPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(GymColors.SurfaceElevated)
                    .border(1.dp, GymColors.CardBorder, CircleShape)
                    .clickable(onClick = onDecrement)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Remove,
                    contentDescription = "Disminuir",
                    tint = GymColors.TextPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = value.toString(),
                color = accent,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                style = TextStyle(fontFeatureSettings = "tnum")
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(GymColors.SurfaceElevated)
                    .border(1.dp, GymColors.CardBorder, CircleShape)
                    .clickable(onClick = onIncrement)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Aumentar",
                    tint = GymColors.TextPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun ToggleOptionRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    accent: Color,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = GymColors.TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                color = GymColors.TextSecondary,
                fontSize = 12.sp
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = GymColors.Background,
                checkedTrackColor = accent,
                uncheckedThumbColor = GymColors.TextSecondary,
                uncheckedTrackColor = GymColors.TrackBackground,
                uncheckedBorderColor = GymColors.CardBorder
            )
        )
    }
}
