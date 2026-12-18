package io.github.prateekthakur272.xenora.presentation.features.auth.viewmodel

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.prateekthakur272.xenora.domain.model.Country
import io.github.prateekthakur272.xenora.domain.usecase.FindCountry
import io.github.prateekthakur272.xenora.domain.usecase.GetCountries
import io.github.prateekthakur272.xenora.domain.usecase.GetDefaultCountry
import io.github.prateekthakur272.xenora.domain.usecase.SearchCountries
import java.util.Locale
import javax.inject.Inject

/** Country data for the phone screen and picker. The list is in memory, so these are plain calls. */
@HiltViewModel
class CountryViewModel @Inject constructor(
    private val getCountries: GetCountries,
    private val searchCountries: SearchCountries,
    private val findCountry: FindCountry,
    getDefaultCountry: GetDefaultCountry,
) : ViewModel() {
    /** Preselected country: the device's region. */
    val deviceCountry: Country = getDefaultCountry(Locale.getDefault().country)

    val all: List<Country> get() = getCountries()
    fun search(query: String): List<Country> = searchCountries(query)
    fun forDialCode(dialCode: String, preferIso: String?): Country? = findCountry.byDialCode(dialCode, preferIso)
}
