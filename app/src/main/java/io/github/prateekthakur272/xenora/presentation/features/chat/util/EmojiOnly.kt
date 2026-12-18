package io.github.prateekthakur272.xenora.presentation.features.chat.util

/**
 * True for a short message made only of emoji (up to [MaxEmoji]), which is drawn large with no bubble.
 * Letters, digits, punctuation and spaces make it ordinary text.
 */
fun isEmojiOnly(text: String): Boolean {
    val trimmed = text.trim()
    if (trimmed.isEmpty()) return false
    var emoji = 0
    var i = 0
    while (i < trimmed.length) {
        val cp = trimmed.codePointAt(i)
        i += Character.charCount(cp)
        when {
            cp == 0x200D || cp == 0xFE0F || cp in 0x1F3FB..0x1F3FF -> Unit // joiner, variation selector, skin tone
            isEmojiBase(cp) -> emoji++
            else -> return false
        }
    }
    return emoji in 1..MaxEmoji
}

private const val MaxEmoji = 3

private fun isEmojiBase(cp: Int): Boolean =
    cp in 0x1F000..0x1FAFF ||                       // pictographs, emoticons, transport, symbols, flags
        cp in 0x2600..0x27BF ||                      // misc symbols and dingbats
        cp in 0x2B00..0x2BFF && Character.getType(cp) == Character.OTHER_SYMBOL.toInt() ||
        cp == 0x2764 || cp == 0x203C || cp == 0x2049 || cp == 0x00A9 || cp == 0x00AE
