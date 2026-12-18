package io.github.prateekthakur272.xenora.presentation.features.search.util

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle

/** [text] with every case-insensitive occurrence of [query] drawn bold in [color], so you can see why it matched. */
fun highlight(text: String, query: String, color: Color): AnnotatedString {
    val q = query.trim()
    if (q.isEmpty()) return AnnotatedString(text)
    return buildAnnotatedString {
        var from = 0
        while (true) {
            val at = text.indexOf(q, from, ignoreCase = true)
            if (at < 0) { append(text.substring(from)); break }
            append(text.substring(from, at))
            withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = color)) { append(text.substring(at, at + q.length)) }
            from = at + q.length
        }
    }
}

/**
 * The part of a long message around the first match, so the match is visible in a one-line preview:
 * "…reach the station by seven, then…". Short texts come back whole.
 */
fun snippet(text: String, query: String, context: Int = 28): String {
    val flat = text.replace('\n', ' ')
    val at = flat.indexOf(query.trim(), ignoreCase = true)
    if (at <= context) return flat
    return "…" + flat.substring(at - context)
}
