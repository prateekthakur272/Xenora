package io.github.prateekthakur272.xenora.data.repository

import io.github.prateekthakur272.xenora.data.country.CountryTable
import io.github.prateekthakur272.xenora.domain.model.Country
import io.github.prateekthakur272.xenora.domain.repository.CountryRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CountryRepositoryImpl @Inject constructor() : CountryRepository {
    private val countries = CountryTable.entries
    private val byIso = countries.associateBy { it.iso }
    private val byDialCode = countries.groupBy { it.dialCode }

    override fun all(): List<Country> = countries
    override fun byIso(iso: String): Country? = byIso[iso.uppercase()]
    override fun byDialCode(dialCode: String): List<Country> = byDialCode[dialCode].orEmpty()
}
