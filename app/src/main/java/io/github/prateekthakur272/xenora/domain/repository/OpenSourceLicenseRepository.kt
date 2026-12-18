package io.github.prateekthakur272.xenora.domain.repository

import io.github.prateekthakur272.xenora.domain.model.OpenSourceLibrary

/** Third-party open-source libraries used by the app, bundled at build time. */
interface OpenSourceLicenseRepository {
    suspend fun all(): List<OpenSourceLibrary>
    suspend fun byId(id: String): OpenSourceLibrary?
}
