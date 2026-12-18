package io.github.prateekthakur272.xenora.domain

import io.github.prateekthakur272.xenora.data.repository.CountryRepositoryImpl
import io.github.prateekthakur272.xenora.domain.usecase.FindCountry
import io.github.prateekthakur272.xenora.domain.usecase.GetDefaultCountry
import io.github.prateekthakur272.xenora.domain.usecase.SearchCountries
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CountryRepositoryTest {
    private val repo = CountryRepositoryImpl()

    @Test fun tableIsWellFormed() {
        val all = repo.all()
        assertEquals(all.size, all.map { it.iso }.toSet().size)
        assertTrue(all.all { it.iso.length == 2 && it.iso.all(Char::isUpperCase) && it.dialCode.all(Char::isDigit) })
        assertTrue(all.size > 220)
        assertEquals(all.sortedBy { it.name }, all)
    }

    @Test fun lookupsByIsoAndDialCode() {
        assertEquals("India", repo.byIso("IN")?.name)
        assertEquals("India", repo.byIso("in")?.name)
        assertNull(repo.byIso("ZZ"))
        assertTrue(repo.byDialCode("1").map { it.iso }.containsAll(listOf("US", "CA")))
        assertTrue(repo.byDialCode("999999").isEmpty())
    }

    @Test fun flagIsBuiltFromIso() = assertEquals("🇮🇳", repo.byIso("IN")!!.flag)
}

class CountryUseCasesTest {
    private val repo = CountryRepositoryImpl()
    private val search = SearchCountries(repo)

    @Test fun searchMatchesNameDialCodeAndIsoAndRanksPrefixFirst() {
        assertEquals("IN", search("india").first().iso)               // not "British Indian Ocean Territory"
        assertTrue(search("+91").any { it.iso == "IN" })
        assertEquals("GB", search("gb").single().iso)
        assertTrue(search("zzzz").isEmpty())
        assertEquals(repo.all(), search("  "))
    }

    @Test fun findCountryKeepsThePreferredCountryForSharedCodes() {
        val find = FindCountry(repo)
        assertEquals("CA", find.byDialCode("1", preferIso = "CA")?.iso)
        assertNotNull(find.byDialCode("1", preferIso = "IN")) // preference doesn't use +1, falls back to first match
        assertNull(find.byDialCode("999999"))
    }

    @Test fun defaultCountryFollowsRegionOrFallsBackToUs() {
        val default = GetDefaultCountry(repo)
        assertEquals("IN", default("IN").iso)
        assertEquals("US", default("").iso)
        assertEquals("US", default(null).iso)
    }
}
