package com.app.pillar.domain.usecase.sim

import com.app.pillar.domain.repository.ConfigRepository

class GetSimModeUseCase(private val repo: ConfigRepository) {
    operator fun invoke(): Boolean = repo.isSimModeMultiple()
}
