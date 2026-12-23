package com.gymtimer.app.model

import kotlin.math.ceil

enum class TimerPhase {
    IDLE,
    WORK,
    REST_BETWEEN_SETS,
    LONG_REST,
    COMPLETED
}

enum class WorkoutPreset(
    val id: String,
    val label: String,
    val subtitle: String,
    val useTimedSets: Boolean,
    val workSeconds: Int,
    val restBetweenSetsSeconds: Int,
    val longRestSeconds: Int,
    val setsPerBlock: Int,
    val totalBlocks: Int
) {
    HYPERTROPHY(
        id = "HYPERTROPHY",
        label = "Hipertrofia",
        subtitle = "1:30 entre series • 3:00 descanso",
        useTimedSets = false,
        workSeconds = 45,
        restBetweenSetsSeconds = 90,
        longRestSeconds = 180,
        setsPerBlock = 4,
        totalBlocks = 4
    ),
    STRENGTH(
        id = "STRENGTH",
        label = "Fuerza",
        subtitle = "2:30 entre series • 4:00 descanso",
        useTimedSets = false,
        workSeconds = 45,
        restBetweenSetsSeconds = 150,
        longRestSeconds = 240,
        setsPerBlock = 5,
        totalBlocks = 3
    ),
    HIIT(
        id = "HIIT",
        label = "HIIT",
        subtitle = "0:40 serie • 0:20 entre series",
        useTimedSets = true,
        workSeconds = 40,
        restBetweenSetsSeconds = 20,
        longRestSeconds = 120,
        setsPerBlock = 6,
        totalBlocks = 3
    ),
    CUSTOM(
        id = "CUSTOM",
        label = "Personal",
        subtitle = "Tus tiempos a medida",
        useTimedSets = false,
        workSeconds = 45,
        restBetweenSetsSeconds = 90,
        longRestSeconds = 180,
        setsPerBlock = 4,
        totalBlocks = 3
    )
}

data class TimerConfig(
    val setsPerBlock: Int = 4,
    val totalBlocks: Int = 4,
    val useTimedSets: Boolean = false,
    val workSeconds: Int = 45,
    val restBetweenSetsSeconds: Int = 90,
    val longRestSeconds: Int = 180,
    val showOverLockScreen: Boolean = true,
    val soundAndVibration: Boolean = true,
    val keepScreenOn: Boolean = false,
    val presetId: String = WorkoutPreset.HYPERTROPHY.id
)

data class TimerUiState(
    val config: TimerConfig = TimerConfig(),
    val phase: TimerPhase = TimerPhase.IDLE,
    val currentSet: Int = 1,
    val currentBlock: Int = 1,
    val remainingMs: Long = 90_000L,
    val totalPhaseMs: Long = 90_000L,
    val elapsedManualMs: Long = 0L,
    val isRunning: Boolean = false,
    val isPaused: Boolean = false,
    val isQuickRestOnly: Boolean = false
) {
    val isActive: Boolean
        get() = phase == TimerPhase.WORK || phase == TimerPhase.REST_BETWEEN_SETS || phase == TimerPhase.LONG_REST

    val isManualWorkPhase: Boolean
        get() = phase == TimerPhase.WORK && !config.useTimedSets

    val progress: Float
        get() = when {
            phase == TimerPhase.IDLE -> 1f
            phase == TimerPhase.COMPLETED -> 1f
            isManualWorkPhase -> 1f
            totalPhaseMs <= 0L -> 0f
            else -> (remainingMs.toFloat() / totalPhaseMs.toFloat()).coerceIn(0f, 1f)
        }

    val displaySeconds: Int
        get() = when {
            phase == TimerPhase.IDLE -> config.restBetweenSetsSeconds
            phase == TimerPhase.COMPLETED -> 0
            isManualWorkPhase -> (elapsedManualMs / 1000L).toInt()
            else -> ceil(remainingMs / 1000.0).toInt().coerceAtLeast(0)
        }

    val formattedTime: String
        get() = formatSeconds(displaySeconds)

    val phaseTitle: String
        get() = when (phase) {
            TimerPhase.IDLE -> "Listo para entrenar"
            TimerPhase.WORK -> if (config.useTimedSets) "Serie activa" else "En serie"
            TimerPhase.REST_BETWEEN_SETS -> "Entre series"
            TimerPhase.LONG_REST -> "Descanso largo"
            TimerPhase.COMPLETED -> "¡Entrenamiento listo!"
        }

    val nextPhaseLabel: String
        get() = when (phase) {
            TimerPhase.IDLE -> "Entre series ${formatSeconds(config.restBetweenSetsSeconds)} • Descanso ${formatSeconds(config.longRestSeconds)}"
            TimerPhase.WORK -> when {
                currentSet < config.setsPerBlock -> "Siguiente: Entre series (${formatSeconds(config.restBetweenSetsSeconds)})"
                currentBlock < config.totalBlocks -> "Siguiente: Descanso largo (${formatSeconds(config.longRestSeconds)})"
                else -> "Última serie del entrenamiento"
            }
            TimerPhase.REST_BETWEEN_SETS -> if (isQuickRestOnly) {
                "Descanso rápido"
            } else {
                "Siguiente: Serie ${currentSet + 1} de ${config.setsPerBlock}"
            }
            TimerPhase.LONG_REST -> if (isQuickRestOnly) {
                "Descanso largo rápido"
            } else {
                "Siguiente: Bloque ${currentBlock + 1} • Serie 1"
            }
            TimerPhase.COMPLETED -> "${config.totalBlocks} bloques × ${config.setsPerBlock} series completados"
        }
}

fun formatSeconds(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val mins = safe / 60
    val secs = safe % 60
    return "%02d:%02d".format(mins, secs)
}
