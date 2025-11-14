package com.app.pillar.domain.usecase.sim

import com.app.pillar.domain.repository.ConfigRepository

class SetSimModeUseCase(private val repo: ConfigRepository) {
    operator fun invoke(isMultiple: Boolean) = repo.setSimModeMultiple(isMultiple)
}
