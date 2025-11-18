package com.app.pillar.domain.repository

import com.app.pillar.domain.model.SessionItem

interface SessionRepository {
    fun loadSessionIds(): List<SessionItem>
}