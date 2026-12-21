package io.github.prateekthakur272.xenora.presentation.features.profile.composable

import io.github.prateekthakur272.xenora.domain.model.DeliveryStatus
import io.github.prateekthakur272.xenora.domain.model.Message
import io.github.prateekthakur272.xenora.domain.model.MessageContent
import io.github.prateekthakur272.xenora.domain.model.UrlPreview
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SharedMediaUrlTest {
    private fun textMessage(content: MessageContent.Text) = Message(
        id = 1L,
        chatId = 10L,
        senderName = null,
        isOutgoing = true,
        date = 1_700_000_000,
        content = content,
        status = DeliveryStatus.Sent,
    )

    @Test
    fun prefersUrlPreviewOverRawText() {
        val msg = textMessage(
            MessageContent.Text(
                text = "Check https://fallback.example.com",
                urlPreview = UrlPreview(
                    url = "https://preview.example.com/article",
                    displayUrl = "preview.example.com",
                    siteName = "Example",
                    title = "Article",
                    description = null,
                    thumbnailFileId = null,
                ),
            ),
        )
        assertEquals("https://preview.example.com/article", extractFirstUrl(msg))
    }

    @Test
    fun extractsUrlFromPlainTextAndTrimsPunctuation() {
        val msg = textMessage(MessageContent.Text("See https://xenora.example/docs."))
        assertEquals("https://xenora.example/docs", extractFirstUrl(msg))
    }

    @Test
    fun returnsNullWhenNoUrlPresent() {
        val msg = textMessage(MessageContent.Text("Just saying hello"))
        assertNull(extractFirstUrl(msg))
    }
}
