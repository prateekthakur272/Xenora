package io.github.prateekthakur272.xenora.domain.usecase

import io.github.prateekthakur272.xenora.domain.model.CallPage
import io.github.prateekthakur272.xenora.domain.repository.CallRepository
import javax.inject.Inject

class LoadCallHistory @Inject constructor(private val repo: CallRepository) {
    suspend operator fun invoke(offset: String = "", limit: Int = 30, onlyMissed: Boolean = false): CallPage =
        repo.history(offset, limit, onlyMissed)
}
