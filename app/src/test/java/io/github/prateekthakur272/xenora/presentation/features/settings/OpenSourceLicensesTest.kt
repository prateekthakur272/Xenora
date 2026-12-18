package io.github.prateekthakur272.xenora.presentation.features.settings

import com.mikepenz.aboutlibraries.Libs
import com.mikepenz.aboutlibraries.entity.Developer
import com.mikepenz.aboutlibraries.entity.Library
import com.mikepenz.aboutlibraries.entity.License
import com.mikepenz.aboutlibraries.entity.Organization
import com.mikepenz.aboutlibraries.entity.Scm
import io.github.prateekthakur272.xenora.data.repository.toOpenSourceLibraries
import io.github.prateekthakur272.xenora.domain.model.OpenSourceLibrary
import io.github.prateekthakur272.xenora.domain.model.OpenSourceLicense
import io.github.prateekthakur272.xenora.domain.repository.OpenSourceLicenseRepository
import io.github.prateekthakur272.xenora.presentation.features.settings.viewmodel.LicensesViewModel
import io.github.prateekthakur272.xenora.presentation.features.settings.viewmodel.filterLibraries
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class OpenSourceLicensesTest {
    private val dispatcher = StandardTestDispatcher()

    @Before fun setUp() { Dispatchers.setMain(dispatcher) }
    @After fun tearDown() { Dispatchers.resetMain() }

    @Test fun mapperSortsAlphabeticallyAndResolvesMetadata() {
        val apache = License(name = "Apache License 2.0", url = "https://www.apache.org/licenses/LICENSE-2.0", spdxId = "Apache-2.0", licenseContent = "  Apache text  ", hash = "Apache-2.0")
        val bsl = License(name = "Boost Software License 1.0", url = null, spdxId = "BSL-1.0", licenseContent = "BSL text", hash = "BSL-1.0")
        val libs = Libs(
            libraries = listOf(
                Library(
                    uniqueId = "io.github.tdlib-android:core",
                    artifactVersion = "0.1.6",
                    name = "tdlib-android-core",
                    description = "tdlib-android-core",
                    website = null,
                    developers = listOf(Developer("Alice", null), Developer("Bob", null)),
                    organization = null,
                    scm = Scm(null, null, "https://github.com/example/tdlib"),
                    licenses = setOf(bsl),
                ),
                Library(
                    uniqueId = "androidx.activity:activity",
                    artifactVersion = "1.13.0",
                    name = "Activity",
                    description = "Base activity",
                    website = "https://developer.android.com",
                    developers = listOf(Developer("Ignored Dev", null)),
                    organization = Organization("AOSP", null),
                    scm = null,
                    licenses = setOf(apache),
                ),
            ),
            licenses = setOf(apache, bsl),
        )

        val mapped = libs.toOpenSourceLibraries()
        assertEquals(listOf("Activity", "tdlib-android-core"), mapped.map { it.name })

        val activity = mapped[0]
        assertEquals("AOSP", activity.author)
        assertEquals("Base activity", activity.description)
        assertEquals("https://developer.android.com", activity.website)
        assertEquals("Apache text", activity.licenses.single().content)

        val tdlib = mapped[1]
        assertEquals("Alice, Bob", tdlib.author)
        assertNull(tdlib.description) // identical to name, so omitted
        assertEquals("https://github.com/example/tdlib", tdlib.website)
        assertEquals("BSL-1.0", tdlib.licenses.single().spdxId)
    }

    @Test fun filterMatchesNameIdAuthorAndLicense() {
        val sample = listOf(
            OpenSourceLibrary(
                id = "io.coil-kt.coil3:coil-compose",
                name = "coil-compose",
                version = "3.4.0",
                author = "Coil Contributors",
                description = null,
                website = null,
                licenses = listOf(OpenSourceLicense("Apache License 2.0", "Apache-2.0", null, "text")),
            ),
            OpenSourceLibrary(
                id = "io.github.tdlib-android:core",
                name = "tdlib-android-core",
                version = "0.1.6",
                author = "TDLib",
                description = null,
                website = null,
                licenses = listOf(OpenSourceLicense("Boost Software License 1.0", "BSL-1.0", null, "text")),
            ),
        )

        assertEquals(2, filterLibraries(sample, "   ").size)
        assertEquals(listOf("coil-compose"), filterLibraries(sample, "coil").map { it.name })
        assertEquals(listOf("tdlib-android-core"), filterLibraries(sample, "bsl-1.0").map { it.name })
        assertEquals(listOf("coil-compose"), filterLibraries(sample, "Contributors").map { it.name })
        assertEquals(listOf("tdlib-android-core"), filterLibraries(sample, "tdlib-android:core").map { it.name })
    }

    @Test fun viewModelLoadsAndFiltersLibraries() = runTest {
        val fakeLibs = listOf(
            OpenSourceLibrary("a:b", "Alpha", "1.0", "Org", null, null, emptyList()),
            OpenSourceLibrary("c:d", "Beta", "2.0", "Org", null, null, emptyList()),
        )
        val repo = object : OpenSourceLicenseRepository {
            override suspend fun all() = fakeLibs
            override suspend fun byId(id: String) = fakeLibs.firstOrNull { it.id == id }
        }
        val vm = LicensesViewModel(repo)
        advanceUntilIdle()

        val initial = vm.state.first { !it.loading }
        assertEquals(2, initial.totalCount)
        assertEquals(listOf("Alpha", "Beta"), initial.libraries.map { it.name })

        vm.setQuery("beta")
        advanceUntilIdle()
        val filtered = vm.state.first { it.query == "beta" }
        assertEquals(listOf("Beta"), filtered.libraries.map { it.name })
        assertEquals(2, filtered.totalCount)
        assertEquals("Alpha", vm.libraryById("a:b")?.name)
        assertNull(vm.libraryById("missing"))
    }
}
