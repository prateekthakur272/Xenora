package io.github.prateekthakur272.xenora.domain

import io.github.prateekthakur272.xenora.domain.model.AppException
import io.github.prateekthakur272.xenora.domain.model.ProfileEdit
import io.github.prateekthakur272.xenora.domain.model.ReportStep
import io.github.prateekthakur272.xenora.domain.model.UserProfile
import io.github.prateekthakur272.xenora.domain.model.UserStatus
import io.github.prateekthakur272.xenora.domain.model.UsernameAvailability
import io.github.prateekthakur272.xenora.domain.repository.ProfileRepository
import io.github.prateekthakur272.xenora.domain.usecase.CheckUsernameAvailability
import io.github.prateekthakur272.xenora.domain.usecase.RemoveMyProfilePhoto
import io.github.prateekthakur272.xenora.domain.usecase.UpdateMyBio
import io.github.prateekthakur272.xenora.domain.usecase.UpdateMyName
import io.github.prateekthakur272.xenora.domain.usecase.UpdateMyProfile
import io.github.prateekthakur272.xenora.domain.usecase.UpdateMyUsername
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class ProfileEditValidationTest {
    private fun edit(first: String = "Aarav", last: String = "", bio: String = "", username: String = "") = ProfileEdit(first, last, bio, username)

    @Test fun acceptableInputPasses() {
        assertNull(edit().validate())
        assertNull(edit(last = "Sharma", bio = "Hiker", username = "aarav_s").validate())
    }

    @Test fun firstNameIsRequired() = assertNotNull(edit(first = "  ").validate())

    @Test fun bioHasALimit() {
        assertNull(edit(bio = "x".repeat(ProfileEdit.MAX_BIO)).validate())
        assertNotNull(edit(bio = "x".repeat(ProfileEdit.MAX_BIO + 1)).validate())
    }

    @Test fun usernameRules() {
        assertNull(edit(username = "").validate())                 // empty removes the username
        assertNotNull(edit(username = "abcd").validate())          // too short
        assertNotNull(edit(username = "1abcde").validate())        // must start with a letter
        assertNotNull(edit(username = "has space").validate())
        assertNotNull(edit(username = "a" + "b".repeat(32)).validate()) // 33 characters
    }

    @Test fun perFieldValidatorsMatchCombinedRules() {
        assertNotNull(ProfileEdit.validateName(" "))
        assertNull(ProfileEdit.validateName("Aarav", ""))
        assertNotNull(ProfileEdit.validateBio("x".repeat(ProfileEdit.MAX_BIO + 1)))
        assertNull(ProfileEdit.validateBio("Hiker"))
        assertNotNull(ProfileEdit.validateUsername("1bad"))
        assertNull(ProfileEdit.validateUsername("aarav_s"))
    }
}

class UpdateMyProfileTest {
    private class FakeProfiles : ProfileRepository {
        val calls = mutableListOf<String>()
        var availabilityResult: UsernameAvailability = UsernameAvailability.Available
        override fun observeUser(userId: Long): Flow<UserProfile?> = emptyFlow()
        override fun observeMe(): Flow<UserProfile?> = emptyFlow()
        override suspend fun updateName(firstName: String, lastName: String) { calls += "name:$firstName|$lastName" }
        override suspend fun updateBio(bio: String) { calls += "bio:$bio" }
        override suspend fun updateUsername(username: String) { calls += "username:$username" }
        override fun observeContacts(): Flow<List<UserProfile>> = emptyFlow()
        override suspend fun setProfilePhoto(path: String) { calls += "photo:$path" }
        override suspend fun removeProfilePhoto() { calls += "photo:remove" }
        override suspend fun checkUsername(username: String): UsernameAvailability {
            calls += "check:$username"
            return availabilityResult
        }
        override fun observeBlocked(userId: Long): Flow<Boolean> = emptyFlow()
        override suspend fun setBlocked(userId: Long, blocked: Boolean) { calls += "block:$userId:$blocked" }
        override suspend fun removeContact(userId: Long) { calls += "removeContact:$userId" }
        override suspend fun reportUser(userId: Long, optionId: ByteArray, text: String) = ReportStep.Done
    }

    private val me = UserProfile(1, "Aarav", "Sharma", "aarav", "+91123", "Hiker", null, UserStatus.Online, isSelf = true)

    @Test fun savesOnlyWhatChanged() = runBlocking {
        val repo = FakeProfiles()
        UpdateMyProfile(repo)(me, ProfileEdit("Aarav", "Sharma", "Climber", "aarav"))
        assertEquals(listOf("bio:Climber"), repo.calls)
    }

    @Test fun nothingChangedMakesNoRequests() = runBlocking {
        val repo = FakeProfiles()
        UpdateMyProfile(repo)(me, ProfileEdit("Aarav", "Sharma", "Hiker", "aarav"))
        assertTrue(repo.calls.isEmpty())
    }

    @Test fun removingTheUsernameSendsAnEmptyOne() = runBlocking {
        val repo = FakeProfiles()
        UpdateMyProfile(repo)(me, ProfileEdit("Aarav", "Sharma", "Hiker", ""))
        assertEquals(listOf("username:"), repo.calls)
    }

    @Test fun invalidInputIsRejectedBeforeAnyRequest() = runBlocking {
        val repo = FakeProfiles()
        try {
            UpdateMyProfile(repo)(me, ProfileEdit("", "", "", ""))
            fail("expected AppException")
        } catch (_: AppException) { }
        assertTrue(repo.calls.isEmpty())
    }

    @Test fun focusedUseCasesUpdateOnlyTargetField() = runBlocking {
        val repo = FakeProfiles()
        UpdateMyName(repo)(me, " Aarav ", " Sharma ")
        UpdateMyBio(repo)(me, " Hiker ")
        UpdateMyUsername(repo)(me, "@aarav")
        assertTrue(repo.calls.isEmpty())

        UpdateMyName(repo)(me, " Kabir ", "")
        UpdateMyBio(repo)(me, "Climber")
        UpdateMyUsername(repo)(me, "@kabir_s")
        RemoveMyProfilePhoto(repo)()
        assertEquals(listOf("name:Kabir|", "bio:Climber", "username:kabir_s", "photo:remove"), repo.calls)
    }

    @Test fun checkUsernameSkipsNetworkForBlankOrInvalid() = runBlocking {
        val repo = FakeProfiles()
        assertEquals(UsernameAvailability.Idle, CheckUsernameAvailability(repo)("  "))
        assertTrue(CheckUsernameAvailability(repo)("@1bad") is UsernameAvailability.Unavailable)
        assertTrue(repo.calls.isEmpty())

        assertEquals(UsernameAvailability.Available, CheckUsernameAvailability(repo)("@valid_name"))
        assertEquals(listOf("check:valid_name"), repo.calls)
    }
}
