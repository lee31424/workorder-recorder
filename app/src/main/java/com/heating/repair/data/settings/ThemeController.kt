package com.heating.repair.data.settings

import android.content.Context
import com.heating.repair.model.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * 主题偏好：用 SharedPreferences 而不是 DataStore，
 * 因为启动第一帧就要知道当前模式，不能异步等待。
 */
class ThemeController(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private val _mode = MutableStateFlow(ThemeMode.fromName(prefs.getString(KEY_MODE, null)))
    val mode: StateFlow<ThemeMode> = _mode

    fun setMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_MODE, mode.name).apply()
        _mode.value = mode
    }

    companion object {
        private const val PREFS = "theme_prefs"
        private const val KEY_MODE = "theme_mode"
    }
}
