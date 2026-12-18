package io.github.prateekthakur272.xenora.domain.usecase

import io.github.prateekthakur272.xenora.domain.model.Country
import io.github.prateekthakur272.xenora.domain.repository.CountryRepository
import javax.inject.Inject

class GetCountries @Inject constructor(private val repo: CountryRepository) {
    operator fun invoke(): List<Country> = repo.all()
}

/** Matches by name, dial code (with or without "+") or exact ISO code; names that start with the query rank first. */
class SearchCountries @Inject constructor(private val repo: CountryRepository) {
    operator fun invoke(query: String): List<Country> {
        val q = query.trim().removePrefix("+").lowercase()
        if (q.isEmpty()) return repo.all()
        return repo.all()
            .filter { it.name.lowercase().contains(q) || it.dialCode.startsWith(q) || it.iso.lowercase() == q }
            .sortedBy { !it.name.lowercase().startsWith(q) } // stable: still alphabetical within each group
    }
}

/** Resolves the country for what the user has typed. */
class FindCountry @Inject constructor(private val repo: CountryRepository) {
    /** The country for [dialCode], keeping [preferIso] when it uses that code (so +1 stays on Canada if chosen). */
    fun byDialCode(dialCode: String, preferIso: String? = null): Country? {
        val matches = repo.byDialCode(dialCode)
        return matches.firstOrNull { it.iso == preferIso } ?: matches.firstOrNull()
    }
}

/** The country to preselect: the device's region, or the United States when it is unknown. */
class GetDefaultCountry @Inject constructor(private val repo: CountryRepository) {
    operator fun invoke(regionIso: String?): Country =
        regionIso?.let(repo::byIso) ?: checkNotNull(repo.byIso("US")) { "Country table has no US entry" }
}
