package com.app.pillar.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.app.pillar.data.config.PreferenceConfig
import com.app.pillar.domain.repository.ConfigRepository

/**
 * SharedPreferences-backed implementation of ConfigRepository.
 *
 * Safe: uses default = single-sim (false) if key absent.
 */
class ConfigRepositoryImpl(
    context: Context
) : ConfigRepository {

    private val prefs: SharedPreferences = context.getSharedPreferences(PreferenceConfig.PREFS_NAME, Context.MODE_PRIVATE)

    override fun setSimModeMultiple(isMultiple: Boolean) {
        prefs.edit().putBoolean(PreferenceConfig.KEY_SIM_MODE_IS_MULTIPLE, isMultiple).apply()
    }

    override fun isSimModeMultiple(): Boolean {
        return prefs.getBoolean(PreferenceConfig.KEY_SIM_MODE_IS_MULTIPLE, false)
    }

    override fun saveToken(token: String) {
        prefs.edit().putString(PreferenceConfig.ACCESS_TOKEN, token).apply()
    }

    override fun saveRefreshToken(refreshToken: String) {
        prefs.edit().putString(PreferenceConfig.REFRESH_TOKEN, refreshToken).apply()
    }

    override fun saveSessionId(sessionId: String) {
        prefs.edit().putString(PreferenceConfig.SESSION_ID, sessionId).apply()
    }

    override fun getToken(): String? {
        return prefs.getString(PreferenceConfig.ACCESS_TOKEN, null)
    }

    override fun getRefreshToken(): String? {
        return prefs.getString(PreferenceConfig.REFRESH_TOKEN, null)
    }

    override fun getSessionId(): String? {
        return prefs.getString(PreferenceConfig.SESSION_ID, null)
    }

    override fun clearToken() {
        prefs.edit().remove(PreferenceConfig.ACCESS_TOKEN).apply()
    }

    override fun clearRefreshToken() {
        prefs.edit().remove(PreferenceConfig.REFRESH_TOKEN).apply()
    }

    override fun clearSessionId() {
        prefs.edit().remove(PreferenceConfig.SESSION_ID).apply()
    }

}