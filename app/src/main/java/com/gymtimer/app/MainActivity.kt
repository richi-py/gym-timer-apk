package com.gymtimer.app

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gymtimer.app.data.ConfigStorage
import com.gymtimer.app.service.TimerForegroundService
import com.gymtimer.app.service.TimerRepository
import com.gymtimer.app.ui.GymTimerApp
import com.gymtimer.app.ui.theme.GymTimerTheme

class MainActivity : ComponentActivity() {

    private lateinit var configStorage: ConfigStorage
    private var hasNotificationPermission by mutableStateOf(true)

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPermission = granted || isNotificationPermissionGranted()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        configStorage = ConfigStorage(this)
        val savedConfig = configStorage.load()
        TimerRepository.initialize(savedConfig)
        applyWindowFlags(
            showOverLockScreen = savedConfig.showOverLockScreen,
            keepScreenOn = savedConfig.keepScreenOn
        )

        hasNotificationPermission = isNotificationPermissionGranted()
        if (!hasNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        setContent {
            GymTimerTheme {
                val state by TimerRepository.state.collectAsStateWithLifecycle()

                LaunchedEffect(state.config.showOverLockScreen, state.config.keepScreenOn) {
                    applyWindowFlags(
                        showOverLockScreen = state.config.showOverLockScreen,
                        keepScreenOn = state.config.keepScreenOn
                    )
                }

                GymTimerApp(
                    state = state,
                    hasNotificationPermission = hasNotificationPermission,
                    onRequestNotificationPermission = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    },
                    onConfigChange = { newConfig ->
                        configStorage.save(newConfig)
                        TimerRepository.updateConfig(newConfig)
                    },
                    onStartWorkout = {
                        TimerForegroundService.sendAction(this, TimerForegroundService.ACTION_START_WORKOUT)
                    },
                    onStartQuickRest = {
                        TimerForegroundService.sendAction(this, TimerForegroundService.ACTION_START_QUICK_REST)
                    },
                    onStartQuickLongRest = {
                        TimerForegroundService.sendAction(this, TimerForegroundService.ACTION_START_QUICK_LONG_REST)
                    },
                    onTogglePause = {
                        TimerForegroundService.sendAction(this, TimerForegroundService.ACTION_TOGGLE_PAUSE)
                    },
                    onAdjustSeconds = { delta ->
                        TimerForegroundService.sendAction(this, TimerForegroundService.ACTION_ADJUST_TIME, delta)
                    },
                    onNextPhase = {
                        TimerForegroundService.sendAction(this, TimerForegroundService.ACTION_NEXT_PHASE)
                    },
                    onStop = {
                        TimerForegroundService.sendAction(this, TimerForegroundService.ACTION_STOP)
                    }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        hasNotificationPermission = isNotificationPermissionGranted()
    }

    private fun isNotificationPermissionGranted(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    private fun applyWindowFlags(showOverLockScreen: Boolean, keepScreenOn: Boolean) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(showOverLockScreen)
            setTurnScreenOn(showOverLockScreen)
        } else {
            @Suppress("DEPRECATION")
            if (showOverLockScreen) {
                window.addFlags(
                    WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                        WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
                )
            } else {
                window.clearFlags(
                    WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                        WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
                )
            }
        }

        if (keepScreenOn) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }
}
