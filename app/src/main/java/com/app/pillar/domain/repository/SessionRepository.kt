package com.app.pillar.domain.repository

import com.app.pillar.domain.model.scan.SessionItem

interface SessionRepository {
    fun loadSessionIds(): List<SessionItem>
}