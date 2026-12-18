package io.github.prateekthakur272.xenora.presentation.features.chat.util

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EmojiOnlyTest {
    @Test fun shortEmojiMessagesAreBig() {
        assertTrue(isEmojiOnly("😂"))
        assertTrue(isEmojiOnly("😂😂"))
        assertTrue(isEmojiOnly(" 🚀 "))
        assertTrue(isEmojiOnly("❤️"))                    // heart + variation selector
        assertTrue(isEmojiOnly("👍🏽"))                   // skin tone modifier
        assertTrue(isEmojiOnly("👨‍👩‍👧"))              // joined family sequence is made of 3 base emoji
    }

    @Test fun anythingElseIsOrdinaryText() {
        assertFalse(isEmojiOnly(""))
        assertFalse(isEmojiOnly("   "))
        assertFalse(isEmojiOnly("hi"))
        assertFalse(isEmojiOnly("hi 😂"))
        assertFalse(isEmojiOnly("1"))
        assertFalse(isEmojiOnly("!!"))
        assertFalse(isEmojiOnly("😂😂😂😂"))             // too many: a wall of emoji stays a normal bubble
    }
}
