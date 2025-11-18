package com.app.pillar.domain.usecase.csv

import com.app.pillar.domain.model.SessionItem
import com.app.pillar.domain.repository.SessionRepository

class GetFileSessionUseCase(
    private val repository: SessionRepository
) {
    operator fun invoke(): List<SessionItem> {
        return repository.loadSessionIds()
    }
}