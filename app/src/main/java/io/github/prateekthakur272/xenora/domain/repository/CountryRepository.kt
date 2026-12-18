package io.github.prateekthakur272.xenora.domain.repository

import io.github.prateekthakur272.xenora.domain.model.Country

/** Where the list of countries comes from. Today a bundled table; could become remote or localized. */
interface CountryRepository {
    /** Every country, sorted by name. */
    fun all(): List<Country>
    fun byIso(iso: String): Country?
    /** Countries sharing [dialCode] (without the leading plus), sorted by name. */
    fun byDialCode(dialCode: String): List<Country>
}
