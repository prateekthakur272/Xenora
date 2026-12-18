package io.github.prateekthakur272.xenora.data.repository

import android.content.Context
import com.mikepenz.aboutlibraries.Libs
import com.mikepenz.aboutlibraries.entity.Library
import com.mikepenz.aboutlibraries.util.withJson
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.prateekthakur272.xenora.R
import io.github.prateekthakur272.xenora.domain.model.OpenSourceLibrary
import io.github.prateekthakur272.xenora.domain.model.OpenSourceLicense
import io.github.prateekthakur272.xenora.domain.repository.OpenSourceLicenseRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/** Reads and caches the build-time generated `aboutlibraries` raw JSON resource. */
@Singleton
class OpenSourceLicenseRepositoryImpl @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : OpenSourceLicenseRepository {
    private val mutex = Mutex()
    private var cached: List<OpenSourceLibrary>? = null
    private var byIdCache: Map<String, OpenSourceLibrary> = emptyMap()

    override suspend fun all(): List<OpenSourceLibrary> {
        cached?.let { return it }
        return mutex.withLock {
            cached?.let { return it }
            val loaded = withContext(Dispatchers.IO) {
                Libs.Builder().withJson(context, R.raw.aboutlibraries).build().toOpenSourceLibraries()
            }
            cached = loaded
            byIdCache = loaded.associateBy { it.id }
            loaded
        }
    }

    override suspend fun byId(id: String): OpenSourceLibrary? {
        if (cached == null) all()
        return byIdCache[id]
    }
}

internal fun Libs.toOpenSourceLibraries(): List<OpenSourceLibrary> =
    libraries.map(Library::toOpenSourceLibrary)
        .sortedWith(compareBy({ it.name.lowercase() }, { it.id.lowercase() }))

private fun Library.toOpenSourceLibrary(): OpenSourceLibrary {
    val resolvedName = name.takeIf { it.isNotBlank() } ?: uniqueId
    val resolvedAuthor = organization?.name?.takeIf { it.isNotBlank() }
        ?: developers.mapNotNull { it.name?.takeIf(String::isNotBlank) }.distinct().joinToString(", ").ifEmpty { null }
    val resolvedWebsite = website?.takeIf { it.isNotBlank() } ?: scm?.url?.takeIf { it.isNotBlank() }
    val resolvedDescription = description?.takeIf { it.isNotBlank() && it != resolvedName }
    val resolvedLicenses = licenses
        .map { license ->
            OpenSourceLicense(
                name = license.name.takeIf { it.isNotBlank() } ?: license.spdxId ?: "License",
                spdxId = license.spdxId?.takeIf { it.isNotBlank() },
                url = license.url?.takeIf { it.isNotBlank() },
                content = license.licenseContent?.trim().orEmpty(),
            )
        }
        .sortedBy { it.name.lowercase() }

    return OpenSourceLibrary(
        id = uniqueId,
        name = resolvedName,
        version = artifactVersion?.takeIf { it.isNotBlank() },
        author = resolvedAuthor,
        description = resolvedDescription,
        website = resolvedWebsite,
        licenses = resolvedLicenses,
    )
}
