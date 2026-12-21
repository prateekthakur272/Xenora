package io.github.prateekthakur272.xenora.data.mapper

import io.github.prateekthakur272.xenora.data.telegram.TelegramStore
import io.github.prateekthakur272.xenora.domain.model.MessageContent
import org.drinkless.tdlib.TdApi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LocationMessageMapperTest {
    private val mapper = TdMapper(TelegramStore())

    @Test
    fun mapsPlainLocationMessage() {
        val raw = TdApi.MessageLocation(TdApi.Location(37.774929, -122.419416, 10.0))
        val mapped = mapper.content(raw) as MessageContent.Location

        assertEquals(37.774929, mapped.latitude, 0.000001)
        assertEquals(-122.419416, mapped.longitude, 0.000001)
        assertNull(mapped.title)
        assertEquals("Location", mapped.displayTitle)
        assertEquals("37.77493, -122.41942", mapped.displaySubtitle)
        assertEquals("Location", mapper.preview(raw))
    }

    @Test
    fun mapsVenueMessageWithTitleAndAddress() {
        val venue = TdApi.Venue(
            TdApi.Location(28.613939, 77.209021, 0.0),
            "India Gate",
            "Kartavya Path, New Delhi",
            "foursquare",
            "123",
            "landmark",
        )
        val raw = TdApi.MessageVenue(venue)
        val mapped = mapper.content(raw) as MessageContent.Location

        assertEquals("India Gate", mapped.displayTitle)
        assertEquals("Kartavya Path, New Delhi", mapped.displaySubtitle)
        assertEquals("Location · India Gate", mapped.summary)
        assertEquals("Location · India Gate", mapper.preview(raw))
    }
}
