package io.github.prateekthakur272.xenora.domain.model

/** Something the user attaches to a chat, beyond plain text. File-based kinds point at a copy in app storage. */
sealed interface OutgoingAttachment {
    data class Video(val path: String, val width: Int, val height: Int, val durationSeconds: Int) : OutgoingAttachment
    data class Audio(val path: String, val durationSeconds: Int, val title: String, val performer: String) : OutgoingAttachment
    data class File(val path: String) : OutgoingAttachment
    data class Location(val latitude: Double, val longitude: Double) : OutgoingAttachment
    data class Contact(val firstName: String, val lastName: String, val phoneNumber: String) : OutgoingAttachment
}
