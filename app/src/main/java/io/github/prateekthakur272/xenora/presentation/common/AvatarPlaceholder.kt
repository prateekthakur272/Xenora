package io.github.prateekthakur272.xenora.presentation.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp

/**
 * One or two capital letters for [name]: the first letters of its first and last words ("Prateek Thakur" gives "PT",
 * "Aarav" gives "A"). Emoji and digits count as letters; a blank name gives "?".
 */
fun avatarInitials(name: String): String {
    val words = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    if (words.isEmpty()) return "?"
    fun lead(word: String): String {
        var i = 0
        while (i < word.length) {
            val cp = word.codePointAt(i)
            if (Character.isLetterOrDigit(cp) || cp >= 0x1F000) return String(Character.toChars(cp)).uppercase()
            i += Character.charCount(cp)
        }
        return String(Character.toChars(word.codePointAt(0)))
    }
    return if (words.size == 1) lead(words.first()) else lead(words.first()) + lead(words.last())
}

/** The same name always gets the same colour. */
fun avatarColorIndex(name: String, colorCount: Int): Int =
    ((name.trim().lowercase().hashCode().toLong() and 0x7FFFFFFFL) % colorCount).toInt()

// Soft top-to-bottom gradients, light at the top, in the spirit of Telegram's default avatars. White text reads on all of them.
private val Gradients = listOf(
    Color(0xFFFF845E) to Color(0xFFD45246), // red
    Color(0xFFFEBB5B) to Color(0xFFF68136), // orange
    Color(0xFFB694F9) to Color(0xFF6C61DF), // violet
    Color(0xFF9AD164) to Color(0xFF46BA43), // green
    Color(0xFF53EDD6) to Color(0xFF28C9B7), // teal
    Color(0xFF5CAFFA) to Color(0xFF408ACF), // blue
    Color(0xFFFF8AAC) to Color(0xFFD95574), // pink
)

/** The circle shown when someone has no profile photo: their initials in white on a colour picked from their name. */
@Composable
fun AvatarPlaceholder(name: String, size: Dp, modifier: Modifier = Modifier) {
    val initials = remember(name) { avatarInitials(name) }
    val (top, bottom) = remember(name) { Gradients[avatarColorIndex(name, Gradients.size)] }
    Box(
        modifier.size(size).clip(CircleShape).background(Brush.verticalGradient(listOf(top, bottom))),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            initials,
            style = TextStyle(fontSize = (size.value * if (initials.length > 1) 0.36f else 0.44f).sp, fontWeight = FontWeight.SemiBold, color = Color.White),
            maxLines = 1,
        )
    }
}

/** The blue bookmark badge used for the signed-in user's own "Saved Messages" chat. */
@Composable
fun SavedMessagesAvatar(size: Dp, modifier: Modifier = Modifier) {
    Box(
        modifier.size(size).clip(CircleShape).background(Brush.verticalGradient(listOf(Color(0xFF5CAFFA), Color(0xFF408ACF)))),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            AppIcons.Bookmark,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(size * 0.5f),
        )
    }
}
