package com.signready.app.data.repository

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class UserSettings(
    val showSkeletonOverlay: Boolean = true,
    val voiceFeedbackEnabled: Boolean = false
)

class SettingsRepository(context: Context) {
    private val prefs = context.getSharedPreferences("sign_ready_settings", Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(
        UserSettings(
            showSkeletonOverlay = prefs.getBoolean(KEY_SHOW_SKELETON, true),
            voiceFeedbackEnabled = prefs.getBoolean(KEY_VOICE_FEEDBACK, false)
        )
    )
    val settings: StateFlow<UserSettings> = _settings.asStateFlow()

    fun setShowSkeletonOverlay(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SHOW_SKELETON, enabled).apply()
        _settings.value = _settings.value.copy(showSkeletonOverlay = enabled)
    }

    fun setVoiceFeedbackEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_VOICE_FEEDBACK, enabled).apply()
        _settings.value = _settings.value.copy(voiceFeedbackEnabled = enabled)
    }

    companion object {
        private const val KEY_SHOW_SKELETON = "show_skeleton_overlay"
        private const val KEY_VOICE_FEEDBACK = "voice_feedback_enabled"
    }
}
