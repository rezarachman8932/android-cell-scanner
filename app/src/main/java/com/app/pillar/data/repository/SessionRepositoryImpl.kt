package com.app.pillar.data.repository

import android.os.Environment
import com.app.pillar.domain.model.scan.SessionItem
import com.app.pillar.domain.repository.SessionRepository
import java.io.File

class SessionRepositoryImpl : SessionRepository {

    override fun loadSessionIds(): List<SessionItem> {
        val scansDir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS), "scans")
        if (!scansDir.exists() || !scansDir.isDirectory) return emptyList()

        val sessionList = mutableListOf<String>()
        val sessionMap = hashMapOf<String, Int>()

        scansDir.listFiles()?.forEach { file ->
            val name = file.name.split("_")
            val sessionId = name[1]

            if (!sessionMap.containsKey(sessionId)) {
                sessionList.add(sessionId)
                sessionMap.put(sessionId, 1)
            }
        }

        return sessionList.sorted().map { SessionItem(it) }
    }

}