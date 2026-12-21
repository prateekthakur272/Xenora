package io.github.prateekthakur272.xenora.data.mapper

import io.github.prateekthakur272.xenora.data.telegram.TelegramStore
import io.github.prateekthakur272.xenora.domain.model.CallEndReason
import io.github.prateekthakur272.xenora.domain.model.MessageContent
import io.github.prateekthakur272.xenora.domain.model.formatCallDuration
import org.drinkless.tdlib.TdApi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CallMessageMapperTest {
    private val mapper = TdMapper(TelegramStore())

    @Test
    fun mapsCompletedVoiceAndVideoCalls() {
        val voice = mapper.content(TdApi.MessageCall(1L, false, TdApi.CallDiscardReasonHungUp(), 135)) as MessageContent.Call
        assertEquals(CallEndReason.Completed, voice.reason)
        assertEquals("Outgoing call", voice.title(isOutgoing = true))
        assertEquals("↗ 2m 15s", voice.subtitle(isOutgoing = true))
        assertEquals("Incoming call · 2m 15s", voice.summary(isOutgoing = false))

        val video = mapper.content(TdApi.MessageCall(2L, true, TdApi.CallDiscardReasonEmpty(), 3660)) as MessageContent.Call
        assertTrue(video.isVideo)
        assertEquals("Incoming video call", video.title(isOutgoing = false))
        assertEquals("↙ 1h 1m", video.subtitle(isOutgoing = false))
    }

    @Test
    fun mapsMissedAndDeclinedCalls() {
        val missed = TdApi.MessageCall(3L, false, TdApi.CallDiscardReasonMissed(), 0)
        val mappedMissed = mapper.content(missed) as MessageContent.Call
        assertEquals(CallEndReason.Missed, mappedMissed.reason)
        assertEquals("Missed call", mappedMissed.title(isOutgoing = false))
        assertEquals("Cancelled call", mappedMissed.title(isOutgoing = true))
        assertEquals("Missed call", mapper.preview(missed))

        val declined = TdApi.MessageCall(4L, true, TdApi.CallDiscardReasonDeclined(), 0)
        val mappedDeclined = mapper.content(declined) as MessageContent.Call
        assertEquals(CallEndReason.Declined, mappedDeclined.reason)
        assertEquals("Declined video call", mappedDeclined.title(isOutgoing = false))
        assertEquals("Declined video call", mapper.preview(declined))
    }

    @Test
    fun formatsCallDurationsAndChatListPreview() {
        assertEquals("", formatCallDuration(0))
        assertEquals("45s", formatCallDuration(45))
        assertEquals("3m", formatCallDuration(180))
        assertEquals("2m 5s", formatCallDuration(125))
        assertEquals("2h", formatCallDuration(7200))
        assertEquals("1h 10m", formatCallDuration(4200))

        val call = TdApi.MessageCall(5L, false, TdApi.CallDiscardReasonHungUp(), 75)
        assertEquals("Voice call · 1m 15s", mapper.preview(call))
    }
}
