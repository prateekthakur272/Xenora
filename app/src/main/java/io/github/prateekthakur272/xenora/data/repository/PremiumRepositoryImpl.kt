package io.github.prateekthakur272.xenora.data.repository

import io.github.prateekthakur272.xenora.data.telegram.TelegramStore
import io.github.prateekthakur272.xenora.domain.repository.PremiumRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PremiumRepositoryImpl @Inject constructor(store: TelegramStore) : PremiumRepository {
    override val isPremium: Flow<Boolean> = store.isPremium
}
