package io.github.prateekthakur272.xenora.presentation.features.chat.util

import androidx.compose.material3.Text
import io.github.prateekthakur272.xenora.domain.model.Message
import io.github.prateekthakur272.xenora.domain.model.MessageContent

internal fun previewOf(m: Message): String = when (val c = m.content) {
    is MessageContent.Text -> c.text
    is MessageContent.Photo -> c.caption.ifBlank { "Photo" }
    is MessageContent.Video -> c.caption.ifBlank { "Video" }
    is MessageContent.Document -> c.caption.ifBlank { if (c.isPdf) "PDF · ${c.fileName}" else c.fileName }
    is MessageContent.Call -> c.summary(m.isOutgoing)
    is MessageContent.Location -> c.summary
    is MessageContent.Unsupported -> c.label
}
