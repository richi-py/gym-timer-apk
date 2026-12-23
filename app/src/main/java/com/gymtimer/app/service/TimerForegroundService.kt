package com.gymtimer.app.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.gymtimer.app.MainActivity
import com.gymtimer.app.R
import com.gymtimer.app.data.ConfigStorage
import com.gymtimer.app.engine.TimerStateMachine
import com.gymtimer.app.model.TimerPhase
import com.gymtimer.app.model.TimerUiState
import com.gymtimer.app.model.formatSeconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.ceil

class TimerForegroundService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var notificationManager: NotificationManager
    private lateinit var alertManager: AlertManager
    private lateinit var configStorage: ConfigStorage

    private var tickerJob: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null

    private var phaseEndRealtimeMs: Long = 0L
    private var manualStartRealtimeMs: Long = 0L
    private var lastCountdownBeepSecond: Int = -1
    private var lastNotificationProgressSec: Int = -1
    private var isForegroundStarted: Boolean = false

    override fun onCreate() {
        super.onCreate()
        notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        alertManager = AlertManager(this)
        configStorage = ConfigStorage(this)
        TimerRepository.initialize(configStorage.load())
        createNotificationChannels()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action ?: return START_NOT_STICKY
        val currentConfig = configStorage.load()
        TimerRepository.updateConfig(currentConfig)

        when (action) {
            ACTION_START_WORKOUT -> {
                val next = TimerStateMachine.startWorkout(currentConfig)
                applyAndRunState(next, resetClock = true)
            }

            ACTION_START_QUICK_REST -> {
                val next = TimerStateMachine.startQuickRest(currentConfig, isLongRest = false)
                applyAndRunState(next, resetClock = true)
            }

            ACTION_START_QUICK_LONG_REST -> {
                val next = TimerStateMachine.startQuickRest(currentConfig, isLongRest = true)
                applyAndRunState(next, resetClock = true)
            }

            ACTION_TOGGLE_PAUSE -> {
                val cur = TimerRepository.state.value
                if (cur.isActive) {
                    val toggled = TimerStateMachine.togglePause(cur)
                    applyAndRunState(toggled, resetClock = toggled.isRunning)
                }
            }

            ACTION_ADJUST_TIME -> {
                val delta = intent.getIntExtra(EXTRA_DELTA_SECONDS, 15)
                val cur = TimerRepository.state.value
                val adjusted = TimerStateMachine.adjustRemainingTime(cur, delta)
                applyAndRunState(adjusted, resetClock = adjusted.isRunning)
            }

            ACTION_NEXT_PHASE -> {
                val cur = TimerRepository.state.value
                val next = TimerStateMachine.advancePhase(cur)
                if (next.phase == TimerPhase.COMPLETED) {
                    handleCompletion(next)
                } else {
                    applyAndRunState(next, resetClock = true)
                }
            }

            ACTION_STOP -> {
                stopAndReset()
            }
        }

        return START_STICKY
    }

    private fun applyAndRunState(state: TimerUiState, resetClock: Boolean) {
        TimerRepository.updateState(state)
        lastCountdownBeepSecond = -1
        lastNotificationProgressSec = -1

        if (state.isActive) {
            ensureForeground(state)
            if (state.isRunning) {
                if (resetClock) {
                    val now = SystemClock.elapsedRealtime()
                    if (state.isManualWorkPhase) {
                        manualStartRealtimeMs = now - state.elapsedManualMs
                    } else {
                        phaseEndRealtimeMs = now + state.remainingMs
                    }
                }
                acquireCpuWakeLock()
                startTicker()
            } else {
                tickerJob?.cancel()
                releaseCpuWakeLock()
                updateOngoingNotification(state)
            }
        } else {
            tickerJob?.cancel()
            releaseCpuWakeLock()
            stopForegroundSafely()
            stopSelf()
        }
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = serviceScope.launch {
            while (isActive) {
                val cur = TimerRepository.state.value
                if (!cur.isActive || !cur.isRunning) break

                val now = SystemClock.elapsedRealtime()
                if (cur.isManualWorkPhase) {
                    val elapsed = (now - manualStartRealtimeMs).coerceAtLeast(0L)
                    val updated = cur.copy(elapsedManualMs = elapsed)
                    TimerRepository.updateState(updated)
                } else {
                    val remaining = (phaseEndRealtimeMs - now).coerceAtLeast(0L)
                    val remainingSec = ceil(remaining / 1000.0).toInt()

                    if (cur.config.soundAndVibration && remainingSec in 1..3 && remainingSec != lastCountdownBeepSecond) {
                        lastCountdownBeepSecond = remainingSec
                        alertManager.playCountdownTick()
                    }

                    if (remaining <= 0L) {
                        val next = TimerStateMachine.advancePhase(cur.copy(remainingMs = 0L))
                        if (next.phase == TimerPhase.COMPLETED) {
                            handleCompletion(next)
                            break
                        } else {
                            if (next.config.soundAndVibration) {
                                alertManager.playPhaseTransition()
                            }
                            if (next.config.showOverLockScreen) {
                                pulseScreenWake()
                            }
                            TimerRepository.updateState(next)
                            lastCountdownBeepSecond = -1
                            lastNotificationProgressSec = -1
                            val nextNow = SystemClock.elapsedRealtime()
                            if (next.isManualWorkPhase) {
                                manualStartRealtimeMs = nextNow
                            } else {
                                phaseEndRealtimeMs = nextNow + next.remainingMs
                            }
                            updateOngoingNotification(next)
                        }
                    } else {
                        val updated = cur.copy(remainingMs = remaining)
                        TimerRepository.updateState(updated)

                        // Refresh progress bar smoothly every 3 seconds without disrupting native chronometer
                        if (lastNotificationProgressSec == -1 || kotlin.math.abs(lastNotificationProgressSec - remainingSec) >= 3) {
                            lastNotificationProgressSec = remainingSec
                            updateOngoingNotification(updated)
                        }
                    }
                }

                delay(100L)
            }
        }
    }

    private fun handleCompletion(completedState: TimerUiState) {
        tickerJob?.cancel()
        releaseCpuWakeLock()
        TimerRepository.updateState(completedState)
        if (completedState.config.soundAndVibration) {
            alertManager.playWorkoutComplete()
        }
        if (completedState.config.showOverLockScreen) {
            pulseScreenWake()
        }
        stopForegroundSafely()
        showCompletedNotification(completedState)
        stopSelf()
    }

    private fun stopAndReset() {
        tickerJob?.cancel()
        releaseCpuWakeLock()
        val cfg = configStorage.load()
        TimerRepository.updateState(TimerStateMachine.idle(cfg))
        notificationManager.cancel(NOTIFICATION_COMPLETED_ID)
        stopForegroundSafely()
        stopSelf()
    }

    private fun ensureForeground(state: TimerUiState) {
        notificationManager.cancel(NOTIFICATION_COMPLETED_ID)
        val notification = buildOngoingNotification(state)
        if (!isForegroundStarted) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                ServiceCompat.startForeground(
                    this,
                    NOTIFICATION_ONGOING_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                )
            } else {
                startForeground(NOTIFICATION_ONGOING_ID, notification)
            }
            isForegroundStarted = true
        } else {
            notificationManager.notify(NOTIFICATION_ONGOING_ID, notification)
        }
    }

    private fun updateOngoingNotification(state: TimerUiState) {
        if (!isForegroundStarted) {
            ensureForeground(state)
        } else {
            notificationManager.notify(NOTIFICATION_ONGOING_ID, buildOngoingNotification(state))
        }
    }

    private fun stopForegroundSafely() {
        if (isForegroundStarted) {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
            isForegroundStarted = false
        }
        notificationManager.cancel(NOTIFICATION_ONGOING_ID)
    }

    private fun buildOngoingNotification(state: TimerUiState): Notification {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            this,
            REQ_OPEN_APP,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val accentColor = when (state.phase) {
            TimerPhase.WORK -> Color.parseColor("#C8FF2E")
            TimerPhase.REST_BETWEEN_SETS -> Color.parseColor("#38BDF8")
            TimerPhase.LONG_REST -> Color.parseColor("#A78BFA")
            else -> Color.parseColor("#34D399")
        }

        val setProgressText = if (state.isQuickRestOnly) {
            "Temporizador rápido"
        } else {
            "Serie ${state.currentSet}/${state.config.setsPerBlock} • Bloque ${state.currentBlock}/${state.config.totalBlocks}"
        }

        val title = when {
            state.isPaused -> "En pausa • ${state.formattedTime} (${state.phaseTitle})"
            state.isManualWorkPhase -> "En serie • $setProgressText"
            else -> "${state.phaseTitle} • $setProgressText"
        }

        val subtitle = when {
            state.isPaused -> "Toca Reanudar para continuar"
            state.isManualWorkPhase -> "Toca 'Terminar serie' al acabar tus repeticiones"
            else -> state.nextPhaseLabel
        }

        val builder = NotificationCompat.Builder(this, CHANNEL_ONGOING_ID)
            .setSmallIcon(R.drawable.ic_stat_timer)
            .setContentTitle(title)
            .setContentText(subtitle)
            .setSubText("GymTimer")
            .setColor(accentColor)
            .setColorized(false)
            .setCategory(NotificationCompat.CATEGORY_STOPWATCH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(contentPendingIntent)

        // Live lock-screen native countdown or elapsed chronometer!
        if (state.isRunning) {
            if (state.isManualWorkPhase) {
                builder
                    .setShowWhen(true)
                    .setUsesChronometer(true)
                    .setChronometerCountDown(false)
                    .setWhen(System.currentTimeMillis() - state.elapsedManualMs)
            } else {
                val totalSec = (state.totalPhaseMs / 1000L).toInt().coerceAtLeast(1)
                val remainingSec = ceil(state.remainingMs / 1000.0).toInt().coerceIn(0, totalSec)
                val elapsedSec = (totalSec - remainingSec).coerceIn(0, totalSec)
                builder
                    .setShowWhen(true)
                    .setUsesChronometer(true)
                    .setChronometerCountDown(true)
                    .setWhen(System.currentTimeMillis() + state.remainingMs)
                    .setProgress(totalSec, elapsedSec, false)
            }
        } else {
            builder
                .setShowWhen(false)
                .setUsesChronometer(false)
        }

        // Interactive lock-screen action buttons
        if (state.isManualWorkPhase) {
            builder.addAction(
                0,
                "Terminar serie",
                servicePendingIntent(ACTION_NEXT_PHASE, REQ_NEXT)
            )
            builder.addAction(
                0,
                if (state.isRunning) "Pausar" else "Reanudar",
                servicePendingIntent(ACTION_TOGGLE_PAUSE, REQ_PAUSE)
            )
            builder.addAction(
                0,
                "Detener",
                servicePendingIntent(ACTION_STOP, REQ_STOP)
            )
        } else {
            builder.addAction(
                0,
                if (state.isRunning) "Pausar" else "Reanudar",
                servicePendingIntent(ACTION_TOGGLE_PAUSE, REQ_PAUSE)
            )
            builder.addAction(
                0,
                "+15s",
                servicePendingIntent(ACTION_ADJUST_TIME, REQ_ADD_15, 15)
            )
            builder.addAction(
                0,
                "Saltar",
                servicePendingIntent(ACTION_NEXT_PHASE, REQ_NEXT)
            )
        }

        return builder.build()
    }

    private fun showCompletedNotification(state: TimerUiState) {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            this,
            REQ_OPEN_APP,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val summary = if (state.isQuickRestOnly) {
            "Tiempo de descanso terminado. ¡A darle!"
        } else {
            "Completaste ${state.config.totalBlocks} bloques × ${state.config.setsPerBlock} series."
        }

        val notification = NotificationCompat.Builder(this, CHANNEL_ALERTS_ID)
            .setSmallIcon(R.drawable.ic_stat_timer)
            .setContentTitle("¡Tiempo completado!")
            .setContentText(summary)
            .setColor(Color.parseColor("#34D399"))
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .build()

        notificationManager.notify(NOTIFICATION_COMPLETED_ID, notification)
    }

    private fun servicePendingIntent(action: String, requestCode: Int, deltaSec: Int? = null): PendingIntent {
        val intent = Intent(this, TimerForegroundService::class.java).apply {
            this.action = action
            if (deltaSec != null) {
                putExtra(EXTRA_DELTA_SECONDS, deltaSec)
            }
        }
        return PendingIntent.getService(
            this,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun createNotificationChannels() {
        val ongoingChannel = NotificationChannel(
            CHANNEL_ONGOING_ID,
            "Contador en pantalla de bloqueo",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Muestra el temporizador activo del gimnasio en la pantalla de bloqueo"
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            setSound(null, null)
            enableVibration(false)
            setShowBadge(false)
        }

        val alertsChannel = NotificationChannel(
            CHANNEL_ALERTS_ID,
            "Avisos de fin de descanso",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Avisos cuando finaliza un descanso o entrenamiento"
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            enableVibration(true)
        }

        notificationManager.createNotificationChannel(ongoingChannel)
        notificationManager.createNotificationChannel(alertsChannel)
    }

    private fun acquireCpuWakeLock() {
        try {
            if (wakeLock == null) {
                val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
                wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "GymTimer::TimerWakeLock")
                wakeLock?.setReferenceCounted(false)
            }
            if (wakeLock?.isHeld == false) {
                wakeLock?.acquire(60 * 60 * 1000L) // Up to 60 min per active session
            }
        } catch (_: Throwable) {
        }
    }

    private fun releaseCpuWakeLock() {
        try {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
            }
        } catch (_: Throwable) {
        }
    }

    @Suppress("DEPRECATION")
    private fun pulseScreenWake() {
        try {
            val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
            if (!pm.isInteractive) {
                val screenLock = pm.newWakeLock(
                    PowerManager.SCREEN_BRIGHT_WAKE_LOCK or PowerManager.ACQUIRE_CAUSES_WAKEUP,
                    "GymTimer::ScreenWake"
                )
                screenLock.acquire(3_500L)
            }
        } catch (_: Throwable) {
        }
    }

    override fun onDestroy() {
        tickerJob?.cancel()
        releaseCpuWakeLock()
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val CHANNEL_ONGOING_ID = "gym_timer_ongoing_lockscreen_v1"
        private const val CHANNEL_ALERTS_ID = "gym_timer_alerts_v1"
        private const val NOTIFICATION_ONGOING_ID = 1001
        private const val NOTIFICATION_COMPLETED_ID = 1002

        private const val REQ_OPEN_APP = 100
        private const val REQ_PAUSE = 101
        private const val REQ_ADD_15 = 102
        private const val REQ_NEXT = 103
        private const val REQ_STOP = 104

        const val ACTION_START_WORKOUT = "com.gymtimer.app.ACTION_START_WORKOUT"
        const val ACTION_START_QUICK_REST = "com.gymtimer.app.ACTION_START_QUICK_REST"
        const val ACTION_START_QUICK_LONG_REST = "com.gymtimer.app.ACTION_START_QUICK_LONG_REST"
        const val ACTION_TOGGLE_PAUSE = "com.gymtimer.app.ACTION_TOGGLE_PAUSE"
        const val ACTION_ADJUST_TIME = "com.gymtimer.app.ACTION_ADJUST_TIME"
        const val ACTION_NEXT_PHASE = "com.gymtimer.app.ACTION_NEXT_PHASE"
        const val ACTION_STOP = "com.gymtimer.app.ACTION_STOP"
        const val EXTRA_DELTA_SECONDS = "extra_delta_seconds"

        fun sendAction(context: Context, action: String, deltaSeconds: Int? = null) {
            val intent = Intent(context, TimerForegroundService::class.java).apply {
                this.action = action
                if (deltaSeconds != null) {
                    putExtra(EXTRA_DELTA_SECONDS, deltaSeconds)
                }
            }
            val startsForeground = action == ACTION_START_WORKOUT ||
                action == ACTION_START_QUICK_REST ||
                action == ACTION_START_QUICK_LONG_REST

            if (startsForeground) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }
    }
}
