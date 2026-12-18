package io.github.prateekthakur272.xenora.domain.model

/** A country and its international dialing code. */
data class Country(val iso: String, val name: String, val dialCode: String) {
    /** Flag emoji built from the two regional-indicator symbols of the ISO 3166-1 alpha-2 code. */
    val flag: String
        get() = iso.map { String(Character.toChars(0x1F1E6 + (it - 'A'))) }.joinToString("")
}
