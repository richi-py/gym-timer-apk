package com.gymtimer.app.data

import android.content.Context
import com.gymtimer.app.model.TimerConfig
import com.gymtimer.app.model.WorkoutPreset

class ConfigStorage(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): TimerConfig {
        return TimerConfig(
            setsPerBlock = prefs.getInt(KEY_SETS_PER_BLOCK, 4).coerceIn(1, 20),
            totalBlocks = prefs.getInt(KEY_TOTAL_BLOCKS, 4).coerceIn(1, 20),
            useTimedSets = prefs.getBoolean(KEY_USE_TIMED_SETS, false),
            workSeconds = prefs.getInt(KEY_WORK_SECONDS, 45).coerceIn(5, 3600),
            restBetweenSetsSeconds = prefs.getInt(KEY_REST_BETWEEN_SETS, 90).coerceIn(0, 3600),
            longRestSeconds = prefs.getInt(KEY_LONG_REST, 180).coerceIn(0, 3600),
            showOverLockScreen = prefs.getBoolean(KEY_SHOW_OVER_LOCK_SCREEN, true),
            soundAndVibration = prefs.getBoolean(KEY_SOUND_AND_VIBRATION, true),
            keepScreenOn = prefs.getBoolean(KEY_KEEP_SCREEN_ON, false),
            presetId = prefs.getString(KEY_PRESET_ID, WorkoutPreset.HYPERTROPHY.id) ?: WorkoutPreset.HYPERTROPHY.id
        )
    }

    fun save(config: TimerConfig) {
        prefs.edit()
            .putInt(KEY_SETS_PER_BLOCK, config.setsPerBlock)
            .putInt(KEY_TOTAL_BLOCKS, config.totalBlocks)
            .putBoolean(KEY_USE_TIMED_SETS, config.useTimedSets)
            .putInt(KEY_WORK_SECONDS, config.workSeconds)
            .putInt(KEY_REST_BETWEEN_SETS, config.restBetweenSetsSeconds)
            .putInt(KEY_LONG_REST, config.longRestSeconds)
            .putBoolean(KEY_SHOW_OVER_LOCK_SCREEN, config.showOverLockScreen)
            .putBoolean(KEY_SOUND_AND_VIBRATION, config.soundAndVibration)
            .putBoolean(KEY_KEEP_SCREEN_ON, config.keepScreenOn)
            .putString(KEY_PRESET_ID, config.presetId)
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "gym_timer_config_v1"
        private const val KEY_SETS_PER_BLOCK = "sets_per_block"
        private const val KEY_TOTAL_BLOCKS = "total_blocks"
        private const val KEY_USE_TIMED_SETS = "use_timed_sets"
        private const val KEY_WORK_SECONDS = "work_seconds"
        private const val KEY_REST_BETWEEN_SETS = "rest_between_sets"
        private const val KEY_LONG_REST = "long_rest"
        private const val KEY_SHOW_OVER_LOCK_SCREEN = "show_over_lock_screen"
        private const val KEY_SOUND_AND_VIBRATION = "sound_and_vibration"
        private const val KEY_KEEP_SCREEN_ON = "keep_screen_on"
        private const val KEY_PRESET_ID = "preset_id"
    }
}
