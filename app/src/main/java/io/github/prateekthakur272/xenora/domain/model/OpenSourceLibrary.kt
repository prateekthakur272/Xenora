package io.github.prateekthakur272.xenora.domain.model

/** A third-party open-source library bundled in the app and its license notices. */
data class OpenSourceLibrary(
    val id: String,
    val name: String,
    val version: String?,
    val author: String?,
    val description: String?,
    val website: String?,
    val licenses: List<OpenSourceLicense>,
)

/** A single open-source license notice (e.g. Apache-2.0) attached to a library. */
data class OpenSourceLicense(
    val name: String,
    val spdxId: String?,
    val url: String?,
    val content: String,
)
