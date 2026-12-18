package io.github.prateekthakur272.xenora.domain.model

/** Download state of a Telegram file. [path] is set once it is on disk. */
data class FileState(
    val id: Int,
    val path: String? = null,
    val downloading: Boolean = false,
    /** 0f..1f, only meaningful while [downloading] or partially cached. */
    val progress: Float = 0f,
    val downloadedBytes: Long = 0L,
    val failed: Boolean = false,
)
