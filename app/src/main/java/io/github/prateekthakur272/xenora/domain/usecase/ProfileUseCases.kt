package io.github.prateekthakur272.xenora.domain.usecase

import io.github.prateekthakur272.xenora.domain.model.AppException
import io.github.prateekthakur272.xenora.domain.model.ProfileEdit
import io.github.prateekthakur272.xenora.domain.model.ReportStep
import io.github.prateekthakur272.xenora.domain.model.UserProfile
import io.github.prateekthakur272.xenora.domain.model.UsernameAvailability
import io.github.prateekthakur272.xenora.domain.repository.AuthRepository
import io.github.prateekthakur272.xenora.domain.repository.ProfileRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class ObserveUserProfile @Inject constructor(private val repo: ProfileRepository) {
    operator fun invoke(userId: Long): Flow<UserProfile?> = repo.observeUser(userId)
}

class ObserveMyProfile @Inject constructor(private val repo: ProfileRepository) {
    operator fun invoke(): Flow<UserProfile?> = repo.observeMe()
}

/** Saves only what changed, so an untouched field never produces a request (or a "not modified" error). */
class UpdateMyProfile @Inject constructor(private val repo: ProfileRepository) {
    suspend operator fun invoke(current: UserProfile, edit: ProfileEdit) {
        edit.validate()?.let { throw AppException(it) }
        val first = edit.firstName.trim()
        val last = edit.lastName.trim()
        if (first != current.firstName || last != current.lastName) repo.updateName(first, last)
        if (edit.bio.trim() != current.bio.orEmpty()) repo.updateBio(edit.bio.trim())
        if (edit.username != current.username.orEmpty()) repo.updateUsername(edit.username)
    }
}

class LogOut @Inject constructor(private val repo: AuthRepository) {
    suspend operator fun invoke() = repo.logOut()
}

class ObserveContacts @Inject constructor(private val repo: ProfileRepository) {
    operator fun invoke(): Flow<List<UserProfile>> = repo.observeContacts()
}

class SetMyProfilePhoto @Inject constructor(private val repo: ProfileRepository) {
    suspend operator fun invoke(path: String) = repo.setProfilePhoto(path)
}

class RemoveMyProfilePhoto @Inject constructor(private val repo: ProfileRepository) {
    suspend operator fun invoke() = repo.removeProfilePhoto()
}

class UpdateMyName @Inject constructor(private val repo: ProfileRepository) {
    suspend operator fun invoke(current: UserProfile, firstName: String, lastName: String) {
        ProfileEdit.validateName(firstName, lastName)?.let { throw AppException(it) }
        val first = firstName.trim()
        val last = lastName.trim()
        if (first != current.firstName || last != current.lastName) repo.updateName(first, last)
    }
}

class UpdateMyBio @Inject constructor(private val repo: ProfileRepository) {
    suspend operator fun invoke(current: UserProfile, bio: String) {
        ProfileEdit.validateBio(bio)?.let { throw AppException(it) }
        val cleaned = bio.trim()
        if (cleaned != current.bio.orEmpty()) repo.updateBio(cleaned)
    }
}

class UpdateMyUsername @Inject constructor(private val repo: ProfileRepository) {
    suspend operator fun invoke(current: UserProfile, username: String) {
        val cleaned = username.trim().removePrefix("@")
        ProfileEdit.validateUsername(cleaned)?.let { throw AppException(it) }
        if (cleaned != current.username.orEmpty()) repo.updateUsername(cleaned)
    }
}

class CheckUsernameAvailability @Inject constructor(private val repo: ProfileRepository) {
    suspend operator fun invoke(username: String): UsernameAvailability {
        val cleaned = username.trim().removePrefix("@")
        if (cleaned.isEmpty()) return UsernameAvailability.Idle
        ProfileEdit.validateUsername(cleaned)?.let { return UsernameAvailability.Unavailable(it) }
        return repo.checkUsername(cleaned)
    }
}

class ObserveUserBlocked @Inject constructor(private val repo: ProfileRepository) {
    operator fun invoke(userId: Long): Flow<Boolean> = repo.observeBlocked(userId)
}

class SetUserBlocked @Inject constructor(private val repo: ProfileRepository) {
    suspend operator fun invoke(userId: Long, blocked: Boolean) = repo.setBlocked(userId, blocked)
}

class RemoveContact @Inject constructor(private val repo: ProfileRepository) {
    suspend operator fun invoke(userId: Long) = repo.removeContact(userId)
}

class ReportUser @Inject constructor(private val repo: ProfileRepository) {
    suspend operator fun invoke(userId: Long, optionId: ByteArray = ByteArray(0), text: String = ""): ReportStep =
        repo.reportUser(userId, optionId, text)
}
