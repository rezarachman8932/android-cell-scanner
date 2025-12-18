package com.app.pillar.domain.repository

import com.app.pillar.data.scan_search.ScanGetTaskParam

/**
 * Repository interface for simple config values used by the scanner app.
 *
 * Keep minimal to avoid touching other layers.
 */
interface ConfigRepository {
    /**
     * Persist whether the scanner should use multiple SIMs or single SIM mode.
     * @param isMultiple true => multi-sim mode; false => single-sim mode
     */
    fun setSimModeMultiple(isMultiple: Boolean)

    /**
     * Return the configured sim-mode. Default should be false (single SIM).
     */
    fun isSimModeMultiple(): Boolean

    fun saveToken(token: String)

    fun saveRefreshToken(refreshToken: String)

    fun getToken(): String?

    fun getRefreshToken(): String?

    fun clearToken()

    fun clearRefreshToken()

    fun saveSessionId(sessionId: String)

    fun getSessionId(): String?

    fun clearSessionId()

    fun saveCurrentScanTaskList(currentScanTaskList: MutableList<ScanGetTaskParam>)

    fun getCurrentScanTaskList(): MutableList<ScanGetTaskParam>

    fun clearCurrentScanTaskList()
}
