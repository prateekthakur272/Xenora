package io.github.prateekthakur272.xenora.di

import io.github.prateekthakur272.xenora.data.repository.AuthRepositoryImpl
import io.github.prateekthakur272.xenora.data.repository.ChatRepositoryImpl
import io.github.prateekthakur272.xenora.data.repository.CountryRepositoryImpl
import io.github.prateekthakur272.xenora.domain.repository.CountryRepository
import io.github.prateekthakur272.xenora.data.repository.MessageRepositoryImpl
import io.github.prateekthakur272.xenora.data.repository.PremiumRepositoryImpl
import io.github.prateekthakur272.xenora.data.repository.ProfileRepositoryImpl
import io.github.prateekthakur272.xenora.data.repository.SearchRepositoryImpl
import io.github.prateekthakur272.xenora.data.repository.SettingsRepositoryImpl
import io.github.prateekthakur272.xenora.domain.repository.SettingsRepository
import io.github.prateekthakur272.xenora.domain.repository.ProfileRepository
import io.github.prateekthakur272.xenora.domain.repository.SearchRepository
import io.github.prateekthakur272.xenora.domain.repository.AuthRepository
import io.github.prateekthakur272.xenora.domain.repository.ChatRepository
import io.github.prateekthakur272.xenora.domain.repository.FileRepository
import io.github.prateekthakur272.xenora.domain.repository.MessageRepository
import io.github.prateekthakur272.xenora.data.repository.FileRepositoryImpl
import io.github.prateekthakur272.xenora.data.repository.NotificationSettingsRepositoryImpl
import io.github.prateekthakur272.xenora.data.repository.OpenSourceLicenseRepositoryImpl
import io.github.prateekthakur272.xenora.data.repository.PrivacySecurityRepositoryImpl
import io.github.prateekthakur272.xenora.domain.repository.NotificationSettingsRepository
import io.github.prateekthakur272.xenora.domain.repository.OpenSourceLicenseRepository
import io.github.prateekthakur272.xenora.domain.repository.PremiumRepository
import io.github.prateekthakur272.xenora.domain.repository.PrivacySecurityRepository
import io.github.prateekthakur272.xenora.data.repository.CallRepositoryImpl
import io.github.prateekthakur272.xenora.domain.repository.CallRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds abstract fun auth(impl: AuthRepositoryImpl): AuthRepository
    @Binds abstract fun chats(impl: ChatRepositoryImpl): ChatRepository
    @Binds abstract fun messages(impl: MessageRepositoryImpl): MessageRepository
    @Binds abstract fun files(impl: FileRepositoryImpl): FileRepository
    @Binds abstract fun countries(impl: CountryRepositoryImpl): CountryRepository
    @Binds abstract fun profiles(impl: ProfileRepositoryImpl): ProfileRepository
    @Binds abstract fun search(impl: SearchRepositoryImpl): SearchRepository
    @Binds abstract fun settings(impl: SettingsRepositoryImpl): SettingsRepository
    @Binds abstract fun privacySecurity(impl: PrivacySecurityRepositoryImpl): PrivacySecurityRepository
    @Binds abstract fun notificationSettings(impl: NotificationSettingsRepositoryImpl): NotificationSettingsRepository
    @Binds abstract fun openSourceLicenses(impl: OpenSourceLicenseRepositoryImpl): OpenSourceLicenseRepository
    @Binds abstract fun premium(impl: PremiumRepositoryImpl): PremiumRepository
    @Binds abstract fun calls(impl: CallRepositoryImpl): CallRepository
}
